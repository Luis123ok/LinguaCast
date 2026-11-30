package io.github.luis123ok.linguacast.model

import kotlinx.serialization.Serializable

/** Languages supported by LinguaCast. Translation always goes to the [opposite] language. */
@Serializable
enum class Language(val code: String, val displayName: String, val badge: String, val speechLocale: String) {
    SPANISH("es", "Español", "ES", "es-ES"),
    ENGLISH("en", "English", "EN", "en-US");

    val opposite: Language
        get() = if (this == SPANISH) ENGLISH else SPANISH

    companion object {
        fun fromCode(code: String?): Language? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}

@Serializable
enum class Sentiment(val label: String) {
    POSITIVE("Positive"),
    NEUTRAL("Neutral"),
    NEGATIVE("Negative"),
}

/** One finished utterance: what was said, in which language, and its translation. */
@Serializable
data class Segment(
    val id: String,
    val speaker: String,
    val original: String,
    val language: Language? = null,
    /** `null` while the translation is still being computed. */
    val translation: String? = null,
    val failed: Boolean = false,
) {
    val isPending: Boolean get() = translation == null && !failed
}

/** Live analysis of the whole conversation so far. */
@Serializable
data class Analysis(
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
    val sentiment: Sentiment = Sentiment.NEUTRAL,
    val formal: Boolean = false,
)

/** Everything a screen needs to render a conversation. Shared by every device in a live session. */
@Serializable
data class TranscriptState(
    val segments: List<Segment> = emptyList(),
    /** Text that is still being spoken, keyed by speaker name. */
    val partials: Map<String, String> = emptyMap(),
    val analysis: Analysis? = null,
    val isAnalyzing: Boolean = false,
    val error: String? = null,
)
