package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.dist
import kotlin.math.min

private const val HEARD = 3
private const val HEARD_WITHIN = 10.0 // m

// Who is heard as he and the player pass each other: every opponent, or, in the full match, the one nearest to the ball.
internal fun heardPassing(w: World): List<Rival> = if (w.crowded) listOf(w.rivals.minBy { dist(it.pos, w.ball) }) else w.rivals

// Whose steps are heard: everybody's in the smaller matches. In the full match (#152, #167), where all of them would be a crowd, the
// nearest three within 10 m, and whoever has the ball wherever they are.
internal fun heard(w: World): Pair<List<Rival>, List<Mate>> {
    if (!w.crowded) return w.rivals to w.mates
    fun away(p: Vec) = dist(p, w.player)
    val third = (w.rivals.map { away(it.pos) } + w.mates.map { away(it.pos) }).sorted()[HEARD - 1]
    val far = min(third, HEARD_WITHIN)
    return w.rivals.filter { it.hasBall || away(it.pos) <= far } to w.mates.filter { away(it.pos) <= far }
}
