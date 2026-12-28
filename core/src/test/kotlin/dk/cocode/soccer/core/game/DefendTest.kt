package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Keeper
import dk.cocode.soccer.core.sim.OWN_GOAL
import dk.cocode.soccer.core.sim.Restart
import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.sim.step
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The defend button of the full match (#201): everybody runs back between the ball and their own goal.
class DefendTest {
    private val en = gameStrings(Lang.EN)

    // An opponent has the ball in the middle, already past everybody of the player's side.
    private fun passed(size: Int): World {
        val w = fullSetup(Team.of(size), rivalStarts = false, seeded(1)).toWorld()
        w.hasBall = false
        w.player = Vec(55.0, 15.0)
        w.mates.forEachIndexed { i, m -> m.pos = Vec(50.0, 4.0 + 2 * i) }
        val runner = w.rivals.first()
        runner.pos = Vec(32.0, 15.0)
        runner.hasBall = true
        w.ball = Vec(31.5, 15.0)
        return w
    }

    private fun World.run(seconds: Double) = repeat((seconds * 120).toInt()) { step(this, 1.0 / 120) }

    @Test
    fun everybodyComesBackBehindTheBallSoonerThanOnTheirOwn() {
        for (size in TEAM_SIZES.filter { it > 3 }) {
            val called = passed(size)
            assertEquals(en.allBack, defend(called, held = false, en).text)
            val alone = passed(size)
            called.run(4.0)
            alone.run(4.0)
            fun World.toGoal() = mates.map { dist(it.pos, OWN_GOAL) }.average()
            assertTrue(called.toGoal() < alone.toGoal() - 1, "$size: ${called.toGoal()} ${alone.toGoal()}")
        }
    }

    @Test
    fun theyStandBetweenTheBallAndTheGoalAlsoThoseWhoStayForward() {
        val w = fullSetup(Team(listOf(4, 4, 2), forward = 2), rivalStarts = true, seeded(1)).toWorld()
        w.rivals.forEach { it.pos = Vec(58.0, 1.0); it.hasBall = false }
        w.ball = Vec(25.0, 10.0)
        w.player = Vec(24.0, 10.0)
        w.keeper = null
        w.control!!.recalled = true
        w.rest = 100.0
        repeat(1000) { w.mates.forEach { m -> m.move(w, 1.0 / 120, mutableListOf()) } }
        val nearest = w.mates.minBy { dist(it.pos, w.ball) }
        assertTrue(dist(nearest.pos, w.ball) < 0.2, "the nearest goes for the ball")
        assertTrue((w.mates - nearest).all { it.pos.x in 2.9..18.0 }, "${w.mates.map { it.pos }}")
    }

    @Test
    fun itEndsWhenThePlayersSideHasTheBallOrItIsPressedAgain() {
        val w = passed(5)
        val control = w.control!!
        defend(w, held = false, en)
        assertTrue(control.recalled)
        assertEquals(en.toPlaces, defend(w, held = false, en).text)
        assertFalse(control.recalled)
        defend(w, held = false, en)
        w.rivals.forEach { it.hasBall = false }
        w.hasBall = true
        w.ball = w.player
        step(w, 1.0 / 120)
        assertFalse(control.recalled)
        assertEquals(en.haveBall, defend(w, held = false, en).text)
        assertFalse(control.recalled)
        w.hasBall = false
        w.ball = Vec(1.0, 15.0)
        control.recalled = true
        w.ownKeeper = Keeper(Vec(1.0, 15.0)).also { it.goalKick(w) }
        step(w, 1.0 / 120)
        assertFalse(control.recalled, "their keeper has it")
    }

    @Test
    fun itGoesOnOverARestartOfTheOpponents() {
        for (ours in listOf(true, false)) {
            val w = passed(5)
            defend(w, held = false, en)
            val after = restart(w, Event.Out(Restart.THROW_IN, ours, 30.0, 0.0), seeded(1))
            assertEquals(!ours, after.control!!.recalled)
            assertFalse(restart(passed(5), Event.Out(Restart.THROW_IN, ours, 30.0, 0.0), seeded(1)).control!!.recalled)
        }
        assertEquals(null, restart(teamSetupWorld(), Event.Out(Restart.THROW_IN, false, 30.0, 0.0), seeded(1)).control)
    }

    private fun teamSetupWorld() = setupRound(TEAM_LEVEL, seeded(1)).toWorld()

    @Test
    fun theActionSaysItAndInAnotherMatchThatItIsForTheFullMatch() {
        val h = GameHarness()
        h.game.startLevel(FULL_LEVEL)
        h.world.hasBall = false
        h.game.action(Action.DEFEND)
        assertEquals(en.allBack, h.texts().last())
        h.game.startLevel(TEAM_LEVEL)
        h.game.action(Action.DEFEND)
        assertEquals(en.onlyInFull, h.texts().last())
    }
}
