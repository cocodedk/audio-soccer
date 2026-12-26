package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.PITCH_L
import dk.cocode.soccer.core.sim.PITCH_W
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The soft note near a line (#159) and the ding as the player and an opponent pass each other (#160).
class SurroundingsTest {
    private val sink = RecordingSink()
    private val scape = Soundscape(sink).also { it.reset(1) }

    // The player with the ball at a place, the opponent far away.
    private fun match(at: Vec) = duelSetup(rivalStarts = false, seeded(1)).toWorld().also {
        it.player = at
        it.ball = at
        it.hasBall = true
        it.rivals.single().pos = Vec(30.0, 15.0)
    }

    private fun notes(w: World, secs: Double = 2.0): List<RecordingSink.Played> {
        sink.plays.clear()
        scape.reset(1)
        sink.run(scape, w, secs)
        return sink.of(Sound.EDGE)
    }

    @Test
    fun theNoteRepeatsNearEachLineQuickerTheNearer() {
        for (at in listOf(Vec(30.0, 2.0), Vec(30.0, PITCH_W - 2), Vec(2.0, 15.0), Vec(PITCH_L - 2, 5.0))) assertEvery(0.26, notes(match(at)).map { it.t })
        assertEvery(0.1, notes(match(Vec(30.0, 0.0))).map { it.t })
        assertTrue(notes(match(Vec(30.0, 5.1))).isEmpty())
        assertTrue(notes(match(Vec(PITCH_L - 1, 15.0))).isEmpty(), "in front of the goal it is a chance, not the edge")
    }

    @Test
    fun itComesFromTheSideOfTheLine() {
        assertTrue(notes(match(Vec(30.0, 1.0))).all { it.pan < 0 })
        assertTrue(notes(match(Vec(30.0, PITCH_W - 1))).all { it.pan > 0 })
    }

    @Test
    fun onlyABallThatWouldBeTheOpponentsIsHeard() {
        val at = Vec(30.0, 1.0)
        fun quiet(change: World.() -> Unit) = notes(match(at).apply(change)).isEmpty()
        assertTrue(!quiet { hasBall = false }, "the player's own, rolling free")
        assertTrue(quiet { hasBall = false; lastOurs = false })
        assertTrue(quiet { hasBall = false; ballVel = Vec(14.0, 0.0) }, "a kick")
        assertTrue(quiet { hasBall = false; mates = listOf(Mate(at, seeded(1)).also { it.hasBall = true }) })
        assertTrue(quiet { hasBall = false; checkNotNull(keeper).goalKick(this) }, "a keeper has it")
        assertTrue(quiet { ownKeeper = null }, "a level with boards")
    }

    private fun dings(vararg ahead: Double, aside: Double = 1.0): Int {
        val w = match(Vec(30.0, 15.0))
        sink.plays.clear()
        scape.reset(1)
        for (x in ahead) {
            w.rivals.single().pos = Vec(30.0 + x, 15.0 + aside)
            sink.run(scape, w, 0.05)
        }
        return sink.of(Sound.PASSED).size
    }

    @Test
    fun aDingComesAsOneOfThemPassesTheOther() {
        assertEquals(1, dings(2.0, 0.3, -0.3, -1.0, -3.0), "the player passes him")
        assertEquals(1, dings(-2.0, 0.3, 1.0), "he passes the player")
        assertEquals(2, dings(-2.0, 1.0, -1.0))
        assertEquals(0, dings(2.0, 0.3, -0.3, 0.3, 2.0), "side by side is not past")
        assertEquals(0, dings(2.0, -2.0, aside = 4.5), "too far to the side")
    }

    @Test
    fun aPauseInTheMiddleOfAPassDoesNotLoseTheDing() {
        val w = match(Vec(30.0, 15.0))
        val rival = w.rivals.single()
        for (x in listOf(2.0, 0.3, -1.0)) {
            rival.pos = Vec(30.0 + x, 15.0)
            sink.run(scape, w, 0.05)
            scape.reset(1) // as Round.resume does
        }
        assertEquals(1, sink.of(Sound.PASSED).size)
    }
}
