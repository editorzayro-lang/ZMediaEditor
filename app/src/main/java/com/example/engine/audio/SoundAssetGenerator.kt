package com.example.engine.audio

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class StudioAudioAsset(
    val id: String,
    val title: String,
    val category: String, // "Music" or "SFX"
    val mood: String,
    val durationMs: Long,
    val filePath: String
)

object SoundAssetGenerator {

    private const val SAMPLE_RATE = 44100

    suspend fun ensureBuiltInAssets(context: Context): List<StudioAudioAsset> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio_library").apply { mkdirs() }

        val assets = listOf(
            Triple("music_ambient_pulse", "Midnight Studio Pulse", "Cinematic Ambient • 92 BPM") to 12_000L,
            Triple("music_creator_drive", "Creator Kinetic Drive", "Upbeat Tech • 116 BPM") to 10_000L,
            Triple("music_lofi_focus", "Warm Documentary Pad", "Lo-Fi Acoustic • 84 BPM") to 12_000L
        )

        val out = mutableListOf<StudioAudioAsset>()
        assets.forEachIndexed { idx, (meta, durationMs) ->
            val file = File(dir, "${meta.first}.wav")
            if (!file.exists()) {
                writeSynthesizedMusicWav(file, durationMs, variant = idx)
            }
            out.add(
                StudioAudioAsset(
                    id = meta.first,
                    title = meta.second,
                    category = "Music",
                    mood = meta.third,
                    durationMs = durationMs,
                    filePath = file.absolutePath
                )
            )
        }

        val sfxSpecs = listOf(
            Triple("sfx_whoosh", "Air Whoosh Transition", "sfx_whoosh.wav") to 550L,
            Triple("sfx_impact", "Cinema Sub Impact", "sfx_impact.wav") to 750L,
            Triple("sfx_pop", "Crisp Callout Pop", "sfx_pop.wav") to 220L,
            Triple("sfx_click", "Studio Mechanical Click", "sfx_click.wav") to 140L,
            Triple("sfx_riser", "Scene Tension Riser", "sfx_riser.wav") to 1400L
        )

        sfxSpecs.forEach { (meta, durationMs) ->
            val file = File(dir, meta.third)
            if (!file.exists()) {
                writeSynthesizedSfxWav(file, meta.first, durationMs)
            }
            out.add(
                StudioAudioAsset(
                    id = meta.first,
                    title = meta.second,
                    category = "SFX",
                    mood = "Royalty-Free Studio SFX",
                    durationMs = durationMs,
                    filePath = file.absolutePath
                )
            )
        }
        out
    }

    private fun writeSynthesizedMusicWav(file: File, durationMs: Long, variant: Int) {
        val totalSamples = ((durationMs / 1000.0) * SAMPLE_RATE).toInt()
        val pcm = ShortArray(totalSamples)
        val rootFreq = when (variant) {
            0 -> 110.0 // A2
            1 -> 130.81 // C3
            else -> 98.0 // G2
        }
        val chordRatios = doubleArrayOf(1.0, 1.5, 2.0, 2.378) // Warm sus/min7 voicing

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val barPos = (t * (if (variant == 1) 1.93 else 1.5)) % 1.0
            val pulseEnv = 0.55 + 0.45 * sin(2.0 * PI * barPos)
            var sample = 0.0
            for ((k, ratio) in chordRatios.withIndex()) {
                val freq = rootFreq * ratio
                sample += sin(2.0 * PI * freq * t + k * 0.4) * (0.28 / (k + 1))
            }
            // Gentle sub bass beat on quarter notes
            val beatEnv = exp(-barPos * 6.5)
            sample += sin(2.0 * PI * (rootFreq * 0.5) * t) * 0.25 * beatEnv

            // Smooth loop crossfade edges
            val fadeSamples = SAMPLE_RATE / 4
            val edgeEnv = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }

            val finalVal = (sample * pulseEnv * edgeEnv * 14000.0).toInt().coerceIn(-32767, 32767)
            pcm[i] = finalVal.toShort()
        }
        writeWavFile(file, pcm)
    }

    private fun writeSynthesizedSfxWav(file: File, id: String, durationMs: Long) {
        val totalSamples = ((durationMs / 1000.0) * SAMPLE_RATE).toInt()
        val pcm = ShortArray(totalSamples)
        val rng = Random(id.hashCode())
        var lpFilter = 0.0

        for (i in 0 until totalSamples) {
            val p = i.toDouble() / totalSamples
            val t = i.toDouble() / SAMPLE_RATE
            val v = when (id) {
                "sfx_whoosh" -> {
                    val env = sin(PI * p)
                    val noise = rng.nextDouble(-1.0, 1.0)
                    val alpha = 0.04 + 0.25 * sin(PI * p)
                    lpFilter += alpha * (noise - lpFilter)
                    lpFilter * env * 0.85
                }
                "sfx_impact" -> {
                    val env = exp(-p * 5.0)
                    val freq = 95.0 * exp(-p * 2.2) + 32.0
                    sin(2.0 * PI * freq * t) * env * 0.9
                }
                "sfx_pop" -> {
                    val env = exp(-p * 11.0)
                    val freq = 320.0 + 480.0 * exp(-p * 8.0)
                    sin(2.0 * PI * freq * t) * env * 0.8
                }
                "sfx_click" -> {
                    val env = exp(-p * 18.0)
                    sin(2.0 * PI * 1450.0 * t) * env * 0.7
                }
                else -> { // sfx_riser
                    val env = p * p
                    val freq = 140.0 + 780.0 * (p * p)
                    sin(2.0 * PI * freq * t) * env * 0.75
                }
            }
            pcm[i] = (v * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        writeWavFile(file, pcm)
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            val buf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) buf.putShort(s)
            fos.write(buf.array())
        }
    }
}

class SoundPreviewPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var activeId: String? = null

    fun togglePlay(assetId: String, filePath: String, onFinished: () -> Unit): Boolean {
        if (activeId == assetId && mediaPlayer?.isPlaying == true) {
            stop()
            return false
        }
        stop()
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener {
                    activeId = null
                    onFinished()
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            activeId = assetId
            true
        } catch (_: Throwable) {
            activeId = null
            false
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        activeId = null
    }
}
