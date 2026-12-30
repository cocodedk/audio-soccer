package dk.cocode.soccer.core.sim

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sign
import kotlin.math.sin

// PURE game world, from prototype/js/world.js: player and ball physics, possession, keeper, events. No Android, no audio.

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
    var rivals = emptyList<Rival>() // the opponents, in the matches with any
    var mates = emptyList<Mate>() // the player's teammates, in two against two and the full match
    internal var control: Control? = null // who the player is, in the full match (#152)
    var ownKeeper: Keeper? = null // the keeper of the player's own goal there; without him that end is a wall
    var lastOurs = true // the player's side had the ball last, not the opponents'
    var cross: Vec? = null // a corner of the player's: where their pass goes, until they kick or lose it
    var taking: Restart? = null // a throw-in (#230), a free kick (#252) or a goal kick (#279) of the player's, with teammates, until they kick or lose it
    val setPiece: Boolean get() = taking != null || cross != null
    internal var offside = emptySet<Any>() // who may not be the first to touch the ball kicked last (Offside.kt)
    internal var offsideExempt = false // nobody is offside from the next kick
    var offPost = false // the ball came back off a post, and is still fast
    var close = emptySet<Any>() // the players a shot is passing now, each of whom it had one chance to hit (Hits.kt)
    internal var lastKick = Double.NEGATIVE_INFINITY // when the player last kicked, on the clock t
    var guards = false // the player keeps goal, in the practice (#281): they stop a ball however fast it is, and nobody changes places with them
    var rest = 0.0 // seconds in which the player, robbed of the ball, cannot take it

    val crowded: Boolean get() = control != null // the full match, with more players than can be heard at once
    val goesOut: Boolean get() = ownKeeper != null // the ball, over a line, in the matches with an opponent; everywhere else it bounces
    internal val over: Double get() = if (goesOut) BALL_RADIUS else 0.0 // m the middle of the ball is past a line when the ball is over it
    internal val postTouch: Double get() = if (goesOut) POST_TOUCH else POST_TOLERANCE // m from the middle of a post where the ball touches it
    val rivalsHaveBall: Boolean get() = rivals.any { it.hasBall }
    internal val rivalsHold: Boolean get() = rivalsHaveBall || keeper?.holds == true
    val mateHasBall: Boolean get() = mates.any { it.hasBall }
    val oursHaveBall: Boolean get() = hasBall || mateHasBall
    internal val oursHold: Boolean get() = oursHaveBall || ownKeeper?.holds == true // nothing to defend
    val keeperHolds: Boolean get() = keeper?.holds == true || ownKeeper?.holds == true // nobody can take it from him

    // The one who goes for the ball when everybody is called back (#201), and who the player becomes near it.
    internal fun nearestMate() = mates.minBy { dist(it.pos, ball) }

    // The ball was kicked and is too fast to take: who waits for a pass stands still for it.
    val flying: Boolean get() = !oursHaveBall && !rivalsHaveBall && hypot(ballVel.x, ballVel.y) > TAKE_MAX_SPEED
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

// The ball is the player's now.
internal fun World.gets(events: MutableList<Event>, tackled: Boolean = false) {
    if (isOffside(this, events)) return
    hasBall = true
    rivals.forEach { it.robbed() }
    shot = false
    events.add(Event.Take(ball.x, ball.y, tackled))
}

// Take a still or slow ball within DRIBBLE_DIST. In possession and within CONTROL_DIST, tap it on
// in the direction you run whenever you catch up with it or turn, so it stays about 1 m ahead. Stop, and
// the ball stops with you, so it is still close enough to take along when you set off another way.
fun updatePossession(w: World, dir: Vec, events: MutableList<Event>) {
    val b = w.ball
    val d = dist(w.player, b)
    if (w.hasBall && d > LOSE_DIST) w.hasBall = false
    if (!w.hasBall) {
        if (w.mateHasBall || w.keeperHolds || w.rest > 0 || d >= w.reach || (!w.rolls && !w.guards && hypot(w.ballVel.x, w.ballVel.y) > TAKE_MAX_SPEED)) return
        w.gets(events)
        if (w.playerMoving) tap(w, dir, events) else w.ballVel = Vec.ZERO
        return
    }
    if (!w.playerMoving) {
        w.ballVel = Vec.ZERO
        return
    }
    if (d >= CONTROL_DIST) return
    // A turn, however small, taps at once, or the ball rolls out of reach the old way (#141); repeated taps the same way wait
    // TAP_GAP (a ball pinned on a board).
    if (dir == w.lastTapDir && w.t - w.lastTap < TAP_GAP) return
    if (w.ballVel.x * dir.x + w.ballVel.y * dir.y < w.speed) tap(w, dir, events)
}

// Space never kicks backward: straight up the pitch (+x), or KICK_ANGLE toward the side while Left or
// Right is held (Up and Down are ignored). Aim help acts only when that line already crosses the goal line
// within the mouth +- AIM_MARGIN: it is then corrected to cross no further than AIM_INSIDE_POST inside
// the nearer post. Everywhere else, lining up with the goal is the player's job. Any ball you have
// (within LOSE_DIST) can be kicked, and one that passes by (passesBy).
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

// In the matches with an opponent a ball too fast to take can be kicked as it passes within reach (the tester, #185), but not the
// one the player just kicked.
private fun World.passesBy() = goesOut && flying && rest == 0.0 && dist(player, ball) < reach && t - lastKick > KICK_GAP

fun kick(w: World, dir: Vec, events: MutableList<Event>, strike: Strike = Strike()): Boolean {
    if (!w.hasBall && !w.passesBy()) {
        events.add(Event.NoKick)
        return false
    }
    val thrown = w.taking == Restart.THROW_IN
    val to = when {
        w.taking == Restart.PENALTY -> null
        thrown || strike.passes && w.taking != null -> w.thrownTo(dir, far = !strike.passes)
        strike.long -> w.cross ?: w.longTo(dir)
        strike.passes -> w.cross ?: w.control?.receiver(w, dir, rollDistance(strike.speed, TAKE_MAX_SPEED))
        else -> null
    }
    val way = if (w.setPiece) w.setShot(GOAL, dir.y) else kickDir(w.ball, dir)
    w.ballVel = to?.let { passed(w.ball, it) } ?: kicked(way, strike.speed).turned(strike.aside, 1.0)
    w.shot = to == null || w.cross != null
    w.lastOurs = true
    w.lastKick = w.t
    w.control?.passing = to != null
    w.markOffside(by = w)
    w.hasBall = false
    w.taking = null
    events.add(Event.Kick(w.ball.x, w.ball.y, thrown))
    return true
}

// One simulation step: `dir` is the unit direction the player runs in (none when standing), `kick`
// how they kick, null when they do not. Returns the events that happened, in order.
fun step(w: World, dt: Double, dir: Vec = Vec.ZERO, kick: Strike? = null): List<Event> {
    val events = mutableListOf<Event>()
    if (w.scored) return events
    w.t += dt
    w.rest = max(0.0, w.rest - dt)
    val ballAhead = w.ball.x >= w.player.x
    if (!w.hasBall) w.endSetPiece()
    if (w.oursHaveBall) w.lastOurs = true else if (w.rivalsHaveBall) w.lastOurs = false
    movePlayer(w, dir, dt, events)
    if (kick != null) kick(w, dir, events, kick)
    updatePossession(w, dir, events)
    tackle(w, events)
    w.control?.update(w, dt, events)
    w.mates.forEach { it.move(w, dt, events) }
    w.rivals.forEach { it.move(w, dt, events) }
    moveKeeper(w, dt, events)
    if (!w.rivalsHaveBall && !w.mateHasBall) {
        moveBall(w, dt, events)
        if (events.none { it is Event.Out }) hitPlayers(w, events)
    }
    if (w.rolls && ballAhead && w.ball.x < w.player.x) events.add(Event.Past(w.ball.x, w.ball.y)) // the drill's beep
    return events
}
