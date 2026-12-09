package io.github.luis123ok.linguacast.ai

import kotlinx.serialization.Serializable

// Minimal DTOs for the Gemini REST API (generateContent).
// Docs: https://ai.google.dev/api/generate-content

@Serializable
internal data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null,
    val generationConfig: GenerationConfig? = null,
)

@Serializable
internal data class Content(val parts: List<Part>, val role: String? = null)

@Serializable
internal data class Part(val text: String? = null, val inlineData: InlineData? = null)

@Serializable
internal data class InlineData(val mimeType: String, val data: String)

@Serializable
internal data class GenerationConfig(val temperature: Double? = null, val responseMimeType: String? = null)

@Serializable
internal data class GenerateContentResponse(val candidates: List<Candidate> = emptyList())

@Serializable
internal data class Candidate(val content: Content? = null)

/** JSON the model is asked to return for a translation. */
@Serializable
internal data class TranslationJson(val transcript: String = "", val language: String = "", val translation: String = "")

/** JSON the model is asked to return when translating for a whole meeting. */
@Serializable
internal data class MultiTranslationJson(
    val transcript: String = "",
    val language: String = "",
    val translations: Map<String, String> = emptyMap(),
)

/** JSON the model is asked to return for the analysis panel. */
@Serializable
internal data class AnalysisJson(
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
    val sentiment: String = "neutral",
    val formality: String = "informal",
)
