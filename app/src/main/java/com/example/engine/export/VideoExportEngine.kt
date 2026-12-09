package com.example.engine.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.domain.model.ColorLutPreset
import com.example.domain.model.DecisionType
import com.example.domain.model.VideoProject
import com.example.engine.audio.VoicePriorityAudioProcessor
import com.example.engine.director.AiDirectorEngine
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ExportOutcome(
    val outputFile: File,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val codecMime: String
)

/**
 * Real Jetpack Media3 Transformer export pipeline.
 * Builds a multi-segment Composition from kept timeline cuts, applies color grading,
 * dynamic smooth zoom, voice-priority audio processing, background music mixing,
 * and burnt-in subtitle + motion graphic BitmapOverlays.
 */
@UnstableApi
object VideoExportEngine {

    suspend fun exportProject(
        context: Context,
        project: VideoProject,
        onProgress: (Int) -> Unit
    ): ExportOutcome {
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "z_media_edit" }
        val outFile = File(exportsDir, "${safeTitle}_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        val primaryClip = project.clips.firstOrNull()
            ?: throw IllegalStateException("No video clip imported in project.")
        val sourceUri = Uri.parse(primaryClip.uriString)

        val keptRanges = AiDirectorEngine.buildKeptRanges(project.totalRawDurationMs, project.decisions)
        val videoEffects = buildVideoEffects(context, project)
        val audioProcessors = listOf(
            VoicePriorityAudioProcessor(
                gainDb = project.audioMix.voiceGainDb,
                antiClipping = project.audioMix.antiClippingLimiter,
                preserveVoice = project.audioMix.preserveOriginalVoice
            )
        )

        val editedClips = keptRanges.map { range ->
            val mediaItem = MediaItem.Builder()
                .setUri(sourceUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(range.first)
                        .setEndPositionMs(range.last)
                        .build()
                )
                .build()
            EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val mainSequence = EditedMediaItemSequence.withAudioAndVideoFrom(editedClips)

        val sequences = mutableListOf(mainSequence)
        val musicFile = resolveMusicFile(context, project)
        if (musicFile != null && musicFile.exists() && project.audioMix.musicVolume > 0.01f) {
            val musicItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(musicFile)))
                .setEffects(
                    Effects(
                        listOf(
                            VoicePriorityAudioProcessor(
                                gainDb = -16f * (1f - project.audioMix.musicVolume),
                                antiClipping = true,
                                preserveVoice = true
                            )
                        ),
                        emptyList()
                    )
                )
                .build()
            val musicSequence = EditedMediaItemSequence.withAudioFrom(listOf(musicItem))
                .buildUpon()
                .setIsLooping(true)
                .build()
            sequences.add(musicSequence)
        }

        val composition = Composition.Builder(sequences).build()
        val mime = if (project.exportConfig.codec.mimeType == MimeTypes.VIDEO_H265) {
            MimeTypes.VIDEO_H265
        } else {
            MimeTypes.VIDEO_H264
        }

        return runTransformerOnMainThread(context, composition, outFile, mime, project, onProgress)
    }

    private suspend fun runTransformerOnMainThread(
        context: Context,
        composition: Composition,
        outFile: File,
        videoMime: String,
        project: VideoProject,
        onProgress: (Int) -> Unit
    ): ExportOutcome = suspendCancellableCoroutine { cont ->
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(videoMime)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(comp: Composition, exportResult: ExportResult) {
                        onProgress(100)
                        if (cont.isActive) {
                            cont.resume(
                                ExportOutcome(
                                    outputFile = outFile,
                                    fileSizeBytes = outFile.length(),
                                    durationMs = exportResult.durationMs.takeIf { it > 0 } ?: project.totalRawDurationMs,
                                    width = project.exportConfig.resolution.width,
                                    height = project.exportConfig.resolution.height,
                                    codecMime = videoMime
                                )
                            )
                        }
                    }

                    override fun onError(comp: Composition, exportResult: ExportResult, exception: ExportException) {
                        if (cont.isActive) {
                            cont.resumeWithException(exception)
                        }
                    }
                })
                .build()

            transformer.start(composition, outFile.absolutePath)

            val holder = ProgressHolder()
            val pollRunnable = object : Runnable {
                override fun run() {
                    if (!cont.isActive) return
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(holder.progress.coerceIn(0, 99))
                    }
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        mainHandler.postDelayed(this, 350L)
                    }
                }
            }
            mainHandler.postDelayed(pollRunnable, 350L)

            cont.invokeOnCancellation {
                mainHandler.post { transformer.cancel() }
            }
        }
    }

    private fun buildVideoEffects(context: Context, project: VideoProject): List<Effect> {
        val effects = mutableListOf<Effect>()
        val grade = project.colorGrade

        // 1. Exposure & Color Grading
        val presetContrast = when (grade.preset) {
            ColorLutPreset.MOODY_NOIR -> grade.contrast + 0.16f
            ColorLutPreset.VIBRANT_CREATOR -> grade.contrast + 0.10f
            else -> grade.contrast
        }
        if (presetContrast != 0f) {
            effects.add(Contrast(presetContrast.coerceIn(-0.8f, 0.8f)))
        }

        val satShift = when (grade.preset) {
            ColorLutPreset.MOODY_NOIR -> (grade.saturation - 0.18f) * 100f
            ColorLutPreset.VIBRANT_CREATOR -> (grade.saturation + 0.22f) * 100f
            else -> grade.saturation * 100f
        }
        if (satShift != 0f || grade.exposure != 0f) {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation(satShift.coerceIn(-100f, 100f))
                    .adjustLightness((grade.exposure * 25f).coerceIn(-50f, 50f))
                    .build()
            )
        }

        val rBoost = (1f + grade.warmth * 0.14f).coerceIn(0.75f, 1.3f)
        val bBoost = (1f - grade.warmth * 0.14f + if (grade.preset == ColorLutPreset.TEAL_ORANGE) 0.05f else 0f).coerceIn(0.75f, 1.3f)
        if (grade.warmth != 0f || grade.preset == ColorLutPreset.TEAL_ORANGE) {
            effects.add(
                RgbAdjustment.Builder()
                    .setRedScale(rBoost)
                    .setBlueScale(bBoost)
                    .build()
            )
        }

        // 2. Dynamic Smooth Zoom (Hook / Climax punch-in)
        val zoomWindows = project.decisions.filter { it.type == DecisionType.ZOOM && it.isEnabled }
        if (grade.dynamicZoomEnabled && zoomWindows.isNotEmpty()) {
            effects.add(
                MatrixTransformation { ptsUs ->
                    val tMs = ptsUs / 1000L
                    val activeZoom = zoomWindows.firstOrNull { tMs in it.startMs..it.endMs }
                    Matrix().apply {
                        if (activeZoom != null) {
                            val span = (activeZoom.endMs - activeZoom.startMs).coerceAtLeast(500L)
                            val p = ((tMs - activeZoom.startMs).toFloat() / span).coerceIn(0f, 1f)
                            val scale = 1.0f + 0.12f * kotlin.math.sin(p * Math.PI).toFloat()
                            postScale(scale, scale)
                        }
                    }
                }
            )
        }

        // 3. Resolution Scaling (720p / 1080p / 2K / 4K)
        val targetH = project.exportConfig.resolution.height
        effects.add(Presentation.createForHeight(targetH))

        // 4. Burn-in Subtitles & Motion Graphics Overlay
        if (project.exportConfig.burnInSubtitles || project.exportConfig.burnInMotionGraphics) {
            val overlay = BitmapOverlayRenderer.createExportOverlay(
                context = context,
                width = 720,
                height = 405,
                subtitles = project.subtitles,
                subtitleStyle = project.subtitleStyle,
                graphics = project.graphics,
                burnSubtitles = project.exportConfig.burnInSubtitles,
                burnGraphics = project.exportConfig.burnInMotionGraphics
            )
            effects.add(OverlayEffect(listOf(overlay)))
        }

        return effects
    }

    private fun resolveMusicFile(context: Context, project: VideoProject): File? {
        project.audioMix.selectedMusicPath?.let { p ->
            val f = File(p)
            if (f.exists()) return f
        }
        val id = project.audioMix.selectedMusicTrackId ?: return null
        return File(context.filesDir, "audio_library/$id.wav")
    }

    fun saveToDeviceGallery(context: Context, sourceFile: File, displayName: String): Uri? {
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "$displayName.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ZMediaEditor")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Throwable) {
            null
        }
    }
}
