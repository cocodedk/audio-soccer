package dk.cocode.soccer.core.sim

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

// The player's teammate in the two-against-two match (#129). While the player has the ball he runs ahead of it, where a kick with
// Left or Right held reaches him. With the ball he runs at the goal and shoots, or passes to the player when an opponent is close.
// He goes for a free ball, or the opponents', when he is nearer to it than the player.

private const val MATE_SPEED = 3.4 // m/s, against PLAYER_SPEED 4
private const val MATE_DRIBBLE = 2.8 // m/s with the ball
private const val MATE_CARRY = 0.6 // m: the ball is this far ahead of him
private const val MATE_SHOT_X = PITCH_L - 6 // where he shoots
private const val MATE_WIDE = 0.8 // m: he may miss the goal by this much
private const val AHEAD = 12.0 // m: how far in front of the ball he waits for a pass
private const val PASS_REACH = 1.2 // m: how near a pass must come for him to stop it, at any speed
private const val CROWDED = 3.0 // m: an opponent this close makes him pass
private const val PASS_ARRIVES = 4.0 // m/s his pass still has at the player: under TAKE_MAX_SPEED, so it can be taken
private const val AFTER_KICK = 1.0 // s he stands after a kick

class Mate(var pos: Vec, private val rand: Random) {
    var hasBall = false
    var moving = false
        private set
    private var rest = 0.0

    // An opponent or a keeper took the ball from him.
    internal fun robbed() {
        if (hasBall) rest = AFTER_KICK
        hasBall = false
    }

    internal fun move(w: World, dt: Double, events: MutableList<Event>) {
        rest = max(0.0, rest - dt)
        moving = rest == 0.0
        if (!moving) return
        val nearer = dist(pos, w.ball) < dist(w.player, w.ball)
        when {
            hasBall -> attack(w, dt, events)
            w.hasBall -> run(waiting(w.ball), dt)
            canTake(w) -> take(w, events)
            nearer -> run(w.ball, dt)
            else -> run(waiting(w.ball), dt)
        }
    }

    private fun run(to: Vec, dt: Double) {
        val d = dist(pos, to)
        moving = d > 0.1
        if (moving) pos = pos.along(toward(pos, to), min(d, MATE_SPEED * dt))
    }

    // Ahead of the ball, on the side of the pitch with more room, on the line of a kick to that side.
    private fun waiting(ball: Vec): Vec {
        val ahead = min(AHEAD, max(0.0, MATE_SHOT_X - ball.x))
        val aside = tan(KICK_ANGLE) * AHEAD
        return Vec(ball.x + ahead, if (ball.y < PITCH_W / 2) ball.y + aside else ball.y - aside)
    }

    private fun canTake(w: World): Boolean {
        val passed = w.shot && w.ballVel.x > 0 // kicked up the pitch, by the player
        val slow = hypot(w.ballVel.x, w.ballVel.y) <= TAKE_MAX_SPEED
        return !w.rivalsHaveBall && dist(pos, w.ball) < PASS_REACH && (passed || slow)
    }

    private fun take(w: World, events: MutableList<Event>) {
        hasBall = true
        w.shot = false
        events.add(Event.MateTake(w.ball.x, w.ball.y))
    }

    private fun attack(w: World, dt: Double, events: MutableList<Event>) {
        if (pos.x >= MATE_SHOT_X) {
            val at = Vec(PITCH_L, rand.nextDouble(POST_LEFT - MATE_WIDE, POST_RIGHT + MATE_WIDE))
            return kick(w, toward(w.ball, at), KICK_SPEED, shot = true, events)
        }
        if (w.rivals.any { dist(it.pos, pos) < CROWDED }) {
            val d = dist(w.ball, w.player)
            return kick(w, toward(w.ball, w.player), sqrt(PASS_ARRIVES * PASS_ARRIVES + 2 * FRICTION * d), shot = false, events)
        }
        val way = toward(pos, GOAL)
        pos = pos.along(way, MATE_DRIBBLE * dt)
        w.ball = pos.along(way, MATE_CARRY)
        w.ballVel = Vec.ZERO.along(way, MATE_DRIBBLE) // it rolls, so it is heard
    }

    private fun kick(w: World, way: Vec, speed: Double, shot: Boolean, events: MutableList<Event>) {
        w.ballVel = Vec.ZERO.along(way, speed)
        w.shot = shot
        hasBall = false
        rest = AFTER_KICK
        events.add(Event.MateKick(w.ball.x, w.ball.y, pass = !shot))
    }
}
