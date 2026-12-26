package dk.cocode.soccer.core.sim

import kotlin.math.PI

// Pitch geometry and tuning, from prototype/js/constants.js. Pure data, shared by the whole simulation.
// x runs 0..60 toward the goal the player attacks; y runs 0..30 from the player's LEFT to RIGHT (#52: 1.5 times the
// trial's first 40 x 20 pitch and 3 m goal).
// (ARROWS, the trial's key map, is not ported: the app has no keyboard.)
const val PITCH_L = 60.0
const val PITCH_W = 30.0
const val GOAL_WIDTH = 4.5
val GOAL = Vec(PITCH_L, PITCH_W / 2)
val OWN_GOAL = Vec(0.0, PITCH_W / 2) // the player's, in the one-against-one match
const val POST_LEFT = PITCH_W / 2 - GOAL_WIDTH / 2 // y of the left post (player's left, smaller y)
const val POST_RIGHT = PITCH_W / 2 + GOAL_WIDTH / 2 // y of the right post
const val POST_TOLERANCE = 0.25
const val BALL_RADIUS = 0.11 // a real football's (#163): it is over a line when the whole ball is, in the matches with an opponent,
const val POST_TOUCH = BALL_RADIUS + 0.06 // and touches a post, 12 cm thick, when its middle passes this near
const val AIM_INSIDE_POST = 0.4 // aim help moves a shot no further than this far inside the nearer post
const val AIM_MARGIN = 1.0 // aim help only acts when the line crosses the goal line within the mouth +- this
const val KICK_ANGLE = PI * 15 / 180 // Left or Right held while kicking angles the kick this far

const val PLAYER_RADIUS = 0.3
const val PLAYER_SPEED = 4.0 // m/s, normalised on diagonals
const val KICK_SPEED = 14.0 // m/s
const val CONTROL_DIST = 1.5 // with the ball this close you can tap it on and turn with it
const val DRIBBLE_DIST = 0.8 // a free ball is taken within this distance
const val TAKE_MAX_SPEED = 5.0 // a ball faster than this can't be taken
const val TAP_SPEED = 5.0 // speed of a dribble tap
const val TAP_AHEAD = 0.9 // a tap starts the ball this far ahead of the player
const val KICK_GAP = 0.5 // seconds in which a ball the player kicked is out of reach, so it is not kicked twice
const val TAP_GAP = 0.35 // seconds between taps, in step with the footsteps
const val LOSE_DIST = 3.0 // possession is lost beyond this distance
const val FRICTION = 3.5 // m/s^2 of rolling deceleration
const val SLOW_DRAG = 6.0 // extra m/s^2 at a standstill, fading out by SLOW_DRAG_UNTIL,
const val SLOW_DRAG_UNTIL = 6.0 // so a dribbled ball stops near you but a kick still carries
const val STOP_SPEED = 0.05

const val BALL_BOUNCE = 0.7 // restitution off boards and end walls
const val POST_BOUNCE = 0.6
const val SAVE_BOUNCE = 0.4

const val KEEPER_X = PITCH_L - 0.4
const val KEEPER_SPEED = 1.3 // m/s: slow enough that a lateral dribble leaves him behind
const val DIVE_SLOW = 1.0 // m/s: a keeper of the one-against-one match dives at a shot, each time at a speed between these,
const val DIVE_FAST = 3.4 // so that a shot at the corner is sometimes saved
const val KEEPER_MIN_Y = POST_LEFT - 1
const val KEEPER_MAX_Y = POST_RIGHT + 1
const val KEEPER_REACH = 0.65
const val VOY_DIST = 6.0 // the keeper shouts when the ball is this close to goal
const val VOY_REARM = VOY_DIST + 2 // and may shout again once it has been this far away

const val ROUND_CAP = 120.0 // seconds of play after which a round ends as not found / not scored
const val THIRD = PITCH_L / 3
const val BY_BOARD = 3.0 // where-am-I says "by the board" within this distance of a side board
const val BOARD_NEAR = 1.5 // footsteps brush the board within this distance
