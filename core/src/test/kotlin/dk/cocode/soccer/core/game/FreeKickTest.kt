package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

// Free kicks (the tester, #252): a moment's wait, the player aims first, and the opponents may shoot at once.
class FreeKickTest {
    private val short = Strike(passes = true)
    private val long = Strike(speed = STRONGEST, passes = false)

    // The player runs up the pitch as a foul is called: on them, or theirs.
    private fun fouled(ours: Boolean) = GameHarness(team = Team.of(5)).also { h ->
        h.game.startLevel(FULL_LEVEL)
        h.tick(0.1, UP)
        val w = h.world
        if (!ours) w.ball = Vec(w.player.x + 2, w.player.y) // within a tackle, not a take
        val foe = Rival(w.ball, if (ours) Draws(0.9, 0.05) else Draws(0.7), hasBall = !ours, home = w.rivals.first().home)
        w.rivals = listOf(foe)
        w.hasBall = ours
        checkNotNull(w.control).tackling = !ours
        h.game.update(0.05, UP)
        assertTrue(h.world !== w && h.world.hasBall == ours, "a free kick")
        assertTrue(h.texts().last().startsWith("Foul. Free kick for ${if (ours) "you" else "your opponent"}."))
    }

    @Test
    fun anArrowStillHeldDoesNotLoseThePlayersFreeKick() {
        val h = fouled(ours = true)
        val w = h.world
        h.tick(3.0, UP)
        assertTrue(h.game.standsStill && w.setPiece && w.hasBall)
        h.game.action(Action.KICK, long)
        assertTrue(h.game.update(0.05, UP).has<Event.Kick>() && !h.game.standsStill)
        assertFalse(w.setPiece)
    }

    @Test
    fun forAMomentNothingStartsPlay() {
        val mine = fouled(ours = true)
        mine.tick(1.0)
        mine.game.action(Action.KICK, long)
        mine.tick(1.0)
        assertTrue(mine.game.standsStill, "a kick pressed too soon does not count later")
        val theirs = fouled(ours = false)
        theirs.tick(1.4, UP)
        assertTrue(theirs.game.standsStill)
        theirs.tick(0.3, UP)
        assertFalse(theirs.game.standsStill)
    }

    private val insidePost = GOAL_WIDTH / 2 - AIM_INSIDE_POST // m from the middle of the goal: where a shot at its side goes

    // A free kick 22 m from the goal line it is taken toward.
    private fun freeKick(ours: Boolean, draw: Double = 0.5, x: Double = if (ours) 38.0 else 22.0): World {
        val before = fullSetup(Team.of(5), false, seeded(1)).toWorld()
        return restart(before, Event.Out(Restart.FREE_KICK, ours, x, 10.0), Always(draw))
    }

    @Test
    fun aLongerPressShootsAtTheMiddleOrAtTheSideOfTheArrow() {
        for ((dir, side) in listOf(Vec.ZERO to 0.0, LEFT to -1.0, RIGHT to 1.0)) {
            val w = freeKick(ours = true) // the middle of the draws: no miss
            assertTrue(step(w, DT, dir, long).has<Event.Kick>() && w.shot)
            assertEquals(GOAL.y + side * insidePost, w.crosses(PITCH_L), 0.05)
        }
        val missed = freeKick(ours = true, draw = 0.99).also { step(it, DT, Vec.ZERO, long) }
        assertTrue(abs(missed.crosses(PITCH_L) - GOAL.y) in 0.5..2.0)
    }

    @Test
    fun aShortPressPassesToTheNearestThatWay() {
        val spots = listOf(Vec(35.0, 5.0), Vec(38.0, 20.0), Vec(50.0, 8.0))
        for ((dir, to) in listOf(Vec.ZERO to 0, RIGHT to 1, UP to 2)) {
            val w = freeKick(ours = true)
            w.rivals.forEach { it.pos = Vec(5.0, 28.0) }
            w.mates.zip(spots).forEach { (mate, at) -> mate.pos = at }
            step(w, DT, dir, short)
            assertFalse(w.shot)
            assertAimed(spots[to], w)
        }
    }

    // The arrows only aim at the player's goal kick too (the tester, #279).
    @Test
    fun aGoalKickIsAimedAsAFreeKickIs() {
        fun goalKick() = restart(fullSetup(Team.of(5), false, seeded(1)).toWorld(), Event.Out(Restart.GOAL_KICK, true, 0.0, 3.0), Always(0.5))
        val shot = goalKick()
        assertTrue(shot.setPiece)
        assertTrue(step(shot, DT, RIGHT, long).has<Event.Kick>() && shot.shot && !shot.setPiece)
        assertEquals(GOAL.y + insidePost, shot.crosses(PITCH_L), 0.05)
        val pass = goalKick()
        pass.mates.zip(listOf(Vec(20.0, 5.0), Vec(16.0, 16.0), Vec(22.0, 20.0))).forEach { (mate, at) -> mate.pos = at }
        pass.rivals.forEach { it.pos = Vec(50.0, 28.0) }
        step(pass, DT, LEFT, short)
        assertAimed(Vec(20.0, 5.0), pass)
    }

    @Test
    fun anOpponentShootsHardAtOnceOrRunsOnWithIt() {
        for (x in listOf(15.0, 48.0)) { // however far away (#278)
            val shoots = freeKick(ours = false, draw = 0.499, x = x)
            val shot = step(shoots, DT).ofType<Event.RivalKick>().single()
            assertTrue(!shot.pass && !shot.thrown && shoots.shot)
            assertTrue(dist(Vec.ZERO, shoots.ballVel) > 21 && abs(abs(shoots.crosses(0.0) - OWN_GOAL.y) - insidePost) < 0.1)
            val runs = freeKick(ours = false, draw = 0.5, x = x)
            assertFalse(run(runs, 0.3).has<Event.RivalKick>())
            assertTrue(runs.rivalsHaveBall)
        }
    }
}
