package io.github.luis123ok.linguacast.session

import io.github.luis123ok.linguacast.ai.AnalysisLanguage
import io.github.luis123ok.linguacast.ai.EngineException
import io.github.luis123ok.linguacast.ai.TranslationEngine
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.model.TranscriptState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Runs the AI pipeline on this device:
 * utterance → (queue) → translate → update transcript → every few lines, refresh the analysis.
 *
 * A single worker processes the queue, and pending utterances from the same speaker are merged,
 * so the app never sends more requests than the free tier allows, even when people talk fast.
 */
class ProcessingBackend(
    parentScope: CoroutineScope,
    private val engine: TranslationEngine,
    private val languagePair: () -> LanguagePair = { LanguagePair.DEFAULT },
    private val analysisLanguage: () -> AnalysisLanguage,
) : TranscriptBackend {

    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext[Job]))

    /**
     * Set by meetings: every sentence is then translated into all of these languages at once,
     * so each participant reads the conversation in their own language.
     */
    var meetingLanguages: (() -> Set<Language>)? = null

    private val _state = MutableStateFlow(TranscriptState())
    override val state: StateFlow<TranscriptState> = _state.asStateFlow()
    override val connectionInfo: StateFlow<ConnectionInfo?> = MutableStateFlow(null)

    private sealed interface Work {
        val segmentId: String
        val speaker: String
        val pair: LanguagePair

        /** Meeting languages to translate into, or null for a simple two-language pair. */
        val targets: Set<Language>?

        data class Text(
            override val segmentId: String,
            override val speaker: String,
            override val pair: LanguagePair,
            override val targets: Set<Language>?,
            val text: String,
            val hint: Language?,
            val chat: Boolean = false,
        ) : Work

        class Audio(
            override val segmentId: String,
            override val speaker: String,
            override val pair: LanguagePair,
            override val targets: Set<Language>?,
            val wav: ByteArray,
        ) : Work
    }

    private val queue = Channel<Work>(Channel.UNLIMITED)
    private var carryOver: Work? = null
    private var linesSinceAnalysis = 0
    private var lastAnalysis = TimeSource.Monotonic.markNow()
    private var analysisJob: Job? = null

    init {
        scope.launch { processQueue() }
    }

    override fun onPartial(speaker: String, text: String) {
        _state.update { state ->
            val partials = if (text.isBlank()) state.partials - speaker else state.partials + (speaker to text)
            state.copy(partials = partials)
        }
    }

    override fun onUtterance(speaker: String, text: String, languageHint: Language?) {
        if (text.isBlank()) return
        val id = newId()
        addPendingSegment(Segment(id = id, speaker = speaker, original = text.trim(), language = languageHint), speaker)
        queue.trySend(Work.Text(id, speaker, languagePair(), currentTargets(), text.trim(), languageHint))
    }

    override fun onChat(sender: String, text: String) {
        if (text.isBlank()) return
        val id = newId()
        _state.update { it.copy(segments = it.segments + Segment(id = id, speaker = sender, original = text.trim(), isChat = true)) }
        queue.trySend(Work.Text(id, sender, languagePair(), currentTargets(), text.trim(), hint = null, chat = true))
    }

    override fun onAudio(speaker: String, wav: ByteArray) {
        val id = newId()
        addPendingSegment(Segment(id = id, speaker = speaker, original = "(transcribing audio…)"), speaker)
        queue.trySend(Work.Audio(id, speaker, languagePair(), currentTargets(), wav))
    }

    override fun clear() {
        analysisJob?.cancel()
        while (queue.tryReceive().isSuccess) Unit
        carryOver = null
        linesSinceAnalysis = 0
        _state.value = TranscriptState()
    }

    override fun close() {
        queue.close()
        scope.cancel()
    }

    private fun addPendingSegment(segment: Segment, speaker: String) {
        _state.update { it.copy(segments = it.segments + segment, partials = it.partials - speaker, error = null) }
    }

    private suspend fun processQueue() {
        while (true) {
            val first = carryOver?.also { carryOver = null } ?: queue.receiveCatching().getOrNull() ?: break
            val work = mergeWithBacklog(first)
            try {
                val context = _state.value.segments.filter { !it.isPending && !it.failed }
                val targets = work.targets
                val translated = if (targets != null) translateForMeeting(work, targets, context) else translatePair(work, context)
                if (translated) {
                    linesSinceAnalysis++
                    maybeAnalyze()
                } else {
                    removeSegment(work.segmentId) // silence or noise
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateSegment(work.segmentId) { it.copy(failed = true) }
                _state.update { it.copy(error = e.userMessage()) }
            }
        }
    }

    /** Two-language mode. Returns false when there was nothing to translate. */
    private suspend fun translatePair(work: Work, context: List<Segment>): Boolean {
        val result = when (work) {
            is Work.Text -> engine.translate(work.text, work.hint, work.pair, context)
            is Work.Audio -> engine.transcribeAndTranslate(work.wav, work.pair, context)
        }
        if (result.transcript.isBlank() && result.translation.isBlank()) return false
        updateSegment(work.segmentId) {
            it.copy(
                original = result.transcript.ifBlank { it.original },
                language = result.language,
                translation = result.translation,
                target = work.pair.targetFor(result.language),
            )
        }
        return true
    }

    /** Meeting mode: one request translates the sentence into every participant's language. */
    private suspend fun translateForMeeting(work: Work, targets: Set<Language>, context: List<Segment>): Boolean {
        val result = when (work) {
            is Work.Text -> engine.translateForAll(work.text, work.hint, targets, context)
            is Work.Audio -> engine.transcribeForAll(work.wav, targets, context)
        }
        if (result.transcript.isBlank() && result.translations.isEmpty()) return false
        // The "main" translation is the first language that differs from the spoken one.
        val main = result.translations.entries.firstOrNull { it.key != result.language }
        updateSegment(work.segmentId) {
            it.copy(
                original = result.transcript.ifBlank { it.original },
                language = result.language,
                translation = main?.value ?: result.transcript,
                target = main?.key ?: result.language,
                translations = result.translations,
            )
        }
        return true
    }

    private fun currentTargets(): Set<Language>? = meetingLanguages?.invoke()?.takeIf { it.isNotEmpty() }

    /** If the same speaker queued more text while we were busy, translate it all in one request. */
    private fun mergeWithBacklog(first: Work): Work {
        if (first !is Work.Text) return first
        var merged: Work.Text = first
        while (true) {
            val next = queue.tryReceive().getOrNull() ?: break
            if (next is Work.Text && next.speaker == merged.speaker && next.pair == merged.pair && !next.chat && !merged.chat) {
                removeSegment(next.segmentId)
                merged = merged.copy(text = merged.text + " " + next.text)
                updateSegment(merged.segmentId) { it.copy(original = merged.text) }
            } else {
                // Different speaker or audio: process the merged text now, the other one next.
                carryOver = next
                break
            }
        }
        return merged
    }

    private fun maybeAnalyze() {
        val due = linesSinceAnalysis >= LINES_PER_ANALYSIS ||
            (linesSinceAnalysis > 0 && lastAnalysis.elapsedNow() > ANALYSIS_INTERVAL) ||
            _state.value.analysis == null
        // Translations come first: refresh the analysis only when no sentence is waiting to be translated.
        val translationsWaiting = _state.value.segments.any { it.isPending }
        if (!due || translationsWaiting || analysisJob?.isActive == true) return

        linesSinceAnalysis = 0
        lastAnalysis = TimeSource.Monotonic.markNow()
        analysisJob = scope.launch {
            _state.update { it.copy(isAnalyzing = true) }
            try {
                val segments = _state.value.segments.filter { it.translation != null }
                val analysis = engine.analyze(segments, analysisLanguage())
                _state.update { it.copy(analysis = analysis) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.userMessage()) }
            } finally {
                _state.update { it.copy(isAnalyzing = false) }
            }
        }
    }

    private fun updateSegment(id: String, transform: (Segment) -> Segment) {
        _state.update { state -> state.copy(segments = state.segments.map { if (it.id == id) transform(it) else it }) }
    }

    private fun removeSegment(id: String) {
        _state.update { state -> state.copy(segments = state.segments.filterNot { it.id == id }) }
    }

    private fun newId(): String = Random.nextLong().toULong().toString(16)

    private companion object {
        const val LINES_PER_ANALYSIS = 4
        val ANALYSIS_INTERVAL = 40.seconds
    }
}

internal fun Throwable.userMessage(): String = when (this) {
    is EngineException -> message.orEmpty()
    else -> message ?: "Something went wrong"
}
