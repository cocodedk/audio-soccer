package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow

// What a held arrow button can sound like (ArrowSound.kt). The note is the shot button's alone.
enum class ArrowTone { BREEZE, HUM, WAVES, CHIRR, NOTE }

// The buttons whose sounds the player can swap with each other (the tester, #166).
val RUNS = listOf(Arrow.UP, Arrow.DOWN, Arrow.LEFT, Arrow.RIGHT)

private val TONES = listOf(ArrowTone.BREEZE, ArrowTone.HUM, ArrowTone.WAVES, ArrowTone.CHIRR)

// Which sound each arrow button makes, in the order of RUNS.
data class ArrowSounds(private val tones: List<ArrowTone> = TONES) {
    // A copy sounds like its button.
    fun of(a: Arrow): ArrowTone = tones.getOrElse(RUNS.indexOf(a.of)) { ArrowTone.NOTE }

    // Arrow a takes the next of the sounds, and the arrow that had it takes a's.
    fun next(a: Arrow): ArrowSounds {
        val old = of(a)
        val new = TONES[(TONES.indexOf(old) + 1) % TONES.size]
        return ArrowSounds(tones.map { if (it == old) new else if (it == new) old else it })
    }

    // One line to keep on the phone.
    fun encode() = tones.joinToString(" ") { it.name }

    companion object {
        // The sounds kept by encode, or the ones the buttons start with when there are none or they cannot be read.
        fun decode(line: String?): ArrowSounds {
            val tones = line.orEmpty().split(" ").mapNotNull { name -> TONES.firstOrNull { it.name == name } }
            return if (tones.sorted() == TONES) ArrowSounds(tones) else ArrowSounds()
        }
    }
}
