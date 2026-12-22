package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.POST_LEFT
import dk.cocode.soccer.core.sim.POST_RIGHT
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.dist
import kotlin.math.pow
import kotlin.random.Random

// The speed drill (#61, #66), the tester's test of how fast blind players can play: in each stage a ball rolls from the
// far end toward the player's goal, and the player, always DRILL_LEAD times as fast as the ball, stops it before it gets there.
// Each stage is a one-round level of its own, open from the start and played as often as the player likes (the tester's
// wish, 2026-12-20). The values follow his answers: ten stages, each about 10% faster, a ball that may come at an angle.

const val DRILL_STAGES = 10
private const val FIRST_SPEED = 3.0 // m/s of the ball in stage 1
private const val SPEED_GROWTH = 1.1 // each stage is this much faster
private const val DRILL_LEAD = 2.0 // the player runs this many times as fast as the ball (the tester, #99)
private const val DRILL_REACH = 1.2 // m: a football-sized reach, wider than the levels' DRIBBLE_DIST (the tester, #66)
private const val PLAYER_X = 5.0 // the player starts this far from their own goal line, across the middle
private const val BALL_X = PITCH_L - 5.0 // the ball starts here
private const val BALL_SIDE = 5.0 // at least this far from either board, so it comes from a different side each time

// A stage: the player in front of their goal and the ball rolling from the far end toward a point in the player's goal.
internal fun drillSetup(stage: Int, rand: Random): RoundSetup {
    val speed = FIRST_SPEED * SPEED_GROWTH.pow(stage - 1)
    val ball = Vec(BALL_X, rand.nextDouble(BALL_SIDE, PITCH_W - BALL_SIDE))
    val aim = Vec(0.0, rand.nextDouble(POST_LEFT, POST_RIGHT))
    val len = dist(ball, aim)
    return RoundSetup(
        player = Vec(PLAYER_X, PITCH_W / 2),
        ball = ball,
        hasBall = false,
        keeper = false,
        ballVel = Vec((aim.x - ball.x) / len * speed, (aim.y - ball.y) / len * speed),
        speed = speed * DRILL_LEAD,
        rolls = true,
        reach = DRILL_REACH,
    )
}
