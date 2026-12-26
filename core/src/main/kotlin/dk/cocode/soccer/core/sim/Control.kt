package dk.cocode.soccer.core.sim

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
private val SIDEWAYS = listOf(Side.LEFT to Vec(0.0, -1.0), Side.RIGHT to Vec(0.0, 1.0))

// home: the place in the team of the one who the player is now. passing: a pass of theirs is on its way, and its receiver waits for it.
internal class Control(var home: Vec) {
    var passing = false
    private var since = 0.0 // seconds since the last change
    private var quiet = CALLS_AFTER // seconds before a teammate may call

    fun update(w: World, dt: Double, events: MutableList<Event>) {
        since += dt
        val speed = hypot(w.ballVel.x, w.ballVel.y)
        if (w.oursHaveBall || w.rivalsHaveBall || w.keeperHolds || speed < ROLLED_BY) passing = false
        if (w.hasBall) return call(w, dt, events)
        quiet = CALLS_AFTER
        if (w.keeperHolds) return
        val near = w.mates.minBy { dist(it.pos, w.ball) }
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
        home = checkNotNull(mate.home).also { mate.home = home }
        w.rest = 0.0
        w.playerTouching = null
        w.lastTapDir = null
        since = 0.0
        events.add(Event.Change(w.player.x, w.player.y))
    }

    // Where a kick with Left or Right held goes: to the teammate on that side with the most room; null when there is none, or when
    // the kick is a shot at the goal.
    fun receiver(w: World, dir: Vec): Vec? {
        val b = w.ball
        val shot = PITCH_L - b.x <= SHOT_RANGE && aimedIn(crossingY(b.x, b.y, sign(dir.y) * KICK_ANGLE))
        if (dir.y == 0.0 || shot) return null
        return w.mates.map { it.pos }
            .filter { sign(it.y - b.y) == sign(dir.y) && it.x > b.x - BACK_PASS && dist(it, b) in PASS_FROM..PASS_TO }
            .maxByOrNull { room(w, it) }
    }

    private fun room(w: World, at: Vec) = roomAt(at, w.rivals.map { it.pos })

    // "Here, left!" from the one a pass would go to, when nobody is close to him.
    private fun call(w: World, dt: Double, events: MutableList<Event>) {
        quiet -= dt
        if (quiet > 0) return
        quiet = CALLS_LOOK
        val free = SIDEWAYS
            .mapNotNull { (side, dir) -> receiver(w, dir)?.let { side to room(w, it) } }
            .maxByOrNull { (_, room) -> room }
        if (free == null || free.second < CROWDED) return
        quiet = HERE_EVERY
        events.add(Event.Here(free.first))
    }
}
