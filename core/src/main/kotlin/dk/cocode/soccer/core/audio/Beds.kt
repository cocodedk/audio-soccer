package dk.cocode.soccer.core.audio

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// How long the crowd bed takes to reach a new level: the trial's ordinary swells run 1.2 to 2 s (its goal swell 0.3 s,
// but SoundSink has one ramp).
private const val CROWD_RAMP_SECONDS = 1.2

// A sound that goes on until it is ramped down to 0.0, which ends it: the crowd, a held arrow button, a rolling ball.
internal abstract class Bed(protected val rng: Random, private val rampSeconds: Double, pan: Double) : Voice(0, 1.0, false, pan) {
    private var level = 0.0
    private var target = 0.0
    private var step = 0.0
    private var left = 0
    private var n = 0 // the sample it is at

    fun ramp(to: Double) {
        target = to
        left = frames(rampSeconds)
        step = (to - level) / left
    }

    protected abstract fun sample(): Double

    protected fun wave(hz: Double) = sin(2 * PI * hz * n / SAMPLE_RATE)

    // Swells between 1 - 2 * depth and 1, so many times a second.
    protected fun swell(hz: Double, depth: Double) = 1 - depth + depth * wave(hz)

    override fun next(): Double {
        if (left > 0) {
            level += step
            if (--left == 0) {
                level = target
                if (target == 0.0) end()
            }
        }
        n++
        return sample() * level
    }
}

// Starts or ends one of the steady voices kept in slots: its voice while it is on, null when it is not (it ramps down and ends itself).
internal fun <B : Bed> MutableList<Voice>.keep(slots: Array<B?>, i: Int, on: Boolean, new: () -> B): B? {
    if (on) return slots[i] ?: new().also {
        slots[i] = it
        add(it)
    }
    slots[i]?.ramp(0.0)
    slots[i] = null
    return null
}

// The crowd: noise through the trial's band and low filters.
internal class Crowd(rng: Random) : Bed(rng, CROWD_RAMP_SECONDS, 0.0) {
    private val band = Biquad(FilterType.BANDPASS, 650.0, 0.5)
    private val low = Biquad(FilterType.LOWPASS, 550.0, 1.0)

    override fun sample() = low.process(band.process(rng.noise()))
}
