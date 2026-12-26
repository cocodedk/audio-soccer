package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.LineOutcome
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.lineOutcome
import kotlin.math.abs
import kotlin.math.min

private const val EDGE = 5.0 // m: a ball this near a line is close to going out, more than a second at a run (#172)
private const val EDGE_SLOWEST = 0.5 // s between the soft notes at EDGE from the line
private const val EDGE_FASTEST = 0.1 // and on it, with hardly a gap between them
private const val CLEAR_OF = 0.7 // m in front or behind from which one has passed the other: side by side is neither
private const val ASIDE = 4.0 // m: one who passes further to the side than this is not heard

// What the player is near in a match with an opponent (the tester, #159, #160): a soft note that repeats while the ball is close to
// going out, whoever has it or had it last (#183), and a small ding as the player passes an opponent or is passed. play is the soundscape's: a sound,
// and where.
internal class Surroundings(private val play: (Sound, World, Vec) -> Unit) {
    private var wait = 0.0 // seconds to the next note
    private val inFront = HashMap<Rival, Boolean>() // whether each opponent was last in front of the player; a restart brings new ones, a pause does not

    fun reset() {
        wait = 0.0
    }

    fun update(w: World, dt: Double, events: List<Event>) {
        edge(w, dt)
        if (events.any { it is Event.Change }) inFront.clear() // the player is somewhere else, and has passed nobody
        val passing = heardPassing(w)
        for (r in w.rivals) {
            val ahead = r.pos.x - w.player.x
            if (abs(ahead) < CLEAR_OF) continue
            val front = ahead > 0
            if (inFront.put(r, front) == !front && abs(r.pos.y - w.player.y) <= ASIDE && r in passing) play(Sound.PASSED, w, r.pos)
        }
    }

    private fun edge(w: World, dt: Double) {
        val out = nearOut(w)
        if (out == null) {
            wait = 0.0
            return
        }
        val every = EDGE_FASTEST + dist(out, w.ball) / EDGE * (EDGE_SLOWEST - EDGE_FASTEST)
        wait = min(wait - dt, every) // closing in shortens the wait at once
        if (wait > 0) return
        wait += every // what a frame ran over counts for the next one
        play(Sound.EDGE, w, out)
    }

    // The place within EDGE m where the ball would go out, on a side line or an end line, but not in a goal, unless it is the player's own
    // and their side has the ball; null when there is none.
    private fun nearOut(w: World): Vec? {
        if (!w.goesOut || w.keeperHolds || w.flying) return null
        val b = w.ball
        val beside = lineOutcome(b.y, w.postTouch) == LineOutcome.WALL
        val ownEnd = Vec(0.0, b.y).takeIf { beside || w.lastOurs }
        val end = Vec(PITCH_L, b.y).takeIf { beside }
        return listOfNotNull(Vec(b.x, 0.0), Vec(b.x, PITCH_W), ownEnd, end).minBy { dist(it, b) }.takeIf { dist(it, b) < EDGE }
    }
}
