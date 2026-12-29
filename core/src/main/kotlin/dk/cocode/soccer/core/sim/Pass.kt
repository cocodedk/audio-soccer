package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

// What the teammate and the opponents do alike in the matches (#111, #129): carry the ball, shoot and pass.

internal const val CROWDED = 3.0 // m: a player of the other side this close makes one pass
internal const val BACK_PASS = 4.0 // m: in the full match nobody passes to one further behind them than this, if there is another
internal const val HERE_EVERY = 6.0 // s from one call for the ball to the next
private const val CARRY = 0.6 // m: the ball is this far ahead of the one who runs with it
private const val SHOT_WIDE = 0.8 // m: a shot may miss the goal by this much
private const val AHEAD = 12.0 // m: how far in front of the ball a teammate waits for a pass
private const val PASS_ROOM = 5.0 // m: nearer than this the line of the kick is within his reach of a straight shot
private const val LONG_FROM = 12.0 // m further up the pitch than the ball: nearer than this is no long pass
private const val PASS_ARRIVES = 4.0 // m/s a pass still has where it is meant to be: under TAKE_MAX_SPEED, so it can be taken

// Where the player's side stands, their keeper not counted.
internal val World.ourSpots: List<Vec> get() = mates.map { it.pos } + player

// How far the nearest of the other side is from there.
internal fun roomAt(at: Vec, foes: List<Vec>): Double = foes.minOf { dist(it, at) }

// And of the opponents.
internal fun World.room(at: Vec): Double = roomAt(at, rivals.map { it.pos })

// One at that place runs with the ball: it rolls, so it is heard.
internal fun World.carry(at: Vec, way: Vec, speed: Double) {
    ball = at.along(way, CARRY)
    ballVel = Vec.ZERO.along(way, speed)
}

// The velocity of a shot at the goal on the line goalX. A ball that lies on the line, its middle past it, is shot as if it lay before it.
internal fun shotAt(ball: Vec, goalX: Double, rand: Random): Vec {
    val from = if (ball.x in 0.0..PITCH_L) ball else Vec(clamp(ball.x, BALL_RADIUS, PITCH_L - BALL_RADIUS), ball.y)
    return kicked(toward(from, Vec(goalX, rand.nextDouble(POST_LEFT - SHOT_WIDE, POST_RIGHT + SHOT_WIDE))))
}

// Where a teammate waits: ahead of the ball but no further than last, on the side of the pitch with more room, on the line of a
// kick with Left or Right held. With no room ahead he keeps to the side, out of the way of a shot.
internal fun waitingAt(ball: Vec, last: Double): Vec {
    val ahead = if (last > PITCH_L / 2) min(AHEAD, max(0.0, last - ball.x)) else -min(AHEAD, max(0.0, ball.x - last))
    val aside = if (abs(ahead) < PASS_ROOM) CROWDED else tan(KICK_ANGLE) * abs(ahead)
    return Vec(ball.x + ahead, if (ball.y < PITCH_W / 2) ball.y + aside else ball.y - aside)
}

// The velocity of a pass from one point to another.
internal fun passed(from: Vec, to: Vec): Vec =
    Vec.ZERO.along(toward(from, to), sqrt(PASS_ARRIVES * PASS_ARRIVES + 2 * FRICTION * dist(from, to)))

// Whom a long pass goes to: with Left or Right held somebody on that side, else anybody, of those far ahead the one with the most room; null
// when nobody is far ahead.
internal fun World.longTo(dir: Vec): Vec? {
    val ahead = mates.map { it.pos }.filter { it.x >= ball.x + LONG_FROM }
    return ahead.filter { isThere(it, Vec(0.0, dir.y)) }.ifEmpty { ahead }.maxByOrNull { room(it) }
}
