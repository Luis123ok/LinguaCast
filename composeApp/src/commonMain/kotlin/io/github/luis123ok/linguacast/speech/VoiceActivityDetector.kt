package io.github.luis123ok.linguacast.speech

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.math.sqrt

/**
 * Cuts a stream of 16-bit mono PCM audio into utterances using the energy of each frame.
 * Pure Kotlin, shared by every platform that records raw audio (Android "Auto" mode and Desktop).
 */
class VoiceActivityDetector(
    private val sampleRate: Int = SAMPLE_RATE,
    private val endSilenceMs: Int = 700,
    private val minUtteranceMs: Int = 500,
    private val maxUtteranceMs: Int = 15_000,
) {
    /** What happened after feeding one frame. */
    sealed interface Result {
        data object Silence : Result
        data object SpeechStarted : Result
        data object Speaking : Result

        /** A finished utterance as a ready-to-send WAV file (null when it was too short to matter). */
        class SpeechEnded(val wav: ByteArray?) : Result
    }

    /** Loudness of the last frame from 0 to 1, handy for a level meter. */
    var level: Float = 0f
        private set

    private val buffer = PcmBuffer()
    private var speaking = false
    private var silentMs = 0
    private var noiseFloor = 300.0

    fun process(frame: ByteArray, length: Int = frame.size): Result {
        if (length <= 0) return Result.Silence
        val frameMs = length * 1000 / (sampleRate * 2)
        val rms = rms(frame, length)
        level = (rms / LEVEL_FULL_SCALE).coerceIn(0.0, 1.0).toFloat()
        val loud = rms > maxOf(MIN_THRESHOLD, noiseFloor * NOISE_FACTOR)

        if (!speaking) {
            if (!loud) {
                // Slowly learn the room's background noise while nobody speaks.
                noiseFloor = noiseFloor * 0.95 + rms * 0.05
                return Result.Silence
            }
            speaking = true
            silentMs = 0
            buffer.reset()
            buffer.write(frame, length)
            return Result.SpeechStarted
        }

        buffer.write(frame, length)
        silentMs = if (loud) 0 else silentMs + frameMs
        val durationMs = buffer.size * 1000 / (sampleRate * 2)
        if (silentMs < endSilenceMs && durationMs < maxUtteranceMs) return Result.Speaking

        speaking = false
        val pcm = buffer.toByteArray()
        buffer.reset()
        val wav = if (durationMs - silentMs >= minUtteranceMs) Wav.fromPcm16Mono(pcm, sampleRate) else null
        return Result.SpeechEnded(wav)
    }

    private fun rms(frame: ByteArray, length: Int): Double {
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < length) {
            val sample = ((frame[i + 1].toInt() shl 8) or (frame[i].toInt() and 0xFF)).toShort().toDouble()
            sum += sample * sample
            count++
            i += 2
        }
        return if (count == 0) 0.0 else sqrt(sum / count)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val FRAME_MS = 30
        const val FRAME_BYTES = SAMPLE_RATE * 2 * FRAME_MS / 1000
        private const val MIN_THRESHOLD = 700.0
        private const val NOISE_FACTOR = 3.0
        private const val LEVEL_FULL_SCALE = 6_000.0
    }
}

/** Minimal growable byte buffer (no java.io in common code). */
private class PcmBuffer {
    private var data = ByteArray(64 * 1024)
    var size = 0
        private set

    fun write(bytes: ByteArray, length: Int) {
        if (size + length > data.size) data = data.copyOf(maxOf(data.size * 2, size + length))
        bytes.copyInto(data, size, 0, length)
        size += length
    }

    fun toByteArray(): ByteArray = data.copyOf(size)

    fun reset() {
        size = 0
    }
}

/** Builds a WAV file (RIFF header + PCM samples) that Gemini can transcribe. */
object Wav {
    fun fromPcm16Mono(pcm: ByteArray, sampleRate: Int): ByteArray {
        val header = ByteArray(HEADER_SIZE)
        fun ascii(offset: Int, text: String) = text.forEachIndexed { i, c -> header[offset + i] = c.code.toByte() }
        fun int32(offset: Int, value: Int) = repeat(4) { header[offset + it] = (value shr (8 * it)).toByte() }
        fun int16(offset: Int, value: Int) = repeat(2) { header[offset + it] = (value shr (8 * it)).toByte() }

        ascii(0, "RIFF")
        int32(4, 36 + pcm.size)
        ascii(8, "WAVE")
        ascii(12, "fmt ")
        int32(16, 16) // PCM chunk size
        int16(20, 1) // PCM format
        int16(22, 1) // mono
        int32(24, sampleRate)
        int32(28, sampleRate * 2) // byte rate
        int16(32, 2) // block align
        int16(34, 16) // bits per sample
        ascii(36, "data")
        int32(40, pcm.size)
        return header + pcm
    }

    private const val HEADER_SIZE = 44
}

/** Turns detector results into speech events (shared by the raw-audio inputs). */
internal fun MutableSharedFlow<SpeechEvent>.emitFor(result: VoiceActivityDetector.Result) {
    when (result) {
        VoiceActivityDetector.Result.SpeechStarted -> tryEmit(SpeechEvent.Partial("(listening…)"))
        is VoiceActivityDetector.Result.SpeechEnded -> {
            tryEmit(SpeechEvent.Partial(""))
            result.wav?.let { tryEmit(SpeechEvent.Audio(it)) }
        }
        else -> Unit
    }
}
