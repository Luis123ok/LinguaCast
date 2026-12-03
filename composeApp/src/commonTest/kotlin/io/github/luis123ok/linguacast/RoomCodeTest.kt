package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.session.RelayConfig
import io.github.luis123ok.linguacast.session.RoomCode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RoomCodeTest {

    @Test
    fun generatedCodesAreValid() {
        val random = Random(42)
        repeat(100) {
            val code = RoomCode.generate(random)
            assertEquals(code, RoomCode.parse(code))
        }
    }

    @Test
    fun codesAreParsedFromWhatPeopleType() {
        assertEquals("K7QM2X", RoomCode.parse("k7q-m2x"))
        assertEquals("K7QM2X", RoomCode.parse(" K7Q M2X "))
        assertEquals("K7QM2X", RoomCode.parse(RelayConfig.shareLink("K7QM2X")))
        assertEquals("K7QM2X", RoomCode.parse("?room=K7QM2X"))
    }

    @Test
    fun invalidCodesAreRejected() {
        assertNull(RoomCode.parse(""))
        assertNull(RoomCode.parse("ABC"))
        assertNull(RoomCode.parse("K0QM1X")) // 0 and 1 are never used, to avoid confusion with O and I
    }

    @Test
    fun codesAreFormattedForReading() {
        assertEquals("K7Q-M2X", RoomCode.format("k7qm2x"))
        assertNotNull(RelayConfig.shareLink("K7QM2X").substringAfter("room=").takeIf { it == "K7QM2X" })
    }
}
