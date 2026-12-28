package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.tan

// Pure ball physics, from prototype/js/ball.js: friction, side boards, end walls, goal, posts and
// keeper saves. The ball's state lives in World (ball, ballVel, shot).

// Where a ball at (x, y) kicked at `angle` (radians, positive toward the player's right) crosses the goal line.
fun crossingY(x: Double, y: Double, angle: Double): Double = y + tan(angle) * (PITCH_L - x)

// Aim help takes a line that crosses the goal line within the mouth +- AIM_MARGIN into the goal.
const val AIM_LOW = POST_LEFT - AIM_MARGIN
const val AIM_HIGH = POST_RIGHT + AIM_MARGIN

fun aimedIn(y: Double): Boolean = y >= AIM_LOW && y <= AIM_HIGH

// Which way the goal is from a ball at height y: AHEAD when a straight kick goes in, else LEFT or RIGHT.
enum class GoalSide { AHEAD, LEFT, RIGHT }

fun goalSide(y: Double): GoalSide = if (aimedIn(y)) GoalSide.AHEAD else if (y > GOAL.y) GoalSide.LEFT else GoalSide.RIGHT

// Rolling deceleration at a given speed (m/s^2): friction, plus extra drag at low speed.
fun decelAt(speed: Double): Double = FRICTION + SLOW_DRAG * max(0.0, 1 - speed / SLOW_DRAG_UNTIL)

// Metres a ball kicked at v0 rolls before it slows to vMin: the same law moveBall applies.
fun rollDistance(v0: Double, vMin: Double = 0.0): Double {
    var v = v0
    var d = 0.0
    val dt = 0.001
    while (v > vMin) {
        d += v * dt
        v -= decelAt(v) * dt
    }
    return d
}

// How far a kick reaches the goal line with the speed of a real shot (it slows to a pass below TAKE_MAX_SPEED):
// about 24 m. Further out only a strong shot of the shot button (#214) gets there.
val SHOT_RANGE = rollDistance(KICK_SPEED, TAKE_MAX_SPEED)

// What happens to a ball crossing the goal line at height y.
enum class LineOutcome { POST, GOAL, WALL }

fun lineOutcome(y: Double, touch: Double): LineOutcome = when {
    abs(y - POST_LEFT) <= touch || abs(y - POST_RIGHT) <= touch -> LineOutcome.POST
    y > POST_LEFT && y < POST_RIGHT -> LineOutcome.GOAL
    else -> LineOutcome.WALL
}

// In the matches with an opponent the ball is out there: Game starts play again, and the side that did not have it last
// has the ball. Everywhere else it bounces.
internal fun out(w: World, restart: Restart, x: Double, y: Double, events: MutableList<Event>, ownKeeper: Boolean = false) {
    if (w.goesOut) events.add(Event.Out(restart, !w.lastOurs, x, y, ownKeeper))
}

// Over a goal line: a corner when the side that defends it had the ball last, else a goal kick.
internal fun outAtEnd(w: World, line: Double, y: Double, events: MutableList<Event>) =
    out(w, if (w.lastOurs == (line == 0.0)) Restart.CORNER else Restart.GOAL_KICK, line, y, events)

private fun sideBoards(w: World, speed: Double, events: MutableList<Event>) {
    val b = w.ball
    val v = w.ballVel
    if (b.y < -w.over) {
        w.ball = Vec(b.x, -b.y)
        w.ballVel = Vec(v.x, -v.y * BALL_BOUNCE)
        events.add(Event.Board(Side.LEFT, b.x, 0.0, speed))
        out(w, Restart.THROW_IN, b.x, 0.0, events)
    } else if (b.y > PITCH_W + w.over) {
        w.ball = Vec(b.x, 2 * PITCH_W - b.y)
        w.ballVel = Vec(v.x, -v.y * BALL_BOUNCE)
        events.add(Event.Board(Side.RIGHT, b.x, PITCH_W, speed))
        out(w, Restart.THROW_IN, b.x, PITCH_W, events)
    }
}

// The ball got over a goal line this step, coming from `prev`, and the place where all of it was over decides: it is a post, a save,
// a goal or the end wall. own: the line of the player's own goal, in the one-against-one match.
private fun goalLine(w: World, prev: Vec, speed: Double, own: Boolean, events: MutableList<Event>) {
    val b = w.ball
    val v = w.ballVel
    val line = if (own) 0.0 else PITCH_L
    val out = if (own) -1 else 1
    val u = (line + out * w.over - prev.x) / (b.x - prev.x)
    val y = prev.y + (b.y - prev.y) * u
    val shot = w.shot
    val keeper = if (own) w.ownKeeper else w.keeper
    w.shot = false
    when (lineOutcome(y, w.postTouch)) {
        LineOutcome.POST -> onPost(w, line, y, speed, events)
        LineOutcome.GOAL ->
            if (keeper != null && !keeper.isOut && abs(keeper.pos.y - y) <= KEEPER_REACH) {
                if (keeper.stops(w, Vec(line, y), speed, events)) return
                w.ball = Vec(keeper.pos.x - out * 1.5, y)
                w.ballVel = Vec(-out * abs(v.x) * SAVE_BOUNCE, v.y * 0.3 + (y - keeper.pos.y) * 2)
                events.add(Event.Save(line, y, speed, own))
            } else {
                goesIn(w, line, y, speed, events)
            }
        LineOutcome.WALL -> {
            w.ball = Vec(2 * line - b.x, b.y)
            w.ballVel = Vec(-v.x * BALL_BOUNCE, v.y)
            val wide = if (!shot || own) null else if (y < GOAL.y) Side.LEFT else Side.RIGHT
            events.add(Event.EndWall(line, y, speed, wide))
            outAtEnd(w, line, y, events)
        }
    }
}

fun moveBall(w: World, dt: Double, events: MutableList<Event>) {
    val v = w.ballVel
    val speed = hypot(v.x, v.y)
    if (speed < STOP_SPEED) {
        w.ballVel = Vec.ZERO
        w.shot = false
        return
    }
    val f = if (w.rolls) 1.0 else max(0.0, speed - decelAt(speed) * dt) / speed
    val slowed = Vec(v.x * f, v.y * f)
    val prev = w.ball
    w.ballVel = slowed
    w.ball = Vec(prev.x + slowed.x * dt, prev.y + slowed.y * dt)
    sideBoards(w, speed, events)
    val b = w.ball
    if (b.x < -w.over && w.goesOut) {
        goalLine(w, prev, speed, own = true, events)
    } else if (b.x < -w.over) {
        w.ball = Vec(-b.x, b.y)
        w.ballVel = Vec(-w.ballVel.x * BALL_BOUNCE, w.ballVel.y)
        events.add(Event.EndWall(0.0, b.y, speed, null))
    } else if (b.x > PITCH_L + w.over && prev.x <= PITCH_L + w.over) {
        goalLine(w, prev, speed, own = false, events)
    }
}
