package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.ai.DemoScript
import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Plays the scripted demo conversation word by word, as if someone were speaking. */
class DemoSpeechInput(private val scope: CoroutineScope) : SpeechInput {
    override val engineName = "Demo script"
    override val supportsAutoLanguage = true

    private val _isListening = MutableStateFlow(false)
    override val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(extraBufferCapacity = 64)
    override val events: Flow<SpeechEvent> = _events.asSharedFlow()

    private var nextLine = 0
    private var job: Job? = null

    override fun start(language: Language?) {
        if (job?.isActive == true) return
        _isListening.value = true
        job = scope.launch {
            while (nextLine < DemoScript.size) {
                val line = DemoScript[nextLine]
                val words = line.text.split(" ")
                for (i in words.indices) {
                    delay(WORD_DELAY_MS)
                    _events.emit(SpeechEvent.Partial(words.take(i + 1).joinToString(" ")))
                }
                _events.emit(SpeechEvent.Final(line.text, line.language, line.speaker))
                nextLine++
                delay(PAUSE_MS)
            }
            nextLine = 0
            _isListening.value = false
        }
    }

    override fun stop() {
        job?.cancel()
        _isListening.value = false
    }

    private companion object {
        const val WORD_DELAY_MS = 170L
        const val PAUSE_MS = 1_400L
    }
}
