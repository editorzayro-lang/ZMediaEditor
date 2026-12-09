package com.example.engine.video

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates a real, locally encoded H.264 + AAC MP4 test video (~12 seconds)
 * containing animated studio scenes, speech-cadence tone bursts, and an intentional
 * 2.4-second dead-air gap so users without external footage can test the full
 * AI Analysis -> Director Plan -> Media3 Transformer Export pipeline end-to-end.
 */
object SampleStudioVideoGenerator {

    suspend fun createDemoFootage(context: Context): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "demo_media").apply { mkdirs() }
        val outFile = File(dir, "z_studio_raw_take_${System.currentTimeMillis()}.mp4")

        val width = 640
        val height = 360
        val fps = 24
        val durationSec = 10
        val totalFrames = fps * durationSec

        val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 1_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val sampleRate = 44100
        val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)

        videoEncoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = videoEncoder.createInputSurface()
        videoEncoder.start()

        audioEncoder.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        audioEncoder.start()

        var videoTrack = -1
        var audioTrack = -1
        var muxerStarted = false

        val vInfo = MediaCodec.BufferInfo()
        val aInfo = MediaCodec.BufferInfo()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textSize = 18f
        }

        try {
            // 1. Render all video frames onto encoder Surface
            for (frameIdx in 0 until totalFrames) {
                val tSec = frameIdx.toFloat() / fps
                val canvas: Canvas = inputSurface.lockCanvas(null)
                try {
                    val isDeadGap = tSec in 3.2f..5.6f
                    val bg1 = if (isDeadGap) Color.rgb(18, 18, 22) else Color.rgb(12, 22, 38)
                    val bg2 = if (tSec > 6.5f) Color.rgb(34, 18, 44) else Color.rgb(9, 12, 20)
                    paint.shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        bg1, bg2, Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                    paint.shader = null

                    // Animated studio accent orb
                    paint.color = if (isDeadGap) Color.argb(60, 255, 77, 109) else Color.argb(120, 0, 229, 255)
                    val cx = width * (0.2f + 0.6f * ((tSec / durationSec)))
                    val cy = height * 0.45f + 26f * sin(tSec * 2.4f)
                    canvas.drawCircle(cx, cy, 48f, paint)

                    val sceneLabel = when {
                        tSec < 3.2f -> "SCENE 1: OPENING HOOK"
                        isDeadGap -> "RAW GAP (SILENCE / DEAD AIR)"
                        tSec < 7.8f -> "SCENE 2: CORE STORY INSIGHT"
                        else -> "SCENE 3: OUTRO TAKEAWAY"
                    }
                    canvas.drawText(sceneLabel, 36f, 64f, textPaint)
                    canvas.drawText("Z MEDIA RAW TEST FOOTAGE • ${"%.1f".format(tSec)}s", 36f, 96f, subPaint)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainVideoEncoder(videoEncoder, vInfo, muxer) { fmt ->
                    videoTrack = muxer.addTrack(fmt)
                    if (audioTrack >= 0 && !muxerStarted) {
                        muxer.start()
                        muxerStarted = true
                    }
                }.let {
                    if (muxerStarted && it.isNotEmpty()) {
                        it.forEach { (buf, info) -> muxer.writeSampleData(videoTrack, buf, info) }
                    }
                }
            }
            videoEncoder.signalEndOfInputStream()

            // Feed audio samples (1024 samples per AAC frame)
            val totalSamples = sampleRate * durationSec
            val samplesPerFrame = 1024
            var sampleCursor = 0
            val pendingAudio = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            val pendingVideo = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()

            // Drain remaining video until EOS
            var vDone = false
            while (!vDone) {
                val outIdx = videoEncoder.dequeueOutputBuffer(vInfo, 5000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (videoTrack < 0) videoTrack = muxer.addTrack(videoEncoder.outputFormat)
                } else if (outIdx >= 0) {
                    val outBuf = videoEncoder.getOutputBuffer(outIdx)
                    if (outBuf != null && vInfo.size > 0 && (vInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        val copy = ByteArray(vInfo.size)
                        outBuf.position(vInfo.offset)
                        outBuf.get(copy)
                        val infoCopy = MediaCodec.BufferInfo().apply {
                            set(0, vInfo.size, vInfo.presentationTimeUs, vInfo.flags)
                        }
                        pendingVideo.add(copy to infoCopy)
                    }
                    videoEncoder.releaseOutputBuffer(outIdx, false)
                    if ((vInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) vDone = true
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    vDone = true
                }
            }

            // Encode AAC audio track
            var aInputDone = false
            var aOutputDone = false
            while (!aOutputDone) {
                if (!aInputDone) {
                    val inIdx = audioEncoder.dequeueInputBuffer(5000L)
                    if (inIdx >= 0) {
                        val inBuf = audioEncoder.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        if (sampleCursor >= totalSamples) {
                            audioEncoder.queueInputBuffer(
                                inIdx, 0, 0,
                                (sampleCursor * 1_000_000L) / sampleRate,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            aInputDone = true
                        } else {
                            val count = minOf(samplesPerFrame, totalSamples - sampleCursor)
                            for (i in 0 until count) {
                                val absIdx = sampleCursor + i
                                val tSec = absIdx.toDouble() / sampleRate
                                val isDeadGap = tSec in 3.2..5.6
                                val amp = if (isDeadGap) 200.0 else 11000.0 * (0.6 + 0.4 * sin(2 * PI * 3.0 * tSec))
                                val sample = (amp * sin(2 * PI * 240.0 * tSec)).toInt().coerceIn(-32767, 32767)
                                inBuf.put((sample and 0xFF).toByte())
                                inBuf.put(((sample shr 8) and 0xFF).toByte())
                            }
                            audioEncoder.queueInputBuffer(
                                inIdx, 0, count * 2,
                                (sampleCursor * 1_000_000L) / sampleRate, 0
                            )
                            sampleCursor += count
                        }
                    }
                }
                val outIdx = audioEncoder.dequeueOutputBuffer(aInfo, 5000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (audioTrack < 0) audioTrack = muxer.addTrack(audioEncoder.outputFormat)
                } else if (outIdx >= 0) {
                    val outBuf = audioEncoder.getOutputBuffer(outIdx)
                    if (outBuf != null && aInfo.size > 0 && (aInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        val copy = ByteArray(aInfo.size)
                        outBuf.position(aInfo.offset)
                        outBuf.get(copy)
                        val infoCopy = MediaCodec.BufferInfo().apply {
                            set(0, aInfo.size, aInfo.presentationTimeUs, aInfo.flags)
                        }
                        pendingAudio.add(copy to infoCopy)
                    }
                    audioEncoder.releaseOutputBuffer(outIdx, false)
                    if ((aInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) aOutputDone = true
                }
            }

            if (videoTrack >= 0 && audioTrack >= 0 && !muxerStarted) {
                muxer.start()
                muxerStarted = true
            }
            if (muxerStarted) {
                pendingVideo.forEach { (bytes, info) ->
                    muxer.writeSampleData(videoTrack, ByteBuffer.wrap(bytes), info)
                }
                pendingAudio.forEach { (bytes, info) ->
                    muxer.writeSampleData(audioTrack, ByteBuffer.wrap(bytes), info)
                }
            }
        } finally {
            try {
                videoEncoder.stop()
                videoEncoder.release()
            } catch (_: Throwable) {
            }
            try {
                audioEncoder.stop()
                audioEncoder.release()
            } catch (_: Throwable) {
            }
            try {
                if (muxerStarted) muxer.stop()
                muxer.release()
            } catch (_: Throwable) {
            }
            try {
                inputSurface.release()
            } catch (_: Throwable) {
            }
        }

        Uri.fromFile(outFile)
    }

    private fun drainVideoEncoder(
        encoder: MediaCodec,
        info: MediaCodec.BufferInfo,
        muxer: MediaMuxer,
        onFormat: (MediaFormat) -> Unit
    ): List<Pair<ByteBuffer, MediaCodec.BufferInfo>> {
        val out = mutableListOf<Pair<ByteBuffer, MediaCodec.BufferInfo>>()
        while (true) {
            val idx = encoder.dequeueOutputBuffer(info, 0L)
            if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                onFormat(encoder.outputFormat)
            } else if (idx >= 0) {
                val buf = encoder.getOutputBuffer(idx)
                if (buf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                    val clone = ByteBuffer.allocate(info.size)
                    buf.position(info.offset)
                    buf.limit(info.offset + info.size)
                    clone.put(buf)
                    clone.flip()
                    val infoCopy = MediaCodec.BufferInfo().apply {
                        set(0, info.size, info.presentationTimeUs, info.flags)
                    }
                    out.add(clone to infoCopy)
                }
                encoder.releaseOutputBuffer(idx, false)
            } else {
                break
            }
        }
        return out
    }
}
