package io.github.luis123ok.linguacast.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/** Reads translations aloud with Android's built-in text-to-speech engine. */
class AndroidTextToSpeaker(context: Context) : TextToSpeaker {
    private val ready = CompletableDeferred<Boolean>()
    private val pending = mutableMapOf<String, () -> Unit>()

    private val tts = TextToSpeech(context.applicationContext) { status ->
        ready.complete(status == TextToSpeech.SUCCESS)
    }.apply {
        setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) = finish(utteranceId)

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = finish(utteranceId)

                override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId)
            },
        )
    }

    override suspend fun speak(text: String, language: Language) {
        if (text.isBlank() || !ready.await()) return
        tts.language = Locale.forLanguageTag(language.speechLocale)
        val id = UUID.randomUUID().toString()
        suspendCancellableCoroutine { continuation ->
            synchronized(pending) { pending[id] = { if (continuation.isActive) continuation.resume(Unit) } }
            continuation.invokeOnCancellation { tts.stop() }
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) finish(id)
        }
    }

    override fun stop() {
        tts.stop()
        val callbacks = synchronized(pending) { pending.values.toList().also { pending.clear() } }
        callbacks.forEach { it() }
    }

    override fun release() {
        stop()
        tts.shutdown()
    }

    private fun finish(id: String?) {
        val callback = synchronized(pending) { pending.remove(id) }
        callback?.invoke()
    }
}
