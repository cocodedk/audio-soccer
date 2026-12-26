package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.dist
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

// Who comes toward the player from the side in the full match, a soft sound for each (the tester, #161): a teammate or an opponent,
// from the left or from the right. hz: where in the range of tones it is.
enum class Coming(val mate: Boolean, val left: Boolean, internal val hz: Double) {
    MATE_LEFT(true, true, 392.0), MATE_RIGHT(true, false, 660.0), RIVAL_LEFT(false, true, 950.0), RIVAL_RIGHT(false, false, 2500.0)
}

private const val WITHIN = 7.0 // m: nobody further away is heard coming
private const val SOFTEST = 0.3 // of the level there; it grows to 1 at the player
private const val STARTS = 1.5 // m/s nearer from which one is coming
private const val STOPS = 0.3 // and at which they no longer are
private const val SMOOTH = 0.3 // s over which that speed is taken, so that a turn does not cut the sound up
private const val ASIDE_LEAST = 1.5 // m to the side: nearer than this it is neither left nor right
private const val ASIDE_SHARE = 0.5 // and as a share of how far they are in front or behind

// Finds who is coming, and tells hear how loud each of the four is, every frame that there is one.
internal class Approach(private val hear: (Map<Coming, Double>) -> Unit) {
    private class Track(var away: Double, var speed: Double = 0.0, var coming: Boolean = false)

    private val tracks = HashMap<Any, Track>()
    private var heard = false

    // Nobody is heard any more, and who comes next is found anew.
    fun hush() {
        tracks.clear()
        if (heard) hear(emptyMap())
        heard = false
    }

    fun update(w: World, dt: Double, events: List<Event>) {
        if (!w.crowded || dt <= 0) return // the first frame after a pause takes no time
        if (events.any { it is Event.Change }) tracks.clear() // the player is somewhere else
        val levels = HashMap<Coming, Double>()
        for (r in w.rivals) follow(r, r.pos, w, dt, levels)
        for (m in w.mates) follow(m, m.pos, w, dt, levels)
        if (heard || levels.isNotEmpty()) hear(levels)
        heard = levels.isNotEmpty()
    }

    private fun follow(who: Any, at: Vec, w: World, dt: Double, levels: MutableMap<Coming, Double>) {
        val away = dist(at, w.player)
        val t = tracks.getOrPut(who) { Track(away) }
        t.speed += ((t.away - away) / dt - t.speed) * min(1.0, dt / SMOOTH)
        t.away = away
        t.coming = t.speed > if (t.coming) STOPS else STARTS
        val aside = at.y - w.player.y
        if (!t.coming || away > WITHIN || abs(aside) < maxOf(ASIDE_LEAST, abs(at.x - w.player.x) * ASIDE_SHARE)) return
        val from = Coming.entries.first { it.mate == who is Mate && it.left == aside < 0 }
        levels[from] = maxOf(levels[from] ?: 0.0, 1 - (1 - SOFTEST) * away / WITHIN)
    }
}

private const val COMING_RAMP = 0.12 // s: it swells and goes, with no click
private const val MATE_LEVEL = 0.03
private const val RIVAL_LEVEL = 0.17

// The sound of one of the four. A teammate's is a soft hollow tone, an opponent's a soft rough breath; from the left it is low, from
// the right it is high, so they are told apart on the phone's speaker too. With headphones it comes from that side.
internal class ComingSound(rng: Random, private val from: Coming) : Bed(rng, COMING_RAMP, 0.0) {
    private val breath = Biquad(FilterType.BANDPASS, from.hz, 3.0)

    fun follow(level: Double, pan: Double) {
        ramp(level)
        place(pan)
    }

    override fun sample() =
        if (from.mate) MATE_LEVEL * (wave(from.hz) + 0.3 * wave(3 * from.hz)) * swell(3.0, 0.2)
        else RIVAL_LEVEL * breath.process(rng.noise()) * swell(6.0, 0.35)
}

// The ones of the four that sound now, in the mixer's list of voices.
internal class ComingSounds(private val rng: Random, private val voices: MutableList<Voice>) {
    private val now = arrayOfNulls<ComingSound>(Coming.entries.size) // by its ordinal

    fun clear() = now.fill(null)

    fun set(levels: Map<Coming, Double>, panned: (Double) -> Double) {
        for (c in Coming.entries) {
            voices.keep(now, c.ordinal, c in levels) { ComingSound(Random(rng.nextLong()), c) }
                ?.follow(levels.getValue(c), panned(if (c.left) -ARROW_SIDE_PAN else ARROW_SIDE_PAN))
        }
    }
}
