package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign

// Who the player is in the full match (#152). Always the one of their side who plays the ball: a teammate who gets it, or who is
// clearly nearer to it, and the player change places, so the computer never plays the ball for them (the tester does not enjoy
// that). While a kick is on its way nobody changes: a run still held would take the one it goes to off its line.

private const val NEARER = 2.0 // m by which a teammate must be nearer to the ball
private const val STAYS = 1.0 // s from one change to the next, unless a teammate gets the ball
private const val ROLLED_BY = 1.0 // m/s: a pass this slow has reached nobody
private const val PASS_FROM = 4.0 // m: nobody nearer than this is passed to
private const val PASS_TO = 25.0 // and nobody further away
private const val CALLS_AFTER = 1.0 // s with the ball before a teammate calls for it
private const val CALLS_LOOK = 0.2 // and from one look for somebody free to the next
private const val CALLS_GAP = 3.0 // and from one call to the next
private const val CONE = 0.5 // m to the side for each metre: so far off the line is still straight ahead, or back

// home: the place in the team of the one who the player is now. passing: a pass of theirs is on its way, and its receiver waits for it.
// recalled: everybody is called back to defend, until the player's side has the ball (#201).
internal class Control(var home: Place) {
    var passing = false
    var recalled = false
    var tackling = false // the player tackles, until they want no more of it (#225)
    var tackles = Tackles.MEDIUM
    private var since = 0.0 // seconds since the last change
    private var quiet = CALLS_AFTER // seconds before a teammate may call
    private val called = mutableSetOf<Way>() // the calls since the player got the ball: none is said again

    fun update(w: World, dt: Double, events: MutableList<Event>) {
        since += dt
        val speed = hypot(w.ballVel.x, w.ballVel.y)
        if (w.oursHaveBall || w.rivalsHaveBall || w.keeperHolds || speed < ROLLED_BY) passing = false
        if (w.oursHold) recalled = false
        if (w.hasBall) return call(w, dt, events)
        quiet = CALLS_AFTER
        called.clear()
        if (w.keeperHolds || w.guards) return
        val near = w.nearestMate()
        val d = dist(near.pos, w.ball)
        if (!w.rivalsHaveBall && d < w.reach && speed <= TAKE_MAX_SPEED) {
            become(near, w, events)
            w.gets(events)
        } else if (!w.flying && !passing && since >= STAYS && d + NEARER < dist(w.player, w.ball)) {
            become(near, w, events)
        }
    }

    // The player and that teammate change places.
    private fun become(mate: Mate, w: World, events: MutableList<Event>) {
        w.player = mate.pos.also { mate.pos = w.player }
        w.swapOffside(mate)
        home = checkNotNull(mate.home).also { mate.home = home }
        w.rest = 0.0
        w.playerTouching = null
        w.lastTapDir = null
        since = 0.0
        events.add(Event.Change(w.player.x, w.player.y))
    }

    // Where a kick with an arrow held goes: to the teammate that way with the most room; null when there is none, or when the kick
    // is a shot at the goal. range: how far such a shot carries.
    fun receiver(w: World, dir: Vec, range: Double = SHOT_RANGE): Vec? {
        val b = w.ball
        val shot = PITCH_L - b.x <= range && aimedIn(crossingY(b.x, b.y, sign(dir.y) * KICK_ANGLE))
        if (dir == Vec.ZERO || shot) return null
        return w.mates.map { it.pos }
            .filter { isThatWay(it, b, dir) && dist(it, b) in PASS_FROM..PASS_TO }
            .maxByOrNull { w.room(it) }
    }

    private fun isThatWay(at: Vec, ball: Vec, dir: Vec): Boolean {
        if (dir.y != 0.0) return sign(at.y - ball.y) == sign(dir.y) && at.x > ball.x - BACK_PASS
        return abs(at.y - ball.y) < CONE * (at.x - ball.x) * dir.x
    }

    // One word from the one a pass would go to, when nobody is close to them; back only when nobody else is free.
    private fun call(w: World, dt: Double, events: MutableList<Event>) {
        quiet -= dt
        if (quiet > 0) return
        quiet = CALLS_LOOK
        val free = Way.entries.associateWith { way -> receiver(w, way.dir)?.let { w.room(it) } ?: 0.0 }.filterValues { it >= CROWDED }
        val way = (free - Way.BACK).maxByOrNull { it.value }?.key ?: free.keys.firstOrNull() ?: return
        if (!called.add(way)) return
        quiet = CALLS_GAP
        events.add(Event.Call(way))
    }
}
