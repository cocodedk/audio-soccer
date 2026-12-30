package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val SAMPLE_RATE = 48000 // what phones play at themselves: Android's quick way out takes no other (#148)
const val CHANNELS = 2 // render() gives left and right samples in turn

// Frames mixed at a time, so a render of any length needs no more than this one scratch buffer.
private const val CHUNK = 1024

private sealed interface Command {
    class Play(val sound: Sound, val gain: Double, val behind: Boolean, val stretch: Double, val pan: Double, val deep: Boolean) : Command
    class SetCrowd(val level: Double) : Command
    data object Silence : Command
    class Headphones(val on: Boolean) : Command
    class SetHeld(val held: Set<Arrow>) : Command
    class SetArrowSounds(val sounds: ArrowSounds) : Command
    data object EndRoll : Command
    class SetPressing(val level: Double, val behind: Boolean) : Command
    class SetRoll(val floor: Floor, val gain: Double, val behind: Boolean, val pan: Double, val deep: Boolean) : Command
}

// Mixes every sound into stereo 16-bit samples, left and right interleaved: voices, then the limiter. play(), crowd() and silence() may come from any
// thread: each only pushes an immutable command onto a pending list with compare-and-set, and render() takes the list at
// its start. Voices, filters, the limiter and the random generator are touched by render() alone, so a render needs no
// lock and allocates only for the commands it takes. All randomness comes from Random(seed): each noise voice gets its own
// generator from it, so the same calls render the same samples whatever the block sizes.
@OptIn(ExperimentalAtomicApi::class)
class Mixer(seed: Long) : SoundSink {
    private val rng = Random(seed)
    private val pending = AtomicReference<List<Command>>(emptyList())
    private val voices = ArrayList<Voice>()
    private val sfx = Sfx(rng, voices)
    private val limiter = Limiter()
    private val left = FloatArray(CHUNK)
    private val right = FloatArray(CHUNK)
    private var crowd: Crowd? = null
    private val held = arrayOfNulls<ArrowSound>(Arrow.entries.size) // by the arrow's ordinal
    private var arrowSounds = ArrowSounds()
    private var roll: Roll? = null
    private val pressing = arrayOfNulls<PressingSound>(2) // of an opponent in front, and of one behind

    internal val voiceCount get() = voices.size

    // The trial's play() never throws, a failed sound must not break the game: a gain or stretch that is not a finite number
    // would poison the render (a NaN makes the sample conversion throw on every call), so such a sound is dropped here.
    // A pan that is not a finite number counts as the middle; one beyond an ear, as that ear.
    override fun play(sound: Sound, gain: Double, behind: Boolean, stretch: Double, pan: Double, deep: Boolean) {
        if (gain.isFinite() && stretch.isFinite()) push(Command.Play(sound, gain, behind, stretch, ear(pan), deep))
    }

    private fun ear(pan: Double) = if (pan.isFinite()) pan.coerceIn(-1.0, 1.0) else 0.0

    override fun headphones(on: Boolean) = push(Command.Headphones(on))

    // A level that is not a finite number is ignored; a negative one counts as 0.0.
    override fun crowd(level: Double) {
        if (level.isFinite()) push(Command.SetCrowd(level.coerceAtLeast(0.0)))
    }

    // Fades everything that sounds out over 60 ms; sounds played after it are not touched.
    override fun silence() = push(Command.Silence)

    override fun hold(held: Set<Arrow>) = push(Command.SetHeld(held))

    override fun arrowSounds(sounds: ArrowSounds) = push(Command.SetArrowSounds(sounds))

    override fun roll(floor: Floor, gain: Double, behind: Boolean, pan: Double, deep: Boolean) {
        if (gain.isFinite()) push(Command.SetRoll(floor, gain, behind, ear(pan), deep))
    }

    override fun endRoll() = push(Command.EndRoll)

    // A level that is not a finite number is ignored.
    override fun pressing(level: Double, behind: Boolean) {
        if (level.isFinite()) push(Command.SetPressing(level, behind))
    }

    private fun push(command: Command) {
        while (true) {
            val before = pending.load()
            if (pending.compareAndSet(before, before + command)) return
        }
    }

    // Fills out[0, CHANNELS * frames) with the next frames of the mix, left and right samples in turn.
    fun render(out: ShortArray, frames: Int) {
        drain()
        var start = 0
        while (start < frames) {
            val n = min(CHUNK, frames - start)
            left.fill(0f, 0, n)
            right.fill(0f, 0, n)
            mixVoices(n)
            for (i in 0 until n) {
                limiter.process(left[i].toDouble(), right[i].toDouble())
                val o = CHANNELS * (start + i)
                out[o] = limiter.left.toSample()
                out[o + 1] = limiter.right.toSample()
            }
            start += n
        }
    }

    private fun Double.toSample() = (this * Short.MAX_VALUE).roundToInt().toShort()

    private fun drain() {
        val commands = pending.exchange(emptyList())
        for (i in commands.indices) {
            when (val c = commands[i]) {
                is Command.Play -> sfx.play(c.sound, c.gain, if (c.behind) Dull.of(c.deep) else null, c.stretch, panned(c.pan))
                is Command.SetCrowd -> setCrowd(c.level)
                Command.Silence -> silenceAll()
                is Command.Headphones -> limiter.loudness = if (c.on) Loudness.HEADPHONES else Loudness.SPEAKERS
                is Command.SetHeld -> setHeld(c.held)
                is Command.SetArrowSounds -> arrowSounds = c.sounds
                is Command.SetRoll -> setRoll(c)
                Command.EndRoll -> stopRoll()
                is Command.SetPressing -> setPressing(c)
            }
        }
    }

    // The crowd bed fades with the rest, and a crowd() after it starts a new bed, as the trial's stopAll() does.
    private fun silenceAll() {
        crowd = null
        roll = null
        held.fill(null)
        pressing.fill(null)
        for (i in voices.indices) voices[i].fadeOut()
    }

    private fun setCrowd(level: Double) {
        var bed = crowd
        if (bed == null) {
            if (level <= 0.0) return
            bed = Crowd(Random(rng.nextLong()))
            crowd = bed
            voices += bed
        }
        bed.ramp(level)
    }

    private fun setPressing(c: Command.SetPressing) {
        val i = if (c.behind) 1 else 0
        pressing[i] = voices.keep(pressing[i], c.level > 0) { PressingSound(Random(rng.nextLong()), c.behind) }?.also { it.ramp(c.level) }
    }

    // A pan is heard only with headphones; on the speaker both ears hear the same.
    private fun panned(pan: Double) = if (limiter.loudness == Loudness.HEADPHONES) pan else 0.0

    private fun stopRoll() {
        roll?.ramp(0.0) // it ramps down and ends itself
        roll = null
    }

    // On another floor, or with another way to be dull, the ball is another voice, and the one before ramps down.
    private fun setRoll(c: Command.SetRoll) {
        if (roll?.floor != c.floor || roll?.deep != c.deep) stopRoll()
        val r = roll ?: Roll(Random(rng.nextLong()), c.floor, c.deep).also {
            roll = it
            voices += it
        }
        r.follow(c.gain, c.behind, panned(c.pan))
    }

    // The sound of a button let go ramps down and ends itself; one held anew starts its own voice; one still held goes on.
    private fun setHeld(now: Set<Arrow>) {
        for (a in Arrow.entries) {
            held[a.ordinal] = voices.keep(held[a.ordinal], a in now) {
                ArrowSound(Random(rng.nextLong()), arrowSounds.of(a), panned(a.right * ARROW_SIDE_PAN)).also { it.ramp(1.0) }
            }
        }
    }

    private fun mixVoices(n: Int) {
        var i = voices.size - 1
        while (i >= 0) {
            val v = voices[i]
            v.mix(left, right, n)
            if (v.done) {
                if (v === crowd) crowd = null
                voices.removeAt(i)
            }
            i--
        }
    }
}
