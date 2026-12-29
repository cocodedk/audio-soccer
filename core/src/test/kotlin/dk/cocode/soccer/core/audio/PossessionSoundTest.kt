package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.distanceGain
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.ballWorld
import dk.cocode.soccer.core.sim.close
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The player's own ball is silent as it rolls (#114), a ding says who has it now, and a kicked one fades as it goes away (#121).
class PossessionSoundTest {
    private val sink = RecordingSink()
    private var choice = BallSound.RATTLE
    private val scape = Soundscape(sink) { BallSounds(choice) }.also { it.reset(2) }
    private val w = rollingBall()

    private fun rollingBall() = ballWorld(Vec(11.0, 10.0)).also { it.ballVel = Vec(5.0, 0.0) }

    private fun dings() = sink.plays.map { it.sound }.filter { it in setOf(Sound.GOT_BALL, Sound.LOST_BALL, Sound.FREE_BALL) }

    @Test
    fun theRattleStopsWhileThePlayerHasTheBall() {
        w.hasBall = true
        sink.run(scape, w, 1.0)
        assertTrue(sink.of(Sound.RATTLE).isEmpty() && sink.of(Sound.TICK).isEmpty())
        w.hasBall = false
        sink.run(scape, w, 0.1)
        assertTrue(sink.of(Sound.RATTLE).isNotEmpty())
    }

    @Test
    fun aSteadyBallEndsAsThePlayerGetsIt() {
        choice = BallSound.WOOD
        sink.run(scape, w, 0.1)
        assertEquals(10, sink.rolls.size)
        w.hasBall = true
        sink.run(scape, w, 0.1)
        assertEquals(10, sink.rolls.size)
        assertEquals(1, sink.rollEnds)
    }

    @Test
    fun eachWhoCanHaveTheBallHasADingPlayedOnceAsItChangesHands() {
        val rival = Rival(Vec(40.0, 20.0), seeded(1))
        w.rivals = listOf(rival)
        w.hasBall = true
        sink.run(scape, w, 0.5)
        assertEquals(emptyList<Sound>(), dings()) // a round that starts with the ball
        w.hasBall = false
        rival.hasBall = true
        sink.run(scape, w, 0.5)
        rival.hasBall = false
        sink.run(scape, w, 0.5)
        w.hasBall = true
        sink.run(scape, w, 0.5)
        assertEquals(listOf(Sound.LOST_BALL, Sound.FREE_BALL, Sound.GOT_BALL), dings())
    }

    // The gain of a ball rolling d metres ahead, a frame after e.
    private fun rolledAt(d: Double, e: Event?): Double {
        choice = BallSound.WOOD
        val w = rollingBall()
        scape.reset(2)
        sink.run(scape, w, 0.01, events = listOfNotNull(e))
        w.ball = Vec(w.player.x + d, w.player.y)
        sink.run(scape, w, 0.01)
        return sink.rolls.last().gain / distanceGain(d)
    }

    @Test
    fun aBallKickedByEitherFadesAsItGoesAwayAndIsNeverSilent() {
        for (kick in listOf(Event.Kick(11.0, 10.0), Event.RivalKick(11.0, 10.0))) {
            close(1.0, rolledAt(4.0, kick))
            close(0.675, rolledAt(17.5, kick))
            close(0.35, rolledAt(40.0, kick))
        }
        close(1.0, rolledAt(40.0, null)) // a ball nobody kicked, as in the drill
    }

    // The tester could not tell a shot from the opponent running with the ball (#142).
    @Test
    fun aKickedBallRollsOnGlassOrOnWoodForWhoChoseGlassUntilSomebodyHasIt() {
        val rival = Rival(Vec(40.0, 20.0), seeded(1))
        w.rivals = listOf(rival)
        for (chosen in BallSound.entries) {
            choice = chosen
            rival.hasBall = true
            sink.run(scape, w, 0.1)
            rival.hasBall = false
            sink.rolls.clear()
            sink.plays.clear()
            sink.run(scape, w, 0.01, events = listOf(Event.RivalKick(11.0, 10.0)))
            sink.run(scape, w, 0.3)
            assertEquals(setOf(if (chosen == BallSound.GLASS) Floor.WOOD else Floor.GLASS), sink.rolls.map { it.floor }.toSet())
            assertTrue(sink.of(Sound.RATTLE).isEmpty())
            rival.hasBall = true
            sink.rolls.clear()
            val ends = sink.rollEnds
            sink.run(scape, w, 0.3)
            assertEquals(if (chosen == BallSound.RATTLE) emptySet() else setOf(chosen.floor), sink.rolls.map { it.floor }.toSet())
            assertEquals(chosen == BallSound.RATTLE, sink.of(Sound.RATTLE).isNotEmpty())
            assertEquals(if (chosen == BallSound.RATTLE) 1 else 0, sink.rollEnds - ends) // a rattle does not end the roll by itself
        }
    }

    @Test
    fun aPauseDoesNotEndTheKickedSoundAndANewRoundDoes() {
        sink.run(scape, w, 0.1, events = listOf(Event.Kick(11.0, 10.0)))
        scape.reset(2)
        sink.rolls.clear()
        sink.run(scape, w, 0.1)
        assertEquals(Floor.GLASS, sink.rolls.last().floor)
        scape.reset(2)
        sink.rolls.clear()
        sink.run(scape, rollingBall(), 0.1)
        assertTrue(sink.rolls.isEmpty() && sink.of(Sound.RATTLE).isNotEmpty())
    }
}
