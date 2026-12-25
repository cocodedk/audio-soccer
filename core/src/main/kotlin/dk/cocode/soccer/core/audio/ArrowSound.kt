package dk.cocode.soccer.core.audio

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val RAMP_SECONDS = 0.05 // at once to the ear, with no click
private const val SHOT_RAMP_SECONDS = 0.005 // the shot button is only tapped, so its note is there from the start
internal const val ARROW_SIDE_PAN = 0.8 // with headphones, left's sound is mostly in the left ear, right's in the right

// The level of each that makes them as loud to the ear as each other, and all quieter than the ball, a far one too.
private const val BREEZE = 0.052
private const val HUM = 0.022
private const val WAVES = 0.175
private const val CHIRR = 0.0195
private const val NOTE = 0.055 // but this one is louder than the others (the tester, #148)

// The sound of a held arrow button (the tester, #80, #90): it tells the player a finger is on a button, and which one, for as long
// as it is held. Each is a sound of its own kind, so they are told apart on the phone's speaker: a light breeze that comes and goes, a
// low purring hum, soft waves, a gentle chirr. Which button makes which is the player's choice (ArrowSounds.kt); the shot button
// has a soft steady note (#135).
internal class ArrowSound(rng: Random, private val tone: ArrowTone, pan: Double) : Bed(rng, if (tone == ArrowTone.NOTE) SHOT_RAMP_SECONDS else RAMP_SECONDS, pan) {
    private val breeze = Biquad(FilterType.BANDPASS, 3300.0, 0.8)
    private val water = Biquad(FilterType.BANDPASS, 620.0, 1.2)
    private var n = 0

    private fun wave(hz: Double) = sin(2 * PI * hz * n / SAMPLE_RATE)

    // Swells between 1 - 2 * depth and 1, so many times a second.
    private fun swell(hz: Double, depth: Double) = 1 - depth + depth * wave(hz)

    override fun sample(): Double {
        n++
        return when (tone) {
            ArrowTone.BREEZE -> BREEZE * breeze.process(rng.noise()) * swell(1.3, 0.25)
            ArrowTone.HUM -> HUM * (wave(294.0) + 0.9 * wave(588.0) + 0.6 * wave(882.0)) * swell(9.0, 0.3)
            ArrowTone.WAVES -> WAVES * water.process(rng.noise()) * swell(3.5, 0.4)
            ArrowTone.CHIRR -> CHIRR * (wave(1960.0) + 0.5 * wave(2450.0)) * swell(16.0, 0.45)
            ArrowTone.NOTE -> NOTE * wave(1175.0) * swell(2.0, 0.1)
        }
    }
}
