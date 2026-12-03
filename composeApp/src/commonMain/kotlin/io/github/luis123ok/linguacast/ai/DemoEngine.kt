package io.github.luis123ok.linguacast.ai

import io.github.luis123ok.linguacast.model.Analysis
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.model.Sentiment
import kotlinx.coroutines.delay

/** One scripted line of the offline demo conversation. */
data class DemoLine(val speaker: String, val language: Language, val text: String, val translation: String)

/** A short scripted conversation between a tourist and a guide in Cañete, Peru. */
val DemoScript: List<DemoLine> = listOf(
    DemoLine(
        "Guide",
        Language.SPANISH,
        "¡Bienvenidos a Cañete! Hoy vamos a visitar la playa Cerro Azul.",
        "Welcome to Cañete! Today we are going to visit Cerro Azul beach.",
    ),
    DemoLine(
        "Tourist",
        Language.ENGLISH,
        "That sounds amazing. How long does it take to get there?",
        "Suena increíble. ¿Cuánto tiempo se tarda en llegar?",
    ),
    DemoLine(
        "Guide",
        Language.SPANISH,
        "Unos veinte minutos en auto. Luego almorzaremos ceviche fresco.",
        "About twenty minutes by car. Then we will have fresh ceviche for lunch.",
    ),
    DemoLine(
        "Tourist",
        Language.ENGLISH,
        "Perfect, I love seafood. Is it safe to swim at this time of year?",
        "Perfecto, me encantan los mariscos. ¿Es seguro nadar en esta época del año?",
    ),
    DemoLine(
        "Guide",
        Language.SPANISH,
        "Sí, en verano el mar está tranquilo, pero siempre hay salvavidas.",
        "Yes, in summer the sea is calm, but there are always lifeguards.",
    ),
)

/**
 * Offline engine used by Demo mode, so anyone (for example a contest judge) can try every
 * feature without an API key or a microphone.
 */
class DemoEngine : TranslationEngine {

    override suspend fun translate(text: String, hint: Language?, pair: LanguagePair, context: List<Segment>): TranslationResult {
        delay(700) // feels like a real network round-trip
        val line = DemoScript.firstOrNull { it.text == text }
        return TranslationResult(
            transcript = text,
            language = line?.language ?: hint,
            translation = line?.translation ?: "[demo] $text",
        )
    }

    override suspend fun transcribeAndTranslate(wav: ByteArray, pair: LanguagePair, context: List<Segment>): TranslationResult {
        delay(700)
        return TranslationResult("(audio clip)", null, "[demo mode does not transcribe audio]")
    }

    override suspend fun analyze(segments: List<Segment>, outputLanguage: AnalysisLanguage): Analysis {
        delay(900)
        val spanish = outputLanguage == AnalysisLanguage.SPANISH
        val count = segments.size
        return when {
            count <= 2 -> Analysis(
                summary = if (spanish) {
                    "Un guía da la bienvenida a un turista y planean visitar Cerro Azul."
                } else {
                    "A guide welcomes a tourist and they plan a visit to Cerro Azul beach."
                },
                keyPoints = if (spanish) {
                    listOf("Bienvenida a Cañete", "Playa Cerro Azul", "Tiempo de viaje")
                } else {
                    listOf("Welcome to Cañete", "Cerro Azul beach", "Travel time")
                },
                sentiment = Sentiment.POSITIVE,
                formal = false,
            )
            else -> Analysis(
                summary = if (spanish) {
                    "Organizan el viaje a la playa, un almuerzo de ceviche y hablan de la seguridad al nadar."
                } else {
                    "They organize the beach trip and a ceviche lunch, and discuss swimming safety."
                },
                keyPoints = if (spanish) {
                    listOf("20 minutos en auto", "Almuerzo de ceviche", "Mar tranquilo en verano", "Salvavidas")
                } else {
                    listOf("20-minute drive", "Ceviche lunch", "Calm summer sea", "Lifeguards on duty")
                },
                sentiment = Sentiment.POSITIVE,
                formal = false,
            )
        }
    }
}
