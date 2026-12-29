package dk.cocode.soccer.core.sim

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// "A bit of chance, not too much" (the tester, #150), in the matches with an opponent: a shot can hit a player of the other side, and
// off the post, or off the keeper's hands, the ball does not always do the same.

private const val BODY = 0.8 // m: a shot that passes a player this near can hit him
private const val HITS = 0.3 // how often it does
private const val COMES_BACK = 0.5 // how many of the hits send the ball back; the others only turn it, and it is still a shot
private const val TURN_LEAST = PI / 12
private const val TURN_MOST = PI / 4
private const val CORNER_MISS = PI / 15 // 12 degrees; from there the goal is 9 degrees wide
private const val FREE_MISS = PI / 60 // 3 degrees; from 20 m the goal is 13 degrees wide
private const val KEPT = 0.7 // of its speed, when it is turned
private const val KEPT_BACK = 0.5 // and when it comes back
private const val POST_IN = 0.1 // how many balls on the post go in
private const val POST_OUT = 0.3 // and how many go out; the others come back into play
private const val POST_SIDE = 4.0 // m/s to either side that those get from the post

// The draws of a match with an opponent; without one there is no chance.
private val World.chance: Random? get() = rivals.firstOrNull()?.rand

internal fun Vec.turned(angle: Double, share: Double) =
    Vec((x * cos(angle) - y * sin(angle)) * share, (x * sin(angle) + y * cos(angle)) * share)

// Radians that a shot from a corner or a free kick goes off its aim, to either side: from a corner most of them miss (#224).
internal fun World.setMiss(): Double = (if (cross == null) FREE_MISS else CORNER_MISS).let { chance?.nextDouble(-it, it) } ?: 0.0

// Turns the ball a little, to either side.
internal fun World.turnBall(draws: Random) {
    val angle = draws.nextDouble(TURN_LEAST, TURN_MOST)
    ballVel = ballVel.turned(if (draws.nextDouble() < 0.5) angle else -angle, KEPT)
}

private class Man(val who: Any, val at: Vec, val body: Body)

// The players of the side that did not have the ball last.
private fun World.others() =
    if (lastOurs) rivals.map { Man(it, it.pos, Body.RIVAL) }
    else listOf(Man(this, player, Body.PLAYER)) + mates.map { Man(it, it.pos, Body.MATE) }

// A shot, or a ball that came back off the post, passes the players of the side that did not kick it. Each time it comes close to one
// there is one draw.
internal fun hitPlayers(w: World, events: MutableList<Event>) {
    val draws = w.chance ?: return
    if (!w.flying || !(w.shot || w.offPost)) {
        w.close = emptySet()
        w.offPost = false
        return
    }
    val near = w.others().filter { dist(it.at, w.ball) < BODY }
    val hit = near.firstOrNull { it.who !in w.close && draws.nextDouble() < HITS }
    w.close = near.map { it.who }.toSet()
    if (hit == null) return
    if (draws.nextDouble() < COMES_BACK) {
        w.ballVel = w.ballVel.turned(PI + draws.nextDouble(-TURN_MOST, TURN_MOST), KEPT_BACK)
        w.shot = false
    } else {
        w.turnBall(draws)
    }
    w.offPost = false
    w.lastOurs = !w.lastOurs
    events.add(Event.Hit(w.ball.x, w.ball.y, hit.body))
}

// The ball is on a post of the goal on that line, moving at v: it goes in, or out, or comes back into play.
internal fun onPost(w: World, line: Double, y: Double, speed: Double, events: MutableList<Event>) {
    val v = w.ballVel
    events.add(Event.Post(line, if (y < GOAL.y) POST_LEFT else POST_RIGHT, speed))
    val draws = w.chance
    val how = draws?.nextDouble() ?: 1.0
    if (how < POST_IN) return goesIn(w, line, y, speed, events)
    if (how < POST_IN + POST_OUT) return outAtEnd(w, line, y, events)
    w.ball = Vec(2 * line - w.ball.x, w.ball.y)
    w.ballVel = Vec(-v.x * POST_BOUNCE, v.y + (draws?.nextDouble(-POST_SIDE, POST_SIDE) ?: 0.0))
    w.offPost = true
}

internal fun goesIn(w: World, line: Double, y: Double, speed: Double, events: MutableList<Event>) {
    val own = line == 0.0
    w.ball = Vec(line + if (own) -IN_NET else IN_NET, y)
    w.ballVel = Vec.ZERO
    w.scored = true
    events.add(if (own) Event.Conceded else Event.Goal(line, y, speed))
}

private const val IN_NET = 0.6 // m behind the line
