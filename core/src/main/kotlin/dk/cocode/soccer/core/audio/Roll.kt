package dk.cocode.soccer.core.audio

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val ROLL_RAMP_SECONDS = 0.05 // a new distance is reached this fast, with no step to hear
private const val HISS_HZ = 9000.0
private const val HISS_Q = 0.8
private const val SMOOTH_HZ = 320.0
private const val SMOOTH_Q = 2.5
private const val ROUGH_HZ = 450.0
private const val ROUGH_Q = 0.8
private const val FLUTTER_HZ = 18.0 // the rough one shakes this often,
private const val FLUTTER_DEPTH = 0.45 // by this share of its level

// The levels that make both as loud, the low and the bright half of each about even, and at least 50% louder than the
// game's other sounds (the tester, #75).
private const val SMOOTH_LOW = 1.35
private const val ROUGH_LOW = 0.66
private const val HISS = 0.15

// A ball rolling without a gap (#75, #87), like the two ball sounds the tester suggested: a low rumble, which a ball behind
// the player keeps, and a bright hiss over it, which a small phone speaker carries and which is gone from behind.
internal class Roll(rng: Random, sound: BallSound) : Bed(rng, ROLL_RAMP_SECONDS, 0.0) {
    private val rough = sound == BallSound.ROUGH
    private val low = if (rough) Biquad(FilterType.BANDPASS, ROUGH_HZ, ROUGH_Q) else Biquad(FilterType.BANDPASS, SMOOTH_HZ, SMOOTH_Q)
    private val hiss = Biquad(FilterType.BANDPASS, HISS_HZ, HISS_Q)
    private val dull = dullFilter()
    private var behind = false
    private var dullness = 0.0 // 0 ahead, 1 behind: it glides between them, with no click
    private val glide = 1.0 / frames(ROLL_RAMP_SECONDS)
    private var n = 0

    fun follow(gain: Double, behind: Boolean, pan: Double) {
        ramp(gain)
        this.behind = behind
        place(pan)
    }

    override fun sample(): Double {
        val noise = rng.noise()
        var s = low.process(noise) * (if (rough) ROUGH_LOW else SMOOTH_LOW) + hiss.process(noise) * HISS
        if (rough) s *= 1 + FLUTTER_DEPTH * sin(2 * PI * FLUTTER_HZ * n++ / SAMPLE_RATE)
        dullness = (dullness + if (behind) glide else -glide).coerceIn(0.0, 1.0)
        return s + (dull.process(s) - s) * dullness
    }
}
