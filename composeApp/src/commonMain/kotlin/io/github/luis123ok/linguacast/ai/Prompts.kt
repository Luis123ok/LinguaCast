package io.github.luis123ok.linguacast.ai

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Segment

/** All prompts live in one place so they are easy to tune. */
internal object Prompts {

    val translatorSystem = """
        You are a real-time interpreter between Spanish and English.
        For every input:
        1. Detect whether it is Spanish ("es") or English ("en").
        2. Fix obvious speech-recognition mistakes and punctuation (do not change the meaning).
        3. Translate it into the OTHER language naturally, as a human interpreter would say it.
        Reply ONLY with JSON: {"transcript": string, "language": "es" | "en", "translation": string}
    """.trimIndent()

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
        You analyze a live, possibly bilingual (Spanish/English) conversation transcript.
        Write the summary and key points in ${output.label}.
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
