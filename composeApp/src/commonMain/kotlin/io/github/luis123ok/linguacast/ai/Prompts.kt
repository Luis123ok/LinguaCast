package io.github.luis123ok.linguacast.ai

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment

/** All prompts live in one place so they are easy to tune. */
internal object Prompts {

    fun translatorSystem(pair: LanguagePair): String {
        val a = pair.first
        val b = pair.second
        val codes = Language.entries.joinToString(" | ") { "\"${it.code}\"" }
        return """
            You are a real-time interpreter between ${a.englishName} ("${a.code}") and ${b.englishName} ("${b.code}").
            For every input:
            1. Detect its language. Use one of these codes: $codes, or "other".
            2. Fix obvious speech-recognition mistakes and punctuation (do not change the meaning).
            3. If it is ${a.englishName}, translate it into ${b.englishName}. If it is ${b.englishName}, translate it
               into ${a.englishName}. If it is any other language, translate it into ${b.englishName}.
               Translate naturally, as a human interpreter would say it.
            Reply ONLY with JSON: {"transcript": string, "language": string, "translation": string}
        """.trimIndent()
    }

    fun meetingTranslatorSystem(targets: Set<Language>): String {
        val readers = targets.joinToString(", ") { "${it.englishName} (\"${it.code}\")" }
        val codes = Language.entries.joinToString(" | ") { "\"${it.code}\"" }
        return """
            You are the live interpreter of an online meeting. Participants read: $readers.
            For every input:
            1. Detect its language. Use one of these codes: $codes, or "other".
            2. Fix obvious speech-recognition mistakes and punctuation (do not change the meaning).
            3. Translate it naturally into EVERY participant language listed above. For the language it was
               spoken in, repeat the corrected transcript.
            Reply ONLY with JSON: {"transcript": string, "language": string, "translations": {"<code>": string}}
            with exactly one key per participant language code.
        """.trimIndent()
    }

    fun translateText(text: String, hint: Language?, context: List<Segment>): String = buildString {
        appendContext(context)
        if (hint != null) appendLine("The speech recognizer believes the language is \"${hint.code}\".")
        appendLine("Utterance to translate:")
        append(text)
    }

    fun transcribeAudio(context: List<Segment>): String = buildString {
        appendContext(context)
        appendLine("Transcribe the attached audio clip exactly, then translate it.")
        append("If the clip has no intelligible speech, return empty strings.")
    }

    fun analysisSystem(output: AnalysisLanguage) = """
        You analyze a live, possibly multilingual conversation transcript.
        Write the summary and key points in ${output.englishName}.
        - summary: at most 2 short sentences about what is being discussed.
        - keyPoints: 3 to 5 short noun phrases (max 6 words each).
        - sentiment: overall tone, one of "positive", "neutral", "negative".
        - formality: "formal" or "informal".
        Reply ONLY with JSON: {"summary": string, "keyPoints": string[], "sentiment": string, "formality": string}
    """.trimIndent()

    fun analysisInput(segments: List<Segment>): String = buildString {
        appendLine("Transcript (oldest first):")
        segments.forEach { appendLine("[${it.speaker}] ${it.original}") }
    }

    private fun StringBuilder.appendContext(context: List<Segment>) {
        if (context.isEmpty()) return
        appendLine("Recent conversation, for context only (do not translate it again):")
        context.forEach { appendLine("- ${it.original}") }
        appendLine()
    }
}
