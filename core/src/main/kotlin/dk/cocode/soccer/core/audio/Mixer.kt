package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val SAMPLE_RATE = 44100
const val CHANNELS = 2 // render() gives left and right samples in turn

// The game's sounds. Every one is synthesized (recipes in Sfx.kt); the app has no audio files.
enum class Sound { RATTLE, TICK, TAP, KICK, BOARD, END_WALL, BRUSH, STEP, CHIME, POST, SAVE, GOAL, KEEPER_STEP, FANFARE, PAST }

// What the soundscape plays into. behind runs the sound through a 2000 Hz lowpass; stretch (0.35 to 1) shortens the chime;
// pan places it from -1 (left ear) to 1 (right ear), heard only with headphones.
interface SoundSink {
    fun play(sound: Sound, gain: Double = 1.0, behind: Boolean = false, stretch: Double = 1.0, pan: Double = 0.0)

    // The player's Sound setting: on, sounds are panned and the mix is louder (Loudness.HEADPHONES); off, both ears hear the
    // same mix as the phone's speaker. Takes effect for the sounds played after it.
    fun headphones(on: Boolean)

    // The crowd bed's level, reached in a straight ramp of a second or so; 0.0 stops it once the ramp has run out.
    fun crowd(level: Double)

    // Fades out everything that sounds, the crowd bed too. For the moment the game stops: a pause, a menu, the background.
    fun silence()

    // The arrow buttons a finger is on now (#80): each sounds its wind until it is no longer in the set.
    fun wind(held: Set<Arrow>)
}

// Frames mixed at a time, so a render of any length needs no more than this one scratch buffer.
private const val CHUNK = 1024

private sealed interface Command {
    class Play(val sound: Sound, val gain: Double, val behind: Boolean, val stretch: Double, val pan: Double) : Command
    class SetCrowd(val level: Double) : Command
    data object Silence : Command
    class Headphones(val on: Boolean) : Command
    class SetWind(val held: Set<Arrow>) : Command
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
    private val winds = arrayOfNulls<Wind>(Arrow.entries.size) // by the arrow's ordinal

    internal val voiceCount get() = voices.size

    // The trial's play() never throws, a failed sound must not break the game: a gain or stretch that is not a finite number
    // would poison the render (a NaN makes the sample conversion throw on every call), so such a sound is dropped here.
    // A pan that is not a finite number counts as the middle; one beyond an ear, as that ear.
    override fun play(sound: Sound, gain: Double, behind: Boolean, stretch: Double, pan: Double) {
        val p = if (pan.isFinite()) pan.coerceIn(-1.0, 1.0) else 0.0
        if (gain.isFinite() && stretch.isFinite()) push(Command.Play(sound, gain, behind, stretch, p))
    }

    override fun headphones(on: Boolean) = push(Command.Headphones(on))

    // A level that is not a finite number is ignored; a negative one counts as 0.0.
    override fun crowd(level: Double) {
        if (level.isFinite()) push(Command.SetCrowd(level.coerceAtLeast(0.0)))
    }

    // Fades everything that sounds out over 60 ms; sounds played after it are not touched.
    override fun silence() = push(Command.Silence)

    override fun wind(held: Set<Arrow>) = push(Command.SetWind(held))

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
                is Command.Play -> sfx.play(c.sound, c.gain, c.behind, c.stretch, panned(c.pan))
                is Command.SetCrowd -> setCrowd(c.level)
                Command.Silence -> silenceAll()
                is Command.Headphones -> limiter.loudness = if (c.on) Loudness.HEADPHONES else Loudness.SPEAKERS
                is Command.SetWind -> setWind(c.held)
            }
        }
    }

    // The crowd bed fades with the rest, and a crowd() after it starts a new bed, as the trial's stopAll() does.
    private fun silenceAll() {
        crowd = null
        winds.fill(null)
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

    // A pan is heard only with headphones; on the speaker both ears hear the same.
    private fun panned(pan: Double) = if (limiter.loudness == Loudness.HEADPHONES) pan else 0.0

    // A wind let go ramps down and ends itself; a wind held anew starts its own voice; a wind still held goes on.
    private fun setWind(held: Set<Arrow>) {
        for (a in Arrow.entries) {
            val w = winds[a.ordinal]
            if (w != null && a !in held) {
                w.ramp(0.0)
                winds[a.ordinal] = null
            } else if (w == null && a in held) {
                val new = Wind(Random(rng.nextLong()), a, panned(a.right * WIND_SIDE_PAN))
                winds[a.ordinal] = new
                voices += new
                new.ramp(WIND_LEVEL)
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
