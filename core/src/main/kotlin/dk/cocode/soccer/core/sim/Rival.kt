package dk.cocode.soccer.core.sim

import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

// The opponent of the one-against-one match (#111). He runs to the ball, takes it, runs at the player's goal and shoots. He is a
// little slower than the player, and slower still with the ball, so he can be caught.

private const val RIVAL_CARRY = 0.6 // m: the ball is this far ahead of him
private const val RIVAL_SHOT_X = 6.0 // m from the player's goal line: where he shoots
private const val RIVAL_WIDE = 0.8 // m: he may miss the goal by this much
private const val STAND_OFF = 1.5 // s: who loses the ball, or misses it, cannot take it for this long
private const val AFTER_SHOT = 1.0 // s he stands after a shot

// rest: the seconds he still stands. voyArmed: as the keeper's, he shouts once each time he comes close.
class Rival(var pos: Vec, internal val rand: Random, var hasBall: Boolean = false) {
    var moving = false
    internal var strength = Strength.MEDIUM
    private var rest = 0.0
    private var voyArmed = true

    // The player took the ball from him.
    internal fun robbed() {
        if (hasBall) rest = STAND_OFF
        hasBall = false
    }

    internal fun move(w: World, dt: Double, events: MutableList<Event>) {
        rest = max(0.0, rest - dt)
        moving = rest == 0.0
        if (!moving) return
        if (hasBall) attack(w, dt, events) else chase(w, dt, events)
    }

    private fun run(way: Vec, speed: Double, dt: Double) {
        pos = pos.along(way, speed * dt)
    }

    private fun chase(w: World, dt: Double, events: MutableList<Event>) {
        val d = dist(pos, w.ball)
        if (d < DRIBBLE_DIST && hypot(w.ballVel.x, w.ballVel.y) <= TAKE_MAX_SPEED) return challenge(w, events)
        run(toward(pos, w.ball), strength.speed, dt)
        val close = w.hasBall && d < VOY_DIST
        if (close && voyArmed) events.add(Event.Voy(pos.x, pos.y))
        if (close || d > VOY_REARM) voyArmed = !close
    }

    private fun challenge(w: World, events: MutableList<Event>) {
        if (w.oursHaveBall) {
            if (rand.nextDouble() >= strength.tackles) {
                rest = STAND_OFF
                return
            }
            if (w.hasBall) w.rest = STAND_OFF else w.mate?.robbed()
        }
        w.hasBall = false
        w.shot = false
        hasBall = true
        events.add(Event.RivalTake(w.ball.x, w.ball.y))
    }

    private fun attack(w: World, dt: Double, events: MutableList<Event>) {
        if (pos.x <= RIVAL_SHOT_X) return shoot(w, events)
        val way = toward(pos, OWN_GOAL)
        run(way, strength.dribble, dt)
        w.ball = Vec(pos.x + way.x * RIVAL_CARRY, pos.y + way.y * RIVAL_CARRY)
        w.ballVel = Vec(way.x * strength.dribble, way.y * strength.dribble) // it rolls, so it is heard
    }

    private fun shoot(w: World, events: MutableList<Event>) {
        val way = toward(w.ball, Vec(0.0, rand.nextDouble(POST_LEFT - RIVAL_WIDE, POST_RIGHT + RIVAL_WIDE)))
        w.ballVel = kicked(way)
        w.shot = true
        hasBall = false
        rest = AFTER_SHOT
        events.add(Event.RivalKick(w.ball.x, w.ball.y))
    }
}
