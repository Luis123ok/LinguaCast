package io.github.luis123ok.linguacast

import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LanguagePairTest {

    @Test
    fun everyPairOfDifferentLanguagesIsOffered() {
        val n = Language.entries.size
        assertEquals(n * (n - 1) / 2, LanguagePair.ALL.size)
        assertEquals(LanguagePair.ALL.size, LanguagePair.ALL.toSet().size)
        LanguagePair.ALL.forEach { assertTrue(it.first != it.second) }
    }

    @Test
    fun translationGoesToTheOtherLanguage() {
        val pair = LanguagePair(Language.SPANISH, Language.RUSSIAN)
        assertEquals(Language.RUSSIAN, pair.targetFor(Language.SPANISH))
        assertEquals(Language.SPANISH, pair.targetFor(Language.RUSSIAN))
        assertEquals(Language.RUSSIAN, pair.targetFor(Language.ENGLISH))
        assertEquals(Language.RUSSIAN, pair.targetFor(null))
    }

    @Test
    fun pairsAreStoredAndRestored() {
        LanguagePair.ALL.forEach { assertEquals(it, LanguagePair.decode(it.encode())) }
        assertNull(LanguagePair.decode("es-es"))
        assertNull(LanguagePair.decode("xx-en"))
        assertNull(LanguagePair.decode(null))
    }
}
