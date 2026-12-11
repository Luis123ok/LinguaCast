package io.github.luis123ok.linguacast.ai

import io.github.luis123ok.linguacast.model.Analysis
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment

/** Result of translating one utterance. */
data class TranslationResult(
    /** Cleaned-up transcript (for audio input this is the transcription itself). */
    val transcript: String,
    val language: Language?,
    val translation: String,
)

/** Result of translating one utterance into every language of a meeting. */
data class MultiTranslation(
    val transcript: String,
    val language: Language?,
    /** Translation per participant language; the spoken language maps to the transcript itself. */
    val translations: Map<Language, String>,
)

/** Output language for the live analysis panel. */
enum class AnalysisLanguage(val label: String, val englishName: String) {
    ENGLISH("English", "English"),
    SPANISH("Español", "Spanish"),
    RUSSIAN("Русский", "Russian"),
    CHINESE("中文", "Simplified Chinese"),
    HINDI("हिन्दी", "Hindi"),
    ARABIC("العربية", "Arabic"),
    FRENCH("Français", "French"),
    PORTUGUESE("Português", "Portuguese"),
    GERMAN("Deutsch", "German"),
    JAPANESE("日本語", "Japanese"),
    ;

    companion object {
        /** The analysis is written in the user's own language. */
        fun of(language: Language): AnalysisLanguage = entries.firstOrNull { it.name == language.name } ?: ENGLISH
    }
}

/**
 * The AI brain of the app. Every platform uses the same implementation from `commonMain`;
 * only the way speech reaches it differs.
 */
interface TranslationEngine {
    /** Detects the language of [text] and translates it into the other language of [pair]. */
    suspend fun translate(text: String, hint: Language?, pair: LanguagePair, context: List<Segment>): TranslationResult

    /** Transcribes a short WAV clip, detects its language and translates it in a single call. */
    suspend fun transcribeAndTranslate(wav: ByteArray, pair: LanguagePair, context: List<Segment>): TranslationResult

    /**
     * Meetings: detects the language of [text] and translates it into all [targets] at once.
     * The default falls back to a single pair translation, which is enough for the demo engine and tests.
     */
    suspend fun translateForAll(text: String, hint: Language?, targets: Set<Language>, context: List<Segment>): MultiTranslation {
        val pair = pairFor(hint, targets)
        return translate(text, hint, pair, context).toMulti(pair)
    }

    /** Meetings: transcribes a WAV clip and translates it into all [targets] at once. */
    suspend fun transcribeForAll(wav: ByteArray, targets: Set<Language>, context: List<Segment>): MultiTranslation {
        val pair = pairFor(null, targets)
        return transcribeAndTranslate(wav, pair, context).toMulti(pair)
    }

    /** Summarizes the conversation and estimates its tone. */
    suspend fun analyze(segments: List<Segment>, outputLanguage: AnalysisLanguage): Analysis
}

/** Errors the UI knows how to explain to the user. */
sealed class EngineException(message: String) : Exception(message) {
    class MissingApiKey : EngineException("Add your free Gemini API key on the Home tab.")
    class InvalidApiKey : EngineException("Gemini rejected the API key. Paste a new one on the Home tab.")
    class RateLimited : EngineException("Free-tier limit reached. Waiting a moment before retrying…")
    class Network(detail: String) : EngineException("Network error: $detail")
    class BadResponse(detail: String) : EngineException("Unexpected AI response: $detail")
}

/** A valid pair built from a language hint and the meeting languages. */
internal fun pairFor(hint: Language?, targets: Set<Language>): LanguagePair {
    val first = hint ?: targets.firstOrNull() ?: LanguagePair.DEFAULT.first
    val second = targets.firstOrNull { it != first } ?: Language.entries.first { it != first }
    return LanguagePair(first, second)
}

internal fun TranslationResult.toMulti(pair: LanguagePair): MultiTranslation {
    val translations = buildMap {
        put(pair.targetFor(language), translation)
        if (language != null) put(language, transcript)
    }
    return MultiTranslation(transcript, language, translations)
}
