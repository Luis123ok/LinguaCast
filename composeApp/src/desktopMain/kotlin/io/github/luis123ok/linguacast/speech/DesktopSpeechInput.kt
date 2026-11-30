package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine
import kotlin.math.sqrt

/**
 * Desktop microphone input. The JVM has no built-in speech recognizer, so we:
 * 1. capture 16 kHz mono audio with `javax.sound`,
 * 2. cut it into utterances with a simple energy-based voice activity detector,
 * 3. emit each utterance as WAV — Gemini transcribes, detects the language and translates it in one call.
 *
 * Because Gemini hears the audio, the spoken language is detected automatically.
 */
class DesktopSpeechInput(private val scope: CoroutineScope) : SpeechInput {
    override val engineName = "Microphone → Gemini audio"
    override val supportsAutoLanguage = true

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 16)
    override val events: Flow<SpeechEvent> = _events.asSharedFlow()

    private val format = AudioFormat(SAMPLE_RATE.toFloat(), 16, 1, true, false)
    private var job: Job? = null

    override fun start(language: Language?) {
        if (job?.isActive == true) return
        job = scope.launch(Dispatchers.IO) {
            val line = try {
                AudioSystem.getTargetDataLine(format).apply { open(format) }
            } catch (e: LineUnavailableException) {
                _events.tryEmit(SpeechEvent.Error("Microphone not available: ${e.message}"))
                return@launch
            } catch (e: IllegalArgumentException) {
                _events.tryEmit(SpeechEvent.Error("No microphone found."))
                return@launch
            }
            _isListening.value = true
            try {
                captureLoop(line)
            } finally {
                line.stop()
                line.close()
                _isListening.value = false
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        _isListening.value = false
    }

    private fun CoroutineScope.captureLoop(line: TargetDataLine) {
        line.start()
        val frame = ByteArray(FRAME_BYTES)
        val utterance = ByteArrayOutputStream()
        var speaking = false
        var silentFrames = 0
        var noiseFloor = 300.0

        while (isActive) {
            val read = line.read(frame, 0, frame.size)
            if (read <= 0) continue
            val rms = rms(frame, read)
            val threshold = maxOf(MIN_THRESHOLD, noiseFloor * 3)

            if (rms > threshold) {
                if (!speaking) {
                    speaking = true
                    _events.tryEmit(SpeechEvent.Partial("(listening…)"))
                }
                silentFrames = 0
            } else {
                // Slowly learn the room's background noise level while nobody speaks.
                if (!speaking) noiseFloor = noiseFloor * 0.95 + rms * 0.05
                silentFrames++
            }

            if (speaking) {
                utterance.write(frame, 0, read)
                val tooLong = utterance.size() >= MAX_UTTERANCE_BYTES
                if (silentFrames >= END_SILENCE_FRAMES || tooLong) {
                    val pcm = utterance.toByteArray()
                    utterance.reset()
                    speaking = false
                    silentFrames = 0
                    _events.tryEmit(SpeechEvent.Partial(""))
                    if (pcm.size >= MIN_UTTERANCE_BYTES) _events.tryEmit(SpeechEvent.Audio(pcmToWav(pcm)))
                }
            }
        }
    }

    private fun rms(buffer: ByteArray, length: Int): Double {
        val samples = ByteBuffer.wrap(buffer, 0, length).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        var sum = 0.0
        val count = samples.remaining()
        while (samples.hasRemaining()) {
            val s = samples.get().toDouble()
            sum += s * s
        }
        return if (count == 0) 0.0 else sqrt(sum / count)
    }

    private fun pcmToWav(pcm: ByteArray): ByteArray {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcm.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM header size
            putShort(1.toShort()) // PCM format
            putShort(1.toShort()) // mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // byte rate
            putShort(2.toShort()) // block align
            putShort(16.toShort()) // bits per sample
            put("data".toByteArray())
            putInt(pcm.size)
        }
        return header.array() + pcm
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val FRAME_MS = 30
        const val FRAME_BYTES = SAMPLE_RATE * 2 * FRAME_MS / 1000
        const val MIN_THRESHOLD = 700.0
        const val END_SILENCE_FRAMES = 900 / FRAME_MS // 0.9 s of silence ends an utterance
        const val MIN_UTTERANCE_BYTES = SAMPLE_RATE * 2 * 6 / 10 // ignore clicks shorter than 0.6 s
        const val MAX_UTTERANCE_BYTES = SAMPLE_RATE * 2 * 15 // cut at 15 s
    }
}
