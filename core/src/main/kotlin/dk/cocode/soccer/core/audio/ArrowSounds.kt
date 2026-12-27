package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow

// What a held arrow button can sound like (ArrowSound.kt). The note is the shot button's alone, and the pulse the defend
// button's (#201).
enum class ArrowTone { BREEZE, HUM, WAVES, CHIRR, NOTE, PULSE }

// The buttons whose sounds the player can swap with each other (the tester, #166).
val RUNS = listOf(Arrow.UP, Arrow.DOWN, Arrow.LEFT, Arrow.RIGHT)

private val TONES = listOf(ArrowTone.BREEZE, ArrowTone.HUM, ArrowTone.WAVES, ArrowTone.CHIRR)

// The buttons that are only tapped have a sound of their own, the same always.
internal val TAPPED = mapOf(Arrow.SHOT to ArrowTone.NOTE, Arrow.DEFEND to ArrowTone.PULSE)

// Which sound each arrow button makes, in the order of RUNS.
data class ArrowSounds(private val tones: List<ArrowTone> = TONES) {
    // A copy sounds like its button.
    fun of(a: Arrow): ArrowTone = tones.getOrElse(RUNS.indexOf(a.of)) { TAPPED.getValue(a.of) }

    // Two buttons swap their sounds; the others keep theirs (#177).
    fun swapped(a: Arrow, b: Arrow) = ArrowSounds(tones.map { if (it == of(a)) of(b) else if (it == of(b)) of(a) else it })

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
