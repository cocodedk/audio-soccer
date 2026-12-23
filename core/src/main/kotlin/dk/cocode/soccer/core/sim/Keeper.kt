package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

// The keepers. In the levels and the five-minute match he slides along his goal line. In the one-against-one match (#111, #122) he
// also dives at shots, and comes out to take the ball and kick it to the middle.

private const val OUT_FROM = 14 // m from the middle of his goal: a ball this near brings him out
private const val OUT_SPEED = 2.6 // m/s: slower than the player, so he can be passed
private const val OUT_WINS = 0.3 // how often he gets the ball from the one who has it
private const val BEATEN = 2.5 // s he stands after missing it
private const val OUT_DIVE = 6.0 // m/s: his dive at a shot when he is away from his line (#132)
private const val OUT_SAVES = 0.45 // how often that dive can stop the ball; otherwise it goes past him, however near
private const val TIPS = 0.35 // how many of his saves go behind the line, for a corner (#138)
private const val CLEAR_WIDTH = 8.0 // m to either side of the middle of the pitch that he aims at

// He stands at his place on the line and slides along it. `voyArmed` is false from the moment he shouts until the ball has gone away
// again, so he shouts once per approach. match: the draws of a keeper of the one-against-one match; without it he stands still for
// shots and stays on his line.
class Keeper(var pos: Vec, var moving: Boolean = false, var voyArmed: Boolean = true, private val match: Random? = null) {
    private val line = pos.x
    private val own = line < PITCH_L / 2 // the player's keeper
    private val goal = if (own) OWN_GOAL else GOAL
    private var dive: Double? = null // m/s toward the shot on its way
    private var rest = 0.0 // seconds he still stands
    private var saves: Boolean? = null // away from his line: whether his dive can stop the shot on its way

    val isOut: Boolean get() = abs(pos.x - line) > 1e-6

    internal fun speed(shot: Boolean): Double {
        if (!shot) {
            dive = null
            saves = null
        } else if (dive == null) {
            dive = match?.nextDouble(DIVE_SLOW, DIVE_FAST) ?: 0.0
        }
        return dive ?: KEEPER_SPEED
    }

    // Whether a save of his goes behind the line.
    internal fun tips() = match != null && match.nextDouble() < TIPS

    // He follows the ball's y (inside the band in front of the goal) at KEEPER_SPEED while the player dribbles, and at his dive speed
    // from the moment a shot is kicked until the ball is saved, hits a post or stops.
    private fun follow(w: World, most: Double) = slide(pos.x, clamp(w.ball.y, KEEPER_MIN_Y, KEEPER_MAX_Y), 0.0, most)

    private fun slide(x: Double, y: Double, mostX: Double, mostY: Double) {
        val next = Vec(pos.x + clamp(x - pos.x, -mostX, mostX), pos.y + clamp(y - pos.y, -mostY, mostY))
        moving = dist(next, pos) > 1e-6
        pos = next
    }

    internal fun move(w: World, dt: Double, events: MutableList<Event>) {
        val rivalHas = w.rivalsHaveBall
        val ours = if (own) w.oursHaveBall else rivalHas
        val foeHas = if (own) rivalHas else w.oursHaveBall
        rest = max(0.0, rest - dt)
        val atHim = w.shot && w.ballVel.x * (goal.x - PITCH_L / 2) > 0 // a shot toward his end, not the other
        val most = speed(atHim) * dt // asked each step, so that every shot gets a dive of its own
        val draws = match
        when {
            draws == null -> follow(w, most)
            rest > 0 -> moving = false
            atHim && isOut -> diveOut(w, draws, dt, events)
            atHim -> follow(w, most)
            !w.shot && !ours && dist(w.ball, goal) < OUT_FROM -> comeOut(w, foeHas, draws, dt, events)
            isOut -> slide(line, clamp(w.ball.y, KEEPER_MIN_Y, KEEPER_MAX_Y), OUT_SPEED * dt, KEEPER_SPEED * dt)
            else -> follow(w, most)
        }
    }

    private fun comeOut(w: World, foeHas: Boolean, draws: Random, dt: Double, events: MutableList<Event>) {
        if (dist(pos, w.ball) >= DRIBBLE_DIST) {
            pos = pos.along(toward(pos, w.ball), OUT_SPEED * dt)
            moving = true
        } else if (foeHas && draws.nextDouble() >= OUT_WINS) {
            rest = BEATEN
        } else if (hypot(w.ballVel.x, w.ballVel.y) <= TAKE_MAX_SPEED) {
            clear(w, draws)
            events.add(Event.Clear(w.ball.x, w.ball.y, own))
        }
    }

    // Away from his line he throws himself to where the shot will pass him, and lies there when it is past.
    private fun diveOut(w: World, draws: Random, dt: Double, events: MutableList<Event>) {
        moving = false
        if (abs(w.ball.x - goal.x) <= abs(pos.x - goal.x)) {
            rest = BEATEN
            return
        }
        val stops = saves ?: (draws.nextDouble() < OUT_SAVES).also {
            saves = it
            events.add(Event.Dive(pos.x, pos.y))
        }
        if (stops && dist(pos, w.ball) <= KEEPER_REACH) return block(w, draws, events)
        val passes = w.ball.y + w.ballVel.y / w.ballVel.x * (pos.x - w.ball.x)
        pos = Vec(pos.x, pos.y + clamp(passes - pos.y, -OUT_DIVE * dt, OUT_DIVE * dt))
    }

    // A shot that hits him away from his line: saved, and off to the middle, or behind for a corner.
    private fun block(w: World, draws: Random, events: MutableList<Event>) {
        events.add(Event.Save(w.ball.x, w.ball.y, hypot(w.ballVel.x, w.ballVel.y), own))
        clear(w, draws)
        if (tips()) out(w, Restart.CORNER, goal.x, pos.y, events)
    }

    private fun clear(w: World, draws: Random) {
        w.ballVel = kicked(toward(w.ball, Vec(PITCH_L / 2, PITCH_W / 2 + draws.nextDouble(-CLEAR_WIDTH, CLEAR_WIDTH))))
        w.shot = false
        w.lastOurs = own
        w.hasBall = false
        w.mate?.robbed()
        w.rivals.forEach { it.hasBall = false }
    }
}

// Both keepers of a step. The one of the goal the player attacks shouts voy as the ball comes near; the player's own does not.
fun moveKeeper(w: World, dt: Double, events: MutableList<Event>) {
    w.ownKeeper?.move(w, dt, events)
    val k = w.keeper ?: return
    k.move(w, dt, events)
    val dg = dist(w.ball, GOAL)
    if (k.voyArmed && dg < VOY_DIST) {
        k.voyArmed = false
        events.add(Event.Voy(k.pos.x, k.pos.y))
    } else if (!k.voyArmed && dg > VOY_REARM) {
        k.voyArmed = true
    }
}
