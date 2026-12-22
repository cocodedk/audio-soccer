package dk.cocode.soccer.core.cues

import dk.cocode.soccer.core.game.DRILL_STAGES
import dk.cocode.soccer.core.game.drillLevel
import dk.cocode.soccer.core.game.setupRound
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.DT
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.ballWorld
import dk.cocode.soccer.core.sim.step
import dk.cocode.soccer.core.speech.Line
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

private const val MAX_STEPS = 1200 // 10 s: before the slowest ball is at the goal

// The guidance toward the ball on the phone's speaker (#100): the side again and again until lined up, then one word.
class LineUpCallTest {
    private val h = SpeechHarness(headphones = false)

    // The player at y, for a frame.
    private fun World.at(x: Double, y: Double) {
        player = Vec(x, y)
        h.cues.update(this)
    }

    @Test
    fun theSideRepeatsWithoutAGapUntilLinedUpThenAheadCutsItOffAndIsSaidOnce() {
        for (rolls in listOf(false, true)) {
            h.spoken.clear()
            val w = ballWorld(Vec(20.0, 5.0)).also { it.rolls = rolls }
            h.cues.reset(w)
            w.at(10.0, 10.0)
            w.at(10.0, 9.0)
            assertEquals(listOf("left"), h.spoken, "one at a time")
            h.finish()
            w.at(10.0, 8.0)
            assertEquals(listOf("left", "left"), h.spoken, "again as soon as it ends")
            w.at(10.0, 5.2) // still being said
            assertEquals(listOf("left", "left", "ahead"), h.spoken)
            h.finish()
            w.at(12.0, 5.2)
            assertEquals(3, h.spoken.size, "ahead comes once")
            w.at(12.0, 2.0)
            assertEquals("right", h.spoken.last(), "off the line on the other side")
            h.finishAll()
        }
    }

    @Test
    fun aBallBehindToTheSideIsASideUntilLinedUpThenBehindOnce() {
        val w = ballWorld(Vec(5.0, 14.0))
        w.player = Vec(12.0, 10.0)
        h.cues.reset(w)
        w.at(12.0, 10.0)
        w.at(12.0, 13.8)
        h.finish()
        w.at(11.0, 13.8)
        assertEquals(listOf("right", "behind"), h.spoken)
    }

    @Test
    fun aBallThatPassesToTheSideIsStillLinedUpWithAndOneThatPassesInLineIsNotCalledBehindTwice() {
        val w = ballWorld(Vec(10.5, 11.0))
        h.cues.reset(w)
        w.at(12.0, 10.0)
        h.finish()
        w.at(12.0, 10.9)
        h.finish()
        w.at(12.0, 10.9)
        assertEquals(listOf("Ball behind you", "right", "behind"), h.spoken)
        h.spoken.clear()
        h.t += 5000
        val inLine = ballWorld(Vec(10.5, 10.0))
        h.cues.reset(inLine)
        inLine.at(12.0, 10.0)
        h.finishAll()
        inLine.at(12.0, 10.0)
        assertEquals(listOf("Ball behind you"), h.spoken)
    }

    @Test
    fun aSideStillWaitingWhenThePlayerIsLinedUpAgainIsNotSaid() {
        val w = ballWorld(Vec(20.0, 10.0))
        h.cues.reset(w)
        w.at(10.0, 10.0)
        h.finish()
        h.queue.say(Line("12 metres")) // the answer to where
        w.at(10.0, 13.0)
        w.at(10.0, 10.0)
        h.finishAll()
        assertEquals(listOf("ahead", "12 metres", "ahead"), h.spoken)
    }

    @Test
    fun aBoardCallCutsOffTheRepeatWhichWaitsForItAndGoesOn() {
        val w = ballWorld(Vec(20.0, 10.0))
        w.player = Vec(10.0, 3.0)
        h.cues.reset(w)
        w.at(10.0, 3.0)
        w.at(10.0, 1.2)
        w.at(10.0, 1.2)
        assertEquals(listOf("right", "left board"), h.spoken)
        h.finish()
        assertEquals(listOf("right", "left board", "right"), h.spoken)
    }

    // A player who runs the way each word says, the moment it changes, at twice the ball's speed (#99).
    @Test
    fun obeyingTheWordsStopsTheBallInEveryStage() {
        for (stage in 1..DRILL_STAGES) for (seed in 1..100) {
            val w = setupRound(drillLevel(stage), Random(seed)).toWorld()
            var word: SideWord? = null
            for (i in 1..MAX_STEPS) {
                if (w.hasBall) break
                word = lineUpWord(w.player, w.ball, word)
                step(w, DT, dirOf.getValue(word))
            }
            assertTrue(w.hasBall && w.ball.x > 0, "stage $stage, seed $seed")
        }
    }
}
