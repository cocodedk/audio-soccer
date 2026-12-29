package dk.cocode.soccer.core.sim

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan
import kotlin.random.Random

// The player's teammate in the two-against-two match (#129). While the player has the ball he runs ahead of it, where a kick with
// Left or Right held reaches him. With the ball he runs at the goal and shoots, or passes to the player when an opponent is close.
// He calls "Here" when a kick to his side would reach him. He goes for a free ball, or the opponents', when he is nearer to it than the player.
// In the full match (#152) he only keeps to his place: there the player is always the one who plays the ball. Called back (#201) he runs to
// defend, and the nearest one at the ball, where the player then is him.

private const val MATE_SPEED = 3.4 // m/s, against PLAYER_SPEED 4
private const val MATE_DRIBBLE = 3.2 // m/s with the ball
private const val MATE_SHOT_X = PITCH_L - 6 // where he shoots
private const val PASS_REACH = 1.2 // m: how near a pass must come for him to stop it, at any speed
private const val BEHIND = 4.0 // m: he does not pass to a player further back than this
private const val AFTER_KICK = 1.0 // s he stands after a kick

// home: his place in the team, in the full match.
class Mate(var pos: Vec, private val rand: Random, internal var home: Place? = null) {
    var hasBall = false
    var moving = false
        private set
    private var rest = 0.0
    private var quiet = 0.0 // seconds before he may call again

    // An opponent or a keeper took the ball from him.
    internal fun robbed() {
        if (hasBall) rest = AFTER_KICK
        hasBall = false
    }

    internal fun move(w: World, dt: Double, events: MutableList<Event>) {
        rest = max(0.0, rest - dt)
        quiet = max(0.0, quiet - dt)
        moving = rest == 0.0
        if (!moving) return
        val place = home
        when {
            place != null -> keep(place, w, checkNotNull(w.control), dt)
            w.keeperHolds -> run(Vec(PITCH_L / 2, pos.y), dt)
            hasBall -> attack(w, dt, events)
            !w.hasBall && canTake(w) -> take(w, events)
            !w.hasBall && dist(pos, w.ball) < dist(w.player, w.ball) -> run(w.ball, dt)
            w.flying -> moving = false
            else -> {
                run(waitingAt(w.ball, MATE_SHOT_X), dt)
                if (w.hasBall) call(w, events)
            }
        }
    }

    private fun keep(place: Place, w: World, control: Control, dt: Double) {
        when {
            control.recalled -> run(if (w.nearestMate() === this) w.ball else guardAt(place, w.ball), dt, PLAYER_SPEED)
            w.flying || control.passing -> moving = false
            else -> run(w.runTo(place, ours = true), dt)
        }
    }

    private fun run(to: Vec, dt: Double, speed: Double = MATE_SPEED) {
        val d = dist(pos, to)
        moving = d > 0.1
        if (moving) pos = pos.along(toward(pos, to), min(d, speed * dt))
    }

    private fun call(w: World, events: MutableList<Event>) {
        val ahead = pos.x - w.ball.x
        val aside = pos.y - w.ball.y
        val open = ahead > CROWDED && abs(abs(aside) - tan(KICK_ANGLE) * ahead) < PASS_REACH
        if (quiet > 0 || !open || marked(w, pos)) return
        quiet = HERE_EVERY
        events.add(Event.Here(if (aside < 0) Side.LEFT else Side.RIGHT))
    }

    private fun marked(w: World, at: Vec) = w.rivals.any { dist(it.pos, at) < CROWDED }

    private fun canTake(w: World): Boolean {
        val passed = w.shot && w.ballVel.x > 0 // kicked up the pitch, by the player
        val slow = hypot(w.ballVel.x, w.ballVel.y) <= TAKE_MAX_SPEED
        return !w.rivalsHaveBall && dist(pos, w.ball) < PASS_REACH && (passed || slow)
    }

    private fun take(w: World, events: MutableList<Event>) {
        hasBall = true
        w.shot = false
        events.add(Event.MateTake(w.ball.x, w.ball.y))
    }

    private fun attack(w: World, dt: Double, events: MutableList<Event>) {
        if (pos.x >= MATE_SHOT_X) return kick(w, shotAt(w.ball, PITCH_L, rand), shot = true, events)
        val free = w.player.x > pos.x - BEHIND && !marked(w, w.player)
        if (free && marked(w, pos)) return kick(w, passed(w.ball, w.player), shot = false, events)
        val way = toward(pos, GOAL)
        pos = pos.along(way, MATE_DRIBBLE * dt)
        w.carry(pos, way, MATE_DRIBBLE)
    }

    private fun kick(w: World, vel: Vec, shot: Boolean, events: MutableList<Event>) {
        w.ballVel = vel
        w.shot = shot
        hasBall = false
        rest = AFTER_KICK
        events.add(Event.MateKick(w.ball.x, w.ball.y, pass = !shot))
    }
}
