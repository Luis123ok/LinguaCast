package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.model.TranscriptState
import io.github.luis123ok.linguacast.session.SessionCodec
import io.github.luis123ok.linguacast.session.SessionMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionCodecTest {

    @Test
    fun messagesSurviveARoundTrip() {
        val messages = listOf(
            SessionMessage.Hello("Pixel"),
            SessionMessage.Partial("Pixel", "hola qué"),
            SessionMessage.Utterance("Pixel", "Hola, ¿qué tal?", Language.SPANISH),
            SessionMessage.Clear,
            SessionMessage.StateSync(
                hostName = "Laptop",
                connectedDevices = 2,
                state = TranscriptState(segments = listOf(Segment("1", "Pixel", "Hola", Language.SPANISH, "Hello"))),
            ),
        )
        messages.forEach { assertEquals(it, SessionCodec.decode(SessionCodec.encode(it))) }
    }

    @Test
    fun invalidJsonIsIgnored() {
        assertNull(SessionCodec.decode("not json"))
    }
}
