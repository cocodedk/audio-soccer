package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random
import kotlin.math.sign
import kotlin.math.sin

// PURE game world, from prototype/js/world.js: player and ball physics, possession, keeper, events.
// No Android, no audio.

// The keeper: he stands at KEEPER_X and slides along the goal line. `voyArmed` is false from the moment
// he shouts until the ball has gone away again, so he shouts once per approach. dives: he dives at
// shots, each at a speed drawn from it; without it he stands still for them.
class Keeper(var pos: Vec, var moving: Boolean = false, var voyArmed: Boolean = true, private val dives: Random? = null) {
    private var dive: Double? = null // m/s toward the shot on its way

    internal fun speed(shot: Boolean): Double {
        if (!shot) dive = null
        else if (dive == null) dive = dives?.nextDouble(DIVE_SLOW, DIVE_FAST) ?: 0.0
        return dive ?: KEEPER_SPEED
    }
}

class World(
    var player: Vec,
    var ball: Vec,
    var ballVel: Vec = Vec.ZERO,
    var hasBall: Boolean = false,
    var keeper: Keeper? = null,
) {
    var t = 0.0
    var playerMoving = false
    var playerTouching: Side? = null // the board the player is pressed against, so a bump is heard once
    var shot = false // the ball is a kicked shot, until it is saved, hits a post or the wall, or stops
    var lastTap = Double.NEGATIVE_INFINITY
    var lastTapDir: Vec? = null
    var scored = false
    var speed = PLAYER_SPEED // how fast the player runs (the speed drill raises it)
    var rolls = false // the speed drill's ball: it rolls without slowing, and is taken at any speed
    var reach = DRIBBLE_DIST // a free ball is taken within this distance, and the opponent's
    var rival: Rival? = null // the opponent, in the one-against-one match
    var ownKeeper: Keeper? = null // the keeper of the player's own goal there; without him that end is a wall
    var rest = 0.0 // seconds in which the player, robbed of the ball, cannot take it
}

fun createWorld(player: Vec, ball: Vec, hasBall: Boolean = false, keeper: Boolean = false): World =
    World(player, ball, hasBall = hasBall, keeper = if (keeper) Keeper(Vec(KEEPER_X, GOAL.y)) else null)

fun movePlayer(w: World, dir: Vec, dt: Double, events: MutableList<Event>) {
    val p = w.player
    val r = PLAYER_RADIUS
    val nx = p.x + dir.x * w.speed * dt
    val ny = p.y + dir.y * w.speed * dt
    val x = clamp(nx, r, PITCH_L - r)
    val y = clamp(ny, r, PITCH_W - r)
    val bump = when {
        y != ny -> if (ny < y) Event.Bump(Side.LEFT, x, 0.0) else Event.Bump(Side.RIGHT, x, PITCH_W)
        x != nx -> Event.Bump(Side.END, if (nx < x) 0.0 else PITCH_L, y)
        else -> null
    }
    if (bump != null && bump.side != w.playerTouching) events.add(bump)
    w.playerTouching = bump?.side
    val next = Vec(x, y)
    w.playerMoving = next != p // pressed into a board you stand still, and your footsteps stop
    w.player = next
}

private fun tap(w: World, dir: Vec, events: MutableList<Event>) {
    val p = w.player
    val b = Vec(clamp(p.x + dir.x * TAP_AHEAD, 0.1, PITCH_L - 0.1), clamp(p.y + dir.y * TAP_AHEAD, 0.1, PITCH_W - 0.1))
    w.ball = b
    w.ballVel = Vec(dir.x * TAP_SPEED, dir.y * TAP_SPEED)
    w.lastTap = w.t
    w.lastTapDir = dir
    events.add(Event.Tap(b.x, b.y))
}

// Take a still or slow ball within DRIBBLE_DIST. In possession and within CONTROL_DIST, tap it on
// in the direction you run whenever you catch up with it or turn, so it stays about 1 m ahead. Stop, and
// the ball stops with you, so it is still close enough to take along when you set off another way.
fun updatePossession(w: World, dir: Vec, events: MutableList<Event>) {
    val b = w.ball
    val d = dist(w.player, b)
    if (w.hasBall && d > LOSE_DIST) w.hasBall = false
    if (!w.hasBall) {
        if (w.rest > 0 || d >= w.reach || (!w.rolls && hypot(w.ballVel.x, w.ballVel.y) > TAKE_MAX_SPEED)) return
        w.hasBall = true
        w.rival?.robbed()
        w.shot = false
        events.add(Event.Take(b.x, b.y))
        if (w.playerMoving) tap(w, dir, events) else w.ballVel = Vec.ZERO
        return
    }
    if (!w.playerMoving) {
        w.ballVel = Vec.ZERO
        return
    }
    if (d >= CONTROL_DIST) return
    // A turn taps at once; repeated taps the same way wait TAP_GAP (a ball pinned on a board).
    val last = w.lastTapDir
    val turned = last == null || dir.x * last.x + dir.y * last.y < 0.7
    if (!turned && w.t - w.lastTap < TAP_GAP) return
    if (w.ballVel.x * dir.x + w.ballVel.y * dir.y < w.speed) tap(w, dir, events)
}

// Space never kicks backward: straight up the pitch (+x), or KICK_ANGLE toward the side while Left or
// Right is held (Up and Down are ignored). Aim help acts only when that line already crosses the goal line
// within the mouth +- AIM_MARGIN: it is then corrected to cross no further than AIM_INSIDE_POST inside
// the nearer post. Everywhere else, lining up with the goal is the player's job. Any ball you have
// (within LOSE_DIST) can be kicked.
fun kickDir(b: Vec, dir: Vec): Vec {
    val a = sign(dir.y) * KICK_ANGLE
    var dx = cos(a)
    var dy = sin(a)
    val run = PITCH_L - b.x
    val yc = crossingY(b.x, b.y, a)
    if (run > 0.2 && aimedIn(yc)) {
        dx = run
        dy = clamp(yc, POST_LEFT + AIM_INSIDE_POST, POST_RIGHT - AIM_INSIDE_POST) - b.y
    }
    val len = hypot(dx, dy)
    return Vec(dx / len, dy / len)
}

fun kick(w: World, dir: Vec, events: MutableList<Event>): Boolean {
    if (!w.hasBall) {
        events.add(Event.NoKick)
        return false
    }
    val d = kickDir(w.ball, dir)
    w.ballVel = Vec(d.x * KICK_SPEED, d.y * KICK_SPEED)
    w.shot = true
    w.hasBall = false
    events.add(Event.Kick(w.ball.x, w.ball.y))
    return true
}

// The keeper follows the ball's y (inside the band in front of the goal) at KEEPER_SPEED while the
// player dribbles, and at his dive speed from the moment a shot is kicked until the ball is saved, hits a
// post or stops. He still shouts voy as a shot comes in. (The keeper of the player's own goal does not shout.)
private fun follow(w: World, k: Keeper, dt: Double) {
    val atHim = w.shot && w.ballVel.x * (k.pos.x - PITCH_L / 2) > 0 // toward his end, not the other
    val most = k.speed(atHim) * dt
    val move = clamp(clamp(w.ball.y, KEEPER_MIN_Y, KEEPER_MAX_Y) - k.pos.y, -most, most)
    k.pos = Vec(k.pos.x, k.pos.y + move)
    k.moving = abs(move) > 1e-6
}

fun moveKeeper(w: World, dt: Double, events: MutableList<Event>) {
    w.ownKeeper?.let { follow(w, it, dt) }
    val k = w.keeper ?: return
    follow(w, k, dt)
    val dg = dist(w.ball, GOAL)
    if (k.voyArmed && dg < VOY_DIST) {
        k.voyArmed = false
        events.add(Event.Voy(k.pos.x, k.pos.y))
    } else if (!k.voyArmed && dg > VOY_REARM) {
        k.voyArmed = true
    }
}

// One simulation step: `dir` is the unit direction the player runs in (none when standing), `kick`
// whether Space is pressed. Returns the events that happened, in order.
fun step(w: World, dt: Double, dir: Vec = Vec.ZERO, kick: Boolean = false): List<Event> {
    val events = mutableListOf<Event>()
    if (w.scored) return events
    w.t += dt
    w.rest = max(0.0, w.rest - dt)
    val ballAhead = w.ball.x >= w.player.x
    movePlayer(w, dir, dt, events)
    if (kick) kick(w, dir, events)
    updatePossession(w, dir, events)
    w.rival?.move(w, dt, events)
    moveKeeper(w, dt, events)
    if (w.rival?.hasBall != true) moveBall(w, dt, events)
    if (w.rolls && ballAhead && w.ball.x < w.player.x) events.add(Event.Past(w.ball.x, w.ball.y)) // the drill's beep
    return events
}
