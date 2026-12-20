package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow
import kotlin.random.Random

// How long the crowd bed takes to reach a new level: the trial's ordinary swells run 1.2 to 2 s (its goal swell 0.3 s,
// but SoundSink has one ramp).
private const val CROWD_RAMP_SECONDS = 1.2

// A held arrow button's wind comes and goes this fast: at once to the ear, with no click.
private const val WIND_RAMP_SECONDS = 0.05
internal const val WIND_LEVEL = 0.25
private const val WIND_SIDE_PAN = 0.8 // with headphones, left's wind is mostly in the left ear, right's in the right
private const val WIND_UP_HZ = 1800.0 // up is the brighter wind, down the darker, left and right between
private const val WIND_DOWN_HZ = 350.0
private const val WIND_SIDE_HZ = 800.0
private const val WIND_Q = 0.7

// Filtered noise that goes on until it is ramped down to 0.0, which ends it: the crowd, and the wind of a held button.
internal abstract class Bed(protected val rng: Random, private val rampSeconds: Double, pan: Double) : Voice(0, 1.0, false, pan) {
    private var level = 0.0
    private var target = 0.0
    private var step = 0.0
    private var left = 0

    fun ramp(to: Double) {
        target = to
        left = frames(rampSeconds)
        step = (to - level) / left
    }

    protected abstract fun sample(): Double

    override fun next(): Double {
        if (left > 0) {
            level += step
            if (--left == 0) {
                level = target
                if (target == 0.0) end()
            }
        }
        return sample() * level
    }
}

internal class Crowd(rng: Random) : Bed(rng, CROWD_RAMP_SECONDS, 0.0) {
    private val band = Biquad(FilterType.BANDPASS, 650.0, 0.5)
    private val low = Biquad(FilterType.LOWPASS, 550.0, 1.0)

    override fun sample() = low.process(band.process(rng.noise()))
}

// The wind of a held arrow button (the tester, #80): it tells the player a finger is on a button, and which one, for as
// long as it is held. pan is windPan(arrow) with headphones, 0.0 on the speaker.
internal class Wind(rng: Random, arrow: Arrow, pan: Double) : Bed(rng, WIND_RAMP_SECONDS, pan) {
    private val band = Biquad(
        FilterType.BANDPASS,
        when (arrow) {
            Arrow.UP -> WIND_UP_HZ
            Arrow.DOWN -> WIND_DOWN_HZ
            Arrow.LEFT, Arrow.RIGHT -> WIND_SIDE_HZ
        },
        WIND_Q,
    )

    override fun sample() = band.process(rng.noise())
}

internal fun windPan(a: Arrow) = when (a) {
    Arrow.LEFT -> -WIND_SIDE_PAN
    Arrow.RIGHT -> WIND_SIDE_PAN
    Arrow.UP, Arrow.DOWN -> 0.0
}
