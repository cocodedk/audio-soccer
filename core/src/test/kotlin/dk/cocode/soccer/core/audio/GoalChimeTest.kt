package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.game.FULL_LEVEL
import dk.cocode.soccer.core.game.MATCH_LEVEL
import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.game.practiceLevel
import dk.cocode.soccer.core.sim.Keeper
import dk.cocode.soccer.core.sim.Rival
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.ballWorld
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The three chimes of the goal (the tester, #206).
class GoalChimeTest {
    private val sink = RecordingSink()
    private val scape = Soundscape(sink)

    private fun chimes() = sink.of(Sound.CHIME).size + sink.of(Sound.CHIME_LEFT).size + sink.of(Sound.CHIME_RIGHT).size

    @Test
    fun eachSideOfTheGoalHasItsOwnChimeAndItComesAtOnceWhenThePlayerCrosses() {
        scape.reset(2)
        val w = ballWorld(Vec(30.5, 5.0), hasBall = true, player = Vec(30.0, 5.0))
        sink.run(scape, w, 1.0)
        assertEquals(1, sink.of(Sound.CHIME_LEFT).size)
        for ((y, sound) in listOf(15.0 to Sound.CHIME, 25.0 to Sound.CHIME_RIGHT)) {
            w.ball = Vec(30.5, y)
            w.player = Vec(30.0, y)
            sink.run(scape, w, 0.02)
            assertEquals(1, sink.of(sound).size, "$sound at once, however long until the next was due")
        }
        assertEquals(3, chimes())
    }

    @Test
    fun inAMatchItSoundsForAFreeBallUntilAnOpponentHasIt() {
        scape.reset(FULL_LEVEL)
        val w = ballWorld(Vec(20.0, 25.0), player = Vec(5.0, 25.0))
        val rival = Rival(Vec(50.0, 5.0), seeded(1)).also { w.rivals = listOf(it) }
        sink.run(scape, w, 1.0)
        assertEquals(1, sink.of(Sound.CHIME_RIGHT).size, "a still ball, far from the goal")
        w.ballVel = Vec(5.0, 0.0)
        w.lastOurs = true
        sink.run(scape, w, 4.0)
        val rolling = chimes()
        assertTrue(rolling >= 2, "rolling from the player's kick")
        w.lastOurs = false
        sink.run(scape, w, 4.0)
        assertEquals(rolling, chimes(), "rolling from an opponent's kick")
        w.ballVel = Vec.ZERO
        rival.hasBall = true
        sink.run(scape, w, 4.0)
        assertEquals(rolling, chimes(), "an opponent has it")
        rival.hasBall = false
        w.keeper = Keeper(Vec(59.0, 15.0)).also { it.goalKick(w) }
        sink.run(scape, w, 4.0)
        assertEquals(rolling, chimes(), "their keeper has it")
        w.keeper = null
        w.scored = true
        for (dribbled in listOf(true, false)) sink.run(scape, w.also { it.hasBall = dribbled }, 4.0)
        assertEquals(rolling, chimes(), "it lies in the net")
        w.scored = false
        w.hasBall = true
        sink.run(scape, w, 0.35)
        assertEquals(rolling + 1, chimes(), "back as soon as the player has it")
    }

    // The tester could not hear it with the ball (#216): it comes at once, and as loud from far away.
    @Test
    fun inThePracticeItSoundsForAFreeBallButNotWhileThePlayerKeepsGoal() {
        scape.reset(practiceLevel(Practice.PENALTIES))
        val w = ballWorld(Vec(20.0, 25.0), player = Vec(5.0, 25.0))
        w.guards = true
        sink.run(scape, w, 4.0)
        assertEquals(0, chimes())
        w.guards = false
        sink.run(scape, w, 1.0)
        assertEquals(1, chimes())
    }

    @Test
    fun whenThePlayerGetsTheBallItComesAtOnceAndAsLoudFromAnywhere() {
        scape.reset(FULL_LEVEL)
        val w = ballWorld(Vec(10.0, 15.0), player = Vec(9.5, 15.0))
        sink.run(scape, w, 1.0)
        assertEquals(1, chimes(), "a free ball: the next is due in a second or more")
        w.hasBall = true
        sink.run(scape, w, 0.05)
        assertEquals(2, chimes(), "the player gets it")
        w.player = Vec(50.0, 15.0)
        sink.run(scape, w, 1.0)
        assertEquals(setOf(CHIME_GAIN), sink.of(Sound.CHIME).map { it.gain }.toSet())
    }

    // Before a kick-off or a throw-in of theirs the player hears where the goal is, and nothing else but the crowd (#149, #216).
    @Test
    fun whilePlayWaitsItSoundsWhenTheBallIsThePlayers() {
        for (theirs in listOf(true, false)) {
            scape.reset(FULL_LEVEL)
            sink.plays.clear()
            val w = ballWorld(Vec(10.0, 15.0), hasBall = theirs, player = Vec(9.5, 15.0))
            w.rivals = listOf(Rival(Vec(10.5, 15.0), seeded(1), hasBall = !theirs))
            repeat(60) { scape.waiting(w, 1.0 / 60) }
            assertEquals(if (theirs) listOf(Sound.CHIME) else emptyList(), sink.plays.map { it.sound })
        }
    }

    @Test
    fun whereGettingTheBallEndsTheRoundItStaysQuiet() {
        scape.reset(1)
        val w = ballWorld(Vec(10.0, 15.0), player = Vec(9.5, 15.0))
        sink.run(scape, w, 0.1)
        w.hasBall = true
        sink.run(scape, w, 0.1)
        assertEquals(0, chimes())
    }

    @Test
    fun onTheWayToTheBallInTheLevelsItStaysQuiet() {
        scape.reset(2)
        sink.run(scape, ballWorld(Vec(20.0, 15.0)), 4.0)
        scape.reset(MATCH_LEVEL)
        assertEquals(0, chimes())
        sink.run(scape, ballWorld(Vec(20.0, 15.0)), 4.0)
        assertTrue(chimes() > 0)
    }
}
