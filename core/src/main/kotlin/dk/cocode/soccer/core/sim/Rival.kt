package dk.cocode.soccer.core.sim

import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

// The opponent of the one-against-one match (#111). He runs to the ball, takes it, runs at the player's goal and shoots. He is a
// little slower than the player, and slower still with the ball, so he can be caught. With a teammate (#129) the nearer of the two
// goes for the ball and the other waits for a pass, which the one with the ball gives half the time when he is pressed. In the full
// match (#152) the nearest goes for the ball, the others keep to their places, and a pass goes to the one with the most room.

private const val RIVAL_SHOT_X = 6.0 // m from the player's goal line: where he shoots
private const val STAND_OFF = 1.5 // s: who loses the ball, or misses it, cannot take it for this long
private const val PRESSED_SHOT_X = 16.0 // m from the player's goal line: where he shoots in the full match when one of them is close
private const val IN_FRONT = 4.0 // m
private const val PASSES = 0.5 // how often he is ready to pass, drawn each time he gets the ball
private const val TEAM_PASSES = 0.7 // and in the full match
private const val FREE_SHOT_X = 32.0 // m from the player's goal line: this near he may shoot a free kick at the goal
private const val FREE_SHOTS = 0.6 // how often he does
private const val AFTER_SHOT = 1.0 // s he stands after a shot

// The place nearest to p on the run of an opponent who starts with the ball, at a corner: straight at the goal, to where he shoots (#173).
internal fun nearestOnRun(ball: Vec, p: Vec): Vec {
    val way = toward(ball, OWN_GOAL)
    return nearestOn(p, ball, way, (RIVAL_SHOT_X - ball.x) / way.x)
}

// home: his place in the team, in the full match. rest: the seconds he still stands. voyArmed: as the keeper's, he shouts once each time he comes close.
// takes: what play goes on with, when he is the one who has the ball there: a throw-in he throws to one of his side, a free kick he may shoot at once.
class Rival(var pos: Vec, internal val rand: Random, var hasBall: Boolean = false, internal val home: Place? = null, private var takes: Restart? = null) {
    var moving = false
    internal var strength = Strength.MEDIUM
    private var rest = 0.0
    private var voyArmed = true
    private val throws get() = takes == Restart.THROW_IN
    private val passOften = if (home == null) PASSES else TEAM_PASSES
    private val pressedShotX = if (home == null) RIVAL_SHOT_X else PRESSED_SHOT_X
    private var passes: Boolean? = null // drawn when he first runs with the ball

    // The player took the ball from him.
    internal fun robbed() {
        if (hasBall) rest = STAND_OFF
        hasBall = false
    }

    internal fun move(w: World, dt: Double, events: MutableList<Event>) {
        rest = max(0.0, rest - dt)
        moving = rest == 0.0
        if (!moving) return
        val mine = wayTo(w)
        when {
            w.keeperHolds -> goTo(place(w, Vec(PITCH_L / 2, pos.y)), dt)
            hasBall -> attack(w, dt, events)
            w.rivals.any { it !== this && (it.hasBall || it.wayTo(w) < mine) } -> wait(w, dt)
            else -> chase(w, dt, events)
        }
    }

    // How far he is from the ball. In the full match one who stands does not count, and with the ball the player's it is measured to
    // its next metres, so that somebody who is not yet passed goes for it.
    private fun wayTo(w: World): Double = when {
        home == null -> dist(pos, w.ball)
        rest > 0 -> Double.MAX_VALUE
        else -> dist(pos, if (w.hasBall) Vec(clamp(pos.x, w.ball.x, w.ball.x + IN_FRONT), w.ball.y) else w.ball)
    }

    private fun run(way: Vec, speed: Double, dt: Double) {
        pos = pos.along(way, speed * dt)
    }

    private fun place(w: World, otherwise: Vec) = home?.let { w.runTo(it, ours = false) } ?: otherwise

    private fun wait(w: World, dt: Double) {
        if (w.flying) moving = false else goTo(place(w, waitingAt(w.ball, RIVAL_SHOT_X)), dt)
    }

    private fun goTo(to: Vec, dt: Double) {
        moving = dist(pos, to) > strength.speed * dt
        if (moving) run(toward(pos, to), strength.speed, dt)
    }

    private fun chase(w: World, dt: Double, events: MutableList<Event>) {
        val d = dist(pos, w.ball)
        if (d < DRIBBLE_DIST && hypot(w.ballVel.x, w.ballVel.y) <= TAKE_MAX_SPEED) return challenge(w, events)
        run(toward(pos, w.ball), strength.speed, dt)
        val close = w.hasBall && d < VOY_DIST
        if (close && voyArmed) events.add(Event.Voy(pos.x, pos.y))
        if (close || d > VOY_REARM) voyArmed = !close
    }

    private fun challenge(w: World, events: MutableList<Event>) {
        if (w.oursHaveBall) {
            if (rand.nextDouble() >= strength.tackles * (w.control?.tackles ?: Tackles.MEDIUM).theirs) {
                rest = STAND_OFF
                return mayFoul(w, rand, events)
            }
            if (w.hasBall) w.rest = STAND_OFF else w.mates.forEach { it.robbed() }
        }
        if (w.isOffside(this, events)) return
        w.hasBall = false
        w.shot = false
        hasBall = true
        passes = null
        events.add(Event.RivalTake(w.ball.x, w.ball.y))
    }

    private fun attack(w: World, dt: Double, events: MutableList<Event>) {
        if (pos.x <= RIVAL_SHOT_X) return shoot(w, events)
        val foes = w.mates.map { it.pos } + w.player
        if (throws) return kick(w, passed(w.ball, receiver(w, foes)), shot = false, events)
        if (shootsAtOnce(w.ball)) return kick(w, kicked(w.setShot(OWN_GOAL, if (rand.nextBoolean()) 1.0 else -1.0), STRONGEST), shot = true, events)
        val pressed = w.rivals.size > 1 && foes.any { dist(it, pos) < CROWDED }
        if (pressed && pos.x < pressedShotX) return shoot(w, events)
        if (pressed && (passes ?: (rand.nextDouble() < passOften).also { passes = it })) return kick(w, passed(w.ball, receiver(w, foes)), shot = false, events)
        val way = toward(pos, OWN_GOAL)
        run(way, strength.dribble, dt)
        w.carry(pos, way, strength.dribble)
    }

    // At a free kick near enough to the goal he shoots from there, or runs on with it as with any other ball (the tester, #252).
    private fun shootsAtOnce(ball: Vec): Boolean {
        val free = takes == Restart.FREE_KICK
        takes = null
        return free && ball.x <= FREE_SHOT_X && rand.nextDouble() < FREE_SHOTS
    }

    private fun receiver(w: World, foes: List<Vec>): Vec {
        val others = w.rivals.filter { it !== this }.map { it.pos }.let { if (throws) it.inThrow(w.ball) else it }
        return others.filter { it.x < pos.x + BACK_PASS }.ifEmpty { others }.maxBy { roomAt(it, foes) }
    }

    private fun shoot(w: World, events: MutableList<Event>) {
        kick(w, shotAt(w.ball, 0.0, rand), shot = true, events)
    }

    private fun kick(w: World, vel: Vec, shot: Boolean, events: MutableList<Event>) {
        w.markOffside(byOurs = false)
        w.ballVel = vel
        w.shot = shot
        hasBall = false
        rest = AFTER_SHOT
        events.add(Event.RivalKick(w.ball.x, w.ball.y, pass = !shot, thrown = throws))
        takes = null
    }
}
