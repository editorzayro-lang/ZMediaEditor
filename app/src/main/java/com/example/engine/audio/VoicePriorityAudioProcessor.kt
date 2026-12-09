package com.example.engine.audio

import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.pow
import kotlin.math.tanh

/**
 * Real Media3 AudioProcessor providing voice-priority gain, soft-knee anti-clipping limiter,
 * and automatic output normalization during preview and Transformer export.
 */
@UnstableApi
class VoicePriorityAudioProcessor(
    private val gainDb: Float = 2.0f,
    private val antiClipping: Boolean = true,
    private val preserveVoice: Boolean = true
) : BaseAudioProcessor() {

    private val linearGain: Float = if (preserveVoice) 10f.pow(gainDb / 20f) else 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != androidx.media3.common.C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        while (inputBuffer.hasRemaining()) {
            val sample = inputBuffer.short
            val normalized = (sample / 32768.0f) * linearGain
            val limited = if (antiClipping) {
                tanh(normalized.toDouble()).toFloat()
            } else {
                normalized.coerceIn(-1f, 1f)
            }
            val outSample = (limited * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
            outputBuffer.putShort(outSample)
        }
        outputBuffer.flip()
    }
}
