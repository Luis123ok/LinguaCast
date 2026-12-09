package io.github.luis123ok.linguacast.ai

import io.github.luis123ok.linguacast.model.Analysis
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.model.Sentiment
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Duration.Companion.seconds

/**
 * [TranslationEngine] backed by the Gemini REST API.
 * Written once in `commonMain` with Ktor, so Android, Desktop and Web share 100% of it.
 */
class GeminiEngine(
    private val httpClient: HttpClient,
    private val apiKey: () -> String,
    private val model: () -> String,
    private val rateLimiter: RateLimiter = RateLimiter(DEFAULT_MIN_INTERVAL),
) : TranslationEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        isLenient = true
    }

    override suspend fun translate(text: String, hint: Language?, pair: LanguagePair, context: List<Segment>): TranslationResult {
        val prompt = Prompts.translateText(text, hint, context.takeLast(CONTEXT_SIZE))
        val raw = generate(Prompts.translatorSystem(pair), listOf(Part(text = prompt)))
        return parseTranslation(raw, fallbackTranscript = text)
    }

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun transcribeAndTranslate(wav: ByteArray, pair: LanguagePair, context: List<Segment>): TranslationResult {
        val parts = listOf(
            Part(text = Prompts.transcribeAudio(context.takeLast(CONTEXT_SIZE))),
            Part(inlineData = InlineData(mimeType = "audio/wav", data = Base64.encode(wav))),
        )
        val raw = generate(Prompts.translatorSystem(pair), parts)
        return parseTranslation(raw, fallbackTranscript = "")
    }

    override suspend fun translateForAll(text: String, hint: Language?, targets: Set<Language>, context: List<Segment>): MultiTranslation {
        val prompt = Prompts.translateText(text, hint, context.takeLast(CONTEXT_SIZE))
        val raw = generate(Prompts.meetingTranslatorSystem(targets), listOf(Part(text = prompt)))
        return parseMulti(raw, fallbackTranscript = text, targets)
    }

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun transcribeForAll(wav: ByteArray, targets: Set<Language>, context: List<Segment>): MultiTranslation {
        val parts = listOf(
            Part(text = Prompts.transcribeAudio(context.takeLast(CONTEXT_SIZE))),
            Part(inlineData = InlineData(mimeType = "audio/wav", data = Base64.encode(wav))),
        )
        val raw = generate(Prompts.meetingTranslatorSystem(targets), parts)
        return parseMulti(raw, fallbackTranscript = "", targets)
    }

    override suspend fun analyze(segments: List<Segment>, outputLanguage: AnalysisLanguage): Analysis {
        val raw = generate(
            system = Prompts.analysisSystem(outputLanguage),
            parts = listOf(Part(text = Prompts.analysisInput(segments.takeLast(ANALYSIS_WINDOW)))),
        )
        val parsed = decode<AnalysisJson>(raw)
        return Analysis(
            summary = parsed.summary.trim(),
            keyPoints = parsed.keyPoints.map { it.trim() }.filter { it.isNotEmpty() }.take(5),
            sentiment = when (parsed.sentiment.lowercase()) {
                "positive" -> Sentiment.POSITIVE
                "negative" -> Sentiment.NEGATIVE
                else -> Sentiment.NEUTRAL
            },
            formal = parsed.formality.equals("formal", ignoreCase = true),
        )
    }

    private fun parseTranslation(raw: String, fallbackTranscript: String): TranslationResult {
        val parsed = decode<TranslationJson>(raw)
        return TranslationResult(
            transcript = parsed.transcript.ifBlank { fallbackTranscript }.trim(),
            language = Language.fromCode(parsed.language),
            translation = parsed.translation.trim(),
        )
    }

    private fun parseMulti(raw: String, fallbackTranscript: String, targets: Set<Language>): MultiTranslation {
        val parsed = decode<MultiTranslationJson>(raw)
        val transcript = parsed.transcript.ifBlank { fallbackTranscript }.trim()
        val language = Language.fromCode(parsed.language)
        val translations = parsed.translations
            .mapNotNull { (code, text) -> Language.fromCode(code)?.let { it to text.trim() } }
            .filter { (lang, text) -> lang in targets && text.isNotEmpty() }
            .toMap()
            .let { if (language != null && transcript.isNotEmpty()) it + (language to transcript) else it }
        return MultiTranslation(transcript, language, translations)
    }

    private inline fun <reified T> decode(raw: String): T = try {
        json.decodeFromString<T>(raw.stripCodeFences())
    } catch (e: Exception) {
        throw EngineException.BadResponse(raw.take(120))
    }

    /** Sends one generateContent request, retrying once after a short pause when rate limited. */
    private suspend fun generate(system: String, parts: List<Part>): String {
        val key = apiKey().trim()
        if (key.isEmpty()) throw EngineException.MissingApiKey()

        val body = GenerateContentRequest(
            contents = listOf(Content(parts = parts, role = "user")),
            systemInstruction = Content(parts = listOf(Part(text = system))),
            generationConfig = GenerationConfig(responseMimeType = "application/json"),
        )
        val payload = json.encodeToString(GenerateContentRequest.serializer(), body)

        repeat(MAX_ATTEMPTS) { attempt ->
            val (status, text) = rateLimiter.run { post(key, payload) }
            when {
                status == HttpStatusCode.OK -> return extractText(text)
                status == HttpStatusCode.TooManyRequests && attempt < MAX_ATTEMPTS - 1 -> delay(RETRY_DELAY)
                status == HttpStatusCode.TooManyRequests -> throw EngineException.RateLimited()
                status == HttpStatusCode.Unauthorized ||
                    status == HttpStatusCode.Forbidden ||
                    (status == HttpStatusCode.BadRequest && "API_KEY" in text) -> throw EngineException.InvalidApiKey()
                else -> throw EngineException.Network("HTTP ${status.value}: ${text.take(160)}")
            }
        }
        throw EngineException.RateLimited()
    }

    private suspend fun post(key: String, payload: String): Pair<HttpStatusCode, String> = try {
        val response = httpClient.post("$BASE_URL/models/${model().trim()}:generateContent") {
            header("x-goog-api-key", key)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        response.status to response.bodyAsText()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw EngineException.Network(e.message ?: e::class.simpleName.orEmpty())
    }

    private fun extractText(responseBody: String): String {
        val response = json.decodeFromString(GenerateContentResponse.serializer(), responseBody)
        return response.candidates.firstOrNull()?.content?.parts
            ?.mapNotNull { it.text }
            ?.joinToString("")
            ?.takeIf { it.isNotBlank() }
            ?: throw EngineException.BadResponse("empty candidate")
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-flash-lite-latest"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val CONTEXT_SIZE = 3
        private const val ANALYSIS_WINDOW = 40
        private const val MAX_ATTEMPTS = 2
        private val RETRY_DELAY = 8.seconds

        /** ~15 requests per minute: inside the free tier of Flash-Lite models. */
        val DEFAULT_MIN_INTERVAL = 4.seconds
    }
}

internal fun String.stripCodeFences(): String = trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
