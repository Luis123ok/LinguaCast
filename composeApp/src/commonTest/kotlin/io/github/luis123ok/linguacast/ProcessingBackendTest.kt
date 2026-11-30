package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.ai.AnalysisLanguage
import io.github.luis123ok.linguacast.ai.TranslationEngine
import io.github.luis123ok.linguacast.ai.TranslationResult
import io.github.luis123ok.linguacast.ai.stripCodeFences
import io.github.luis123ok.linguacast.model.Analysis
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.session.ProcessingBackend
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProcessingBackendTest {

    /** Upper-cases the text instead of calling the network. */
    private class FakeEngine : TranslationEngine {
        val requests = mutableListOf<String>()

        override suspend fun translate(text: String, hint: Language?, context: List<Segment>): TranslationResult {
            requests += text
            return TranslationResult(text, Language.SPANISH, text.uppercase())
        }

        override suspend fun transcribeAndTranslate(wav: ByteArray, context: List<Segment>) =
            TranslationResult("", null, "")

        override suspend fun analyze(segments: List<Segment>, outputLanguage: AnalysisLanguage) =
            Analysis(summary = "${segments.size} lines")
    }

    @Test
    fun utterancesAreTranslatedAndAnalyzed() = runTest {
        val engine = FakeEngine()
        val backend = ProcessingBackend(backgroundScope, engine) { AnalysisLanguage.ENGLISH }

        backend.onUtterance("Ana", "hola", Language.SPANISH)
        advanceUntilIdle()

        val segment = backend.state.value.segments.single()
        assertEquals("HOLA", segment.translation)
        assertEquals(Language.SPANISH, segment.language)
        assertNotNull(backend.state.value.analysis)
    }

    @Test
    fun queuedUtterancesFromTheSameSpeakerAreMergedIntoOneRequest() = runTest {
        val engine = FakeEngine()
        val backend = ProcessingBackend(backgroundScope, engine) { AnalysisLanguage.ENGLISH }

        backend.onUtterance("Ana", "uno", null)
        backend.onUtterance("Ana", "dos", null)
        backend.onUtterance("Ana", "tres", null)
        advanceUntilIdle()

        assertEquals(listOf("uno dos tres"), engine.requests)
        assertEquals("UNO DOS TRES", backend.state.value.segments.single().translation)
    }

    @Test
    fun emptyAudioClipsAreDropped() = runTest {
        val backend = ProcessingBackend(backgroundScope, FakeEngine()) { AnalysisLanguage.ENGLISH }

        backend.onAudio("Desk", ByteArray(10))
        advanceUntilIdle()

        assertTrue(backend.state.value.segments.isEmpty())
    }

    @Test
    fun codeFencesAreRemovedFromModelOutput() {
        assertEquals("{\"a\":1}", "```json\n{\"a\":1}\n```".stripCodeFences())
    }
}
