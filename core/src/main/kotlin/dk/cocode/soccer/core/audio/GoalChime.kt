package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.beaconEvery
import dk.cocode.soccer.core.game.End
import dk.cocode.soccer.core.game.levelSpec
import dk.cocode.soccer.core.sim.GOAL
import dk.cocode.soccer.core.sim.GoalSide
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.goalSide
import kotlin.math.min

private const val SOON = 0.3 // s: the first chime comes this soon after the goal became the target

// The chime of the goal, which also says where the player is (the tester, #206): in line with it, to the left of it or to the right. It
// sounds while the goal is the target, soft, so the ball stays the clearest sound, and at once when the player gets the ball (#216). The wait shrinks as the player closes in on the goal
// (at once, like the still ball's tick), the chime is shortened so the quick ones do not run into each other, and on another side of the
// goal the new one comes at once.
internal class GoalChime(private val play: (Sound, World, stretch: Double) -> Unit) {
    private var wait = 0.0
    private var last: Sound? = null

    fun reset() {
        wait = 2 * SOON
        last = null
    }

    // gets: the player got the ball just now.
    fun update(w: World, dt: Double, level: Int, gets: Boolean = false) {
        if (!w.goalIsTarget(level)) {
            wait = min(wait, SOON)
            last = null
            return
        }
        val now = chimeOf(goalSide(if (w.hasBall) w.ball.y else w.player.y))
        val every = beaconEvery(dist(w.player, GOAL))
        wait = if (gets || last != null && now != last) 0.0 else min(wait - dt, every)
        last = now
        if (wait > 0) return
        wait = every
        play(now, w, every / CHIME_FULL_BEAT)
    }

    // While the player has the ball, unless getting it ends the round. In the matches also while it lies still or rolls from their own side, until an opponent or the keeper has it.
    private fun World.goalIsTarget(level: Int) =
        !scored && !guards && levelSpec(level).endsOn != End.TAKE && (hasBall || ((levelSpec(level).match || levelSpec(level).duel) && !rivalsHold && (lastOurs || !ballRolls)))
}

// The goal is to the right of a player who is to the left of it.
private fun chimeOf(goal: GoalSide) = when (goal) {
    GoalSide.AHEAD -> Sound.CHIME
    GoalSide.RIGHT -> Sound.CHIME_LEFT
    GoalSide.LEFT -> Sound.CHIME_RIGHT
}
