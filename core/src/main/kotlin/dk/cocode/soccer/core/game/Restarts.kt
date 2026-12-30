package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.MIDDLE
import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Place
import dk.cocode.soccer.core.sim.Restart
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.along
import dk.cocode.soccer.core.sim.clamp
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.nearestOnRun
import dk.cocode.soccer.core.sim.placeAt
import dk.cocode.soccer.core.sim.toward
import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.blockText
import dk.cocode.soccer.core.text.guideText
import kotlin.random.Random

// Play after the ball went out, in the matches with an opponent (#138): one of the side whose ball it is has it there, at a goal
// kick of the opponents' their keeper (#143), at one of the player's the player (#215), everybody else is some way off, in the full match at
// their place in the team, and as after a goal nothing moves before the player does.

internal const val STAND_BACK = 6.0 // m: nobody else is nearer to the ball
private const val THROW_IN_EDGE = 1.0 // m from the side line
private const val THROW_IN_END = 10.0 // m: a throw-in is taken no nearer to an end than this
private const val CORNER_X = 9.0 // m from the end line and from the side line: near enough for a cross, far enough to run
private const val CORNER_Y = 2.0
private const val GOAL_KICK_X = 6.0 // m from the end line
private const val PENALTY_X = 11.0 // and this too: a penalty is only practised (#281)
private const val FREE_KICK_X = PENALTY_X // a free kick is taken no nearer to an end line than a penalty
private const val CROSS_X = PITCH_L - 7 // where the teammate waits for a corner, in front of the goal

private fun spot(e: Event.Out): Vec {
    val left = e.y < PITCH_W / 2
    fun fromSide(m: Double) = if (left) m else PITCH_W - m
    fun fromEnd(m: Double) = if (e.x < PITCH_L / 2) m else PITCH_L - m
    return when (e.restart) {
        Restart.THROW_IN -> Vec(clamp(e.x, THROW_IN_END, PITCH_L - THROW_IN_END), fromSide(THROW_IN_EDGE))
        Restart.CORNER -> Vec(fromEnd(CORNER_X), fromSide(CORNER_Y))
        Restart.GOAL_KICK -> Vec(fromEnd(GOAL_KICK_X), PITCH_W / 2)
        Restart.PENALTY -> Vec(fromEnd(PENALTY_X), PITCH_W / 2)
        Restart.FREE_KICK -> Vec(clamp(e.x, FREE_KICK_X, PITCH_L - FREE_KICK_X), clamp(e.y, THROW_IN_EDGE, PITCH_W - THROW_IN_EDGE))
    }
}

private fun Vec.clearOf(ball: Vec): Vec = if (dist(this, ball) >= STAND_BACK) this else ball.along(toward(ball, MIDDLE), STAND_BACK)

// Where one stands as play goes on: in the full match at their place in the team (#198), else where they were. Too near to the ball they
// stand back toward the middle; in the full match the way their place is, and those a little further off make room, so that no two stand on
// one spot.
private class Stand(was: Vec, val home: Place?, private val ball: Vec) {
    val at = home?.let { placeAt(it, ball) } ?: was
    val clear: Vec
        get() {
            val d = dist(at, ball)
            val itsWay = home?.let { if (d >= 2 * STAND_BACK) at else ball.along(toward(ball, at), STAND_BACK + d / 2) }
            return itsWay?.takeIf { it != ball && it.x in 0.0..PITCH_L && it.y in 0.0..PITCH_W } ?: at.clearOf(ball)
        }
}

// In the full match the player becomes the one of their side who is needed: at the ball, where their keeper kicks it to, or in the way of an
// opponent who starts with it.
private fun List<Stand>.needed(e: Event.Out, ball: Vec): Stand = minBy {
    val to = if (e.ours) ball else if (e.restart == Restart.GOAL_KICK) MIDDLE else nearestOnRun(ball, it.at)
    dist(it.at, to)
}

internal fun restart(w: World, e: Event.Out, rand: Random): World {
    val ball = spot(e)
    val byKeeper = e.restart == Restart.GOAL_KICK && !e.ours
    val theirs = w.rivals.map { Stand(it.pos, it.home, ball) }
    val taker = if (e.ours || byKeeper) null else theirs.minBy { dist(it.at, ball) }
    val rivals = theirs.map {
        val isTaker = it === taker
        Rival(if (isTaker) Vec(ball.x + FEET, ball.y) else it.clear, rand, hasBall = isTaker, home = it.home, takes = e.restart.takeIf { isTaker && theirs.size > 1 })
    }
    val was = Stand(w.player, w.control?.home, ball)
    val ours = w.mates.map { Stand(it.pos, it.home, ball) } + was
    val me = if (w.control == null) was else ours.needed(e, ball)
    val others = ours - me
    val cross = Vec(CROSS_X, PITCH_W / 2).takeIf { others.isNotEmpty() && e.ours && e.restart == Restart.CORNER }
    val crosser = cross?.let { c -> others.minBy { dist(it.at, c) } }
    val mates = others.map { Mate(cross?.takeIf { _ -> it === crosser } ?: it.clear, rand, it.home) }
    val player = if (e.ours) Vec(ball.x - FEET, ball.y) else me.clear
    return RoundSetup(player, ball, hasBall = e.ours, keeper = false, reach = w.reach, rivals = rivals, mates = mates, home = me.home).toWorld().also {
        it.cross = cross
        it.offsideExempt = e.restart != Restart.FREE_KICK && !byKeeper // a keeper's kick marks nobody anyway
        it.taking = e.restart.takeIf { r -> e.ours && r != Restart.CORNER && mates.isNotEmpty() }
        it.control?.recalled = !e.ours && w.control?.recalled == true
        if (byKeeper) checkNotNull(it.keeper).goalKick(it)
    }
}

// Whose ball it is, then the score and the time left, since the game stands still until the player's move (the tester, #149).
// w is the world play goes on in. A corner ends with where to go: the way to the
// goal when the player shoots from it (#165), the way to block the shot when it is the opponent's (#173).
internal fun outText(standing: String, e: Event.Out, w: World, s: GameStrings): String {
    val crosses = w.cross != null
    val guide = when {
        e.restart != Restart.CORNER || crosses -> null
        e.ours -> s.whereGuide(guideText(w.player, s, w.ball))
        else -> blockText(w, s)
    }
    return listOfNotNull(outLine(e, crosses, s), standing, guide).joinToString(" ")
}

internal fun outLine(e: Event.Out, crosses: Boolean, s: GameStrings): String {
    val side = if (e.y < PITCH_W / 2) s.dirLeft else s.dirRight
    return when (e.restart) {
        Restart.THROW_IN -> s.throwIn(e.ours, side)
        Restart.CORNER -> (if (e.ownKeeper) "${s.ownKeeperOut} " else "") + s.corner(e.ours, side) + if (crosses) " ${s.crossHint}" else ""
        Restart.GOAL_KICK -> s.goalKick(e.ours)
        Restart.FREE_KICK, Restart.PENALTY -> if (e.offside) s.offside(e.ours) else s.freeKick(e.ours)
    }
}
