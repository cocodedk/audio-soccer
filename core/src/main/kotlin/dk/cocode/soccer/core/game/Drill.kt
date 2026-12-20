package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Vec
import kotlin.random.Random

// The speed drill (#61, the tester's test of how fast blind players can play): a ball rolls from the far end toward the
// player's own goal, a little faster each stage, and the player, always DRILL_LEAD faster than the ball, must reach it
// before it gets there. The values are a first guess for the tester to correct by ear.

internal const val DRILL_STAGES = 5
private const val FIRST_SPEED = 2.0 // m/s of the ball in the first stage
private const val SPEED_STEP = 1.0 // m/s faster at each stage
private const val DRILL_LEAD = 2.0 // m/s the player runs faster than the ball
private const val PLAYER_X = 5.0 // the player starts this far from their own goal line, across the middle
private const val BALL_X = PITCH_L - 5.0 // the ball starts here
private const val BALL_SIDE = 5.0 // at least this far from either board, so it comes from a different side each time

// Stage `stage`, from 1: the player in front of their goal and the ball already rolling toward it, taken at any speed.
internal fun drillSetup(stage: Int, rand: Random): RoundSetup {
    val speed = FIRST_SPEED + SPEED_STEP * (stage - 1)
    return RoundSetup(
        player = Vec(PLAYER_X, PITCH_W / 2),
        ball = Vec(BALL_X, rand.nextDouble(BALL_SIDE, PITCH_W - BALL_SIDE)),
        hasBall = false,
        keeper = false,
        ballVel = Vec(-speed, 0.0),
        speed = speed + DRILL_LEAD,
        rolls = true,
    )
}
