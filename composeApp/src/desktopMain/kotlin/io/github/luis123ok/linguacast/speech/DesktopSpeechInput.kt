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
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine

/**
 * Desktop microphone input. The JVM has no built-in speech recognizer, so we capture 16 kHz mono audio
 * with `javax.sound`, cut it into utterances with the shared [VoiceActivityDetector], and emit each one
 * as WAV: Gemini transcribes it, detects the language and translates it in a single call.
 */
class DesktopSpeechInput(private val scope: CoroutineScope) : SpeechInput {
    override val engineName = "Microphone + Gemini audio"
    override val supportsAutoLanguage = true

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _level = MutableStateFlow(0f)
    override val level: StateFlow<Float> = _level.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 16)
    override val events: Flow<SpeechEvent> = _events.asSharedFlow()

    private val format = AudioFormat(VoiceActivityDetector.SAMPLE_RATE.toFloat(), 16, 1, true, false)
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
                _level.value = 0f
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        _isListening.value = false
        _level.value = 0f
    }

    private fun CoroutineScope.captureLoop(line: TargetDataLine) {
        line.start()
        val frame = ByteArray(VoiceActivityDetector.FRAME_BYTES)
        val detector = VoiceActivityDetector()
        while (isActive) {
            val read = line.read(frame, 0, frame.size)
            if (read <= 0) continue
            val result = detector.process(frame, read)
            _level.value = detector.level
            _events.emitFor(result)
        }
    }
}
