package io.github.luis123ok.linguacast.session

import kotlin.random.Random

/** Short meeting codes like "K7Q-M2X", easy to read aloud (no 0/O or 1/I/L). */
object RoomCode {
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val LENGTH = 6

    fun generate(random: Random = Random): String = (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    /** "k7q-m2x", "K7Q M2X" or a full link with ?room=K7QM2X all become "K7QM2X"; anything else becomes null. */
    fun parse(input: String): String? {
        val fromLink = Regex("[?&]room=([A-Za-z0-9-]+)").find(input)?.groupValues?.get(1)
        val code = normalize(fromLink ?: input)
        return code.takeIf { it.length == LENGTH && it.all { c -> c in ALPHABET } }
    }

    fun normalize(input: String): String = input.uppercase().filter { it.isLetterOrDigit() }

    /** "K7QM2X" → "K7Q-M2X". */
    fun format(code: String): String = normalize(code).let { if (it.length == LENGTH) "${it.take(3)}-${it.drop(3)}" else it }
}
