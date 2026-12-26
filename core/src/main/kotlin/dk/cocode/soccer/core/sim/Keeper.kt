package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

// The keepers. In the levels and the five-minute match he slides along his goal line. In the one-against-one match (#111, #122) he
// also dives at shots, and comes out to take the ball and kick it to the middle. A shot he saves he tips behind the line, or it flies
// off his foot, or off his hands onto the post or in, or he holds it and then kicks it to the middle, as he does at a goal kick (the tester, #143).

private const val OUT_FROM = 14 // m from the middle of his goal: a ball this near brings him out
private const val OUT_SPEED = 2.6 // m/s: slower than the player, so he can be passed
private const val OUT_WINS = 0.3 // how often he gets the ball from the one who has it
private const val BEATEN = 2.5 // s he stands after missing it
private const val OUT_DIVE = 6.0 // m/s: his dive at a shot when he is away from his line (#132)
private const val OUT_SAVES = 0.45 // how often that dive can stop the ball; otherwise it goes past him, however near
private const val TIPS = 0.35 // how many of his saves go behind the line, for a corner (#138)
private const val FOOT_SAVES = 0.25 // and how many he makes with his foot
private const val SLIPS = 0.05 // and how many shots go off his hands into the goal or onto a post (#150); he holds the rest
private const val HOLD = 1.5 // s he has the ball before he kicks it to the middle
private const val FOOT_NEAR = 16.0 // m from his goal line: where a ball off his foot ends up, at the nearest; past OUT_FROM
private const val FOOT_FAR = 30.0 // and at the furthest
private const val FOOT_SIDE = 4.0 // m from the side lines it stays, so that it is not out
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
    private var hold = 0.0 // seconds until he kicks away the ball he has

    val holds: Boolean get() = hold > 0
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

    // He stops a shot at that place, in a match with an opponent; false for a keeper of the levels, off whom it bounces.
    internal fun stops(w: World, at: Vec, speed: Double, events: MutableList<Event>): Boolean {
        val draws = match ?: return false
        val how = draws.nextDouble()
        if (how in TIPS + FOOT_SAVES..<TIPS + FOOT_SAVES + SLIPS) {
            slips(w, at, speed, draws, events)
            return true
        }
        events.add(Event.Save(at.x, at.y, speed, own))
        take(w, pos)
        when {
            how < TIPS -> out(w, Restart.CORNER, goal.x, at.y, events)
            how < TIPS + FOOT_SAVES -> {
                val far = draws.nextDouble(FOOT_NEAR, FOOT_FAR)
                clear(w, passed(pos, Vec(if (own) far else PITCH_L - far, draws.nextDouble(FOOT_SIDE, PITCH_W - FOOT_SIDE))), events)
            }
            else -> hold = HOLD
        }
        return true
    }

    // Off his hands: no save. On his line the ball goes in or onto the nearer post; away from it, it flies on, a little to the side.
    private fun slips(w: World, at: Vec, speed: Double, draws: Random, events: MutableList<Event>) {
        events.add(Event.Hit(at.x, at.y, Body.KEEPER))
        w.lastOurs = own
        if (isOut) {
            saves = false
            w.turnBall(draws)
        } else if (draws.nextBoolean()) {
            goesIn(w, at.x, at.y, speed, events)
        } else {
            onPost(w, at.x, if (at.y < goal.y) POST_LEFT else POST_RIGHT, speed, events)
        }
    }

    internal fun goalKick(w: World) {
        pos = w.ball
        take(w, pos)
        hold = HOLD
    }

    // The ball is his, whoever had it.
    private fun take(w: World, at: Vec) {
        w.ball = at
        w.ballVel = Vec.ZERO
        w.shot = false
        w.lastOurs = own
        w.hasBall = false
        w.mates.forEach { it.robbed() }
        w.rivals.forEach { it.hasBall = false }
    }

    // He follows the ball's y (inside the band in front of the goal) at KEEPER_SPEED while the player dribbles, and at his dive speed
    // from the moment a shot is kicked until the ball is saved, hits a post or stops. y: where he goes instead, in the full match.
    private fun follow(w: World, most: Double, y: Double = inBand(w.ball.y)) = slide(pos.x, y, 0.0, most)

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
            holds -> keep(w, draws, dt, events)
            rest > 0 -> moving = false
            atHim && isOut -> diveOut(w, draws, dt, events)
            atHim -> follow(w, most)
            !w.shot && !ours && !w.flying && dist(w.ball, goal) < OUT_FROM && shouldComeOut(w, own, goal, pos, foeHas) -> comeOut(w, foeHas, draws, dt, events)
            isOut -> slide(line, place(w), OUT_SPEED * dt, KEEPER_SPEED * dt)
            else -> follow(w, most, place(w))
        }
    }

    private fun place(w: World) = if (w.crowded) bestPlace(w.ball, line) else inBand(w.ball.y)

    private fun keep(w: World, draws: Random, dt: Double, events: MutableList<Event>) {
        moving = false
        hold = max(0.0, hold - dt)
        if (!holds) clear(w, toMiddle(w, draws), events)
    }

    private fun comeOut(w: World, foeHas: Boolean, draws: Random, dt: Double, events: MutableList<Event>) {
        if (dist(pos, w.ball) >= DRIBBLE_DIST) {
            pos = pos.along(toward(pos, w.ball), OUT_SPEED * dt)
            moving = true
        } else if (foeHas && draws.nextDouble() >= OUT_WINS) {
            rest = BEATEN
        } else if (hypot(w.ballVel.x, w.ballVel.y) <= TAKE_MAX_SPEED) {
            clear(w, toMiddle(w, draws), events)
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
        if (stops && dist(pos, w.ball) <= KEEPER_REACH) {
            stops(w, w.ball, hypot(w.ballVel.x, w.ballVel.y), events)
            return
        }
        val passes = w.ball.y + w.ballVel.y / w.ballVel.x * (pos.x - w.ball.x)
        pos = Vec(pos.x, pos.y + clamp(passes - pos.y, -OUT_DIVE * dt, OUT_DIVE * dt))
    }

    private fun toMiddle(w: World, draws: Random) = kicked(toward(w.ball, Vec(PITCH_L / 2, PITCH_W / 2 + draws.nextDouble(-CLEAR_WIDTH, CLEAR_WIDTH))))

    private fun clear(w: World, vel: Vec, events: MutableList<Event>) {
        events.add(Event.Clear(w.ball.x, w.ball.y, own))
        take(w, w.ball)
        w.ballVel = vel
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
