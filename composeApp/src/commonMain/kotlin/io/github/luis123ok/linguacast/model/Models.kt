package io.github.luis123ok.linguacast.model

import kotlinx.serialization.Serializable

/**
 * Languages supported by LinguaCast. Add a new entry here to support another language:
 * speech recognition, translation, analysis and the UI pick it up automatically.
 */
@Serializable
enum class Language(
    val code: String,
    val displayName: String,
    val englishName: String,
    val badge: String,
    val speechLocale: String,
    /** Short UI words shown in this language in Face-to-Face mode. */
    val youLabel: String,
    val tapToSpeakLabel: String,
    val listeningLabel: String,
) {
    SPANISH("es", "Español", "Spanish", "ES", "es-ES", "Tú", "Toca para hablar", "Escuchando…"),
    ENGLISH("en", "English", "English", "EN", "en-US", "You", "Tap to speak", "Listening…"),
    RUSSIAN("ru", "Русский", "Russian", "RU", "ru-RU", "Вы", "Нажмите, чтобы говорить", "Слушаю…"),
    CHINESE("zh", "中文", "Mandarin Chinese (Simplified)", "ZH", "zh-CN", "你", "点击说话", "正在听…"),
    HINDI("hi", "हिन्दी", "Hindi", "HI", "hi-IN", "आप", "बोलने के लिए टैप करें", "सुन रहा है…"),
    ARABIC("ar", "العربية", "Arabic", "AR", "ar-SA", "أنت", "اضغط للتحدث", "جارٍ الاستماع…"),
    FRENCH("fr", "Français", "French", "FR", "fr-FR", "Vous", "Touchez pour parler", "J'écoute…"),
    PORTUGUESE("pt", "Português", "Portuguese (Brazil)", "PT", "pt-BR", "Você", "Toque para falar", "Ouvindo…"),
    GERMAN("de", "Deutsch", "German", "DE", "de-DE", "Sie", "Tippen zum Sprechen", "Ich höre zu…"),
    JAPANESE("ja", "日本語", "Japanese", "JA", "ja-JP", "あなた", "タップして話す", "聞いています…"),
    ;

    companion object {
        /** Accepts "es", "es-PE", "Spanish" or "Español": AI replies are not always strict about the format. */
        fun fromCode(code: String?): Language? {
            val value = code?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            val base = value.substringBefore('-').substringBefore('_')
            return entries.firstOrNull { it.code == base }
                ?: entries.firstOrNull { it.englishName.lowercase() == value || it.displayName.lowercase() == value }
        }
    }
}

/** The two languages being interpreted: speech in one is translated into the other. */
@Serializable
data class LanguagePair(val first: Language, val second: Language) {
    val label: String get() = "${first.badge} – ${second.badge}"

    fun contains(language: Language?): Boolean = language == first || language == second

    /** Language a sentence spoken in [source] is translated into. Unknown or other languages go to [second]. */
    fun targetFor(source: Language?): Language = if (source == second) first else second

    fun encode(): String = "${first.code}-${second.code}"

    companion object {
        val DEFAULT = LanguagePair(Language.SPANISH, Language.ENGLISH)

        /** Every combination of two different languages (45 pairs for 10 languages). */
        val ALL: List<LanguagePair> = Language.entries.flatMapIndexed { i, a ->
            Language.entries.drop(i + 1).map { b -> LanguagePair(a, b) }
        }

        fun decode(value: String?): LanguagePair? {
            val parts = value?.split("-") ?: return null
            val first = Language.fromCode(parts.getOrNull(0)) ?: return null
            val second = Language.fromCode(parts.getOrNull(1)) ?: return null
            return if (first != second) LanguagePair(first, second) else null
        }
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
    /** Language the translation is written in. */
    val target: Language? = null,
    /** Meetings: the same sentence in every participant's language. */
    val translations: Map<Language, String> = emptyMap(),
    /** True for a typed chat message, false for speech. */
    val isChat: Boolean = false,
) {
    val isPending: Boolean get() = translation == null && translations.isEmpty() && !failed

    /** What a reader of [language] should see: their own translation, the original if it is theirs, or the main translation. */
    fun textFor(language: Language?): String? = when {
        language != null && language == this.language -> original
        language != null && language in translations -> translations[language]
        else -> translation
    }
}

/** Someone in an online meeting. */
@Serializable
data class Participant(
    val name: String,
    /** Language this person reads and speaks in; captions are translated into it. */
    val language: Language? = null,
    val isHost: Boolean = false,
)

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
