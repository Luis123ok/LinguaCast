package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Reads translations aloud with the browser's `speechSynthesis`, through Kotlin/Wasm JS interop. */
class WebTextToSpeaker : TextToSpeaker {

    override suspend fun speak(text: String, language: Language) {
        if (text.isBlank()) return
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { cancelSpeech() }
            val started = speakText(text, language.speechLocale) {
                if (continuation.isActive) continuation.resume(Unit)
            }
            if (!started && continuation.isActive) continuation.resume(Unit)
        }
    }

    override fun stop() = cancelSpeech()
}

private fun speakText(text: String, lang: String, onEnd: () -> Unit): Boolean = js(
    """{
    if (!window.speechSynthesis) return false;
    const u = new SpeechSynthesisUtterance(text);
    u.lang = lang;
    const voice = window.speechSynthesis.getVoices().find(v => v.lang && v.lang.toLowerCase().startsWith(lang.substring(0, 2).toLowerCase()));
    if (voice) u.voice = voice;
    u.onend = () => onEnd();
    u.onerror = () => onEnd();
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(u);
    return true;
}""",
)

private fun cancelSpeech(): Unit = js("{ if (window.speechSynthesis) window.speechSynthesis.cancel(); }")
