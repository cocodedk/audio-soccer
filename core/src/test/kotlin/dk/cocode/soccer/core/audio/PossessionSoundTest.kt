package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.ballWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The player's own ball (#114): silent as it rolls, a ding when they get it and a lower one when they lose it.
class PossessionSoundTest {
    private val sink = RecordingSink()
    private var choice = BallSound.RATTLE
    private val scape = Soundscape(sink) { choice }.also { it.reset(2) }
    private val w = ballWorld(Vec(11.0, 10.0)).also { it.ballVel = Vec(5.0, 0.0) }

    private fun dings() = sink.plays.map { it.sound }.filter { it == Sound.GOT_BALL || it == Sound.LOST_BALL }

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
    fun gettingAndLosingTheBallDingOnceEach() {
        sink.run(scape, w, 0.1)
        assertEquals(emptyList<Sound>(), dings())
        w.hasBall = true
        sink.run(scape, w, 0.5)
        w.hasBall = false
        sink.run(scape, w, 0.5)
        assertEquals(listOf(Sound.GOT_BALL, Sound.LOST_BALL), dings())
    }

    @Test
    fun aKickAndARoundThatStartsWithTheBallDoNotDing() {
        w.hasBall = true
        sink.run(scape, w, 0.1)
        w.hasBall = false
        sink.run(scape, w, 0.1, events = listOf(Event.Kick(11.0, 10.0)))
        assertEquals(emptyList<Sound>(), dings())
    }
}
