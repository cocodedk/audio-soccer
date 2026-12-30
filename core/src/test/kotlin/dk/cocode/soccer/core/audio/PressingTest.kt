package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.fullSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The sound of an opponent who comes near and into line with the player who has the ball (#193), and the lower one of who comes near behind them (#276).
class PressingTest {
    private val sink = RecordingSink()
    private val scape = Soundscape(sink).also { it.reset(1) }

    private fun World.placed() = also { w ->
        w.player = Vec(30.0, 15.0)
        w.ball = Vec(30.9, 15.0)
        w.hasBall = true
        w.rivals.forEachIndexed { i, it -> it.pos = Vec(58.0, 4.0 + i) }
    }

    private fun full() = fullSetup(Team.of(5), rivalStarts = false, seeded(1)).toWorld().placed()

    // What is told with one of the opponents there, or null for nothing.
    private fun World.heardWith(at: Vec): Pair<Double, Boolean>? {
        rivals[1].pos = at
        sink.pressings.clear()
        scape.update(this, 0.02, emptyList())
        return sink.pressings.lastOrNull()
    }

    @Test
    fun itSwellsAsOneComesNearerInLineFromTheFrontOrFromBehind() {
        val w = full()
        for ((side, behind) in listOf(1 to false, -1 to true)) {
            val levels = listOf(7.0, 5.0, 3.0, 1.4).map { checkNotNull(w.heardWith(Vec(30.0 + side * it, 15.2))) }
            assertTrue(levels.zipWithNext().all { (far, near) -> near.first > far.first }, "$levels")
            assertEquals(1.0, levels.last().first)
            assertTrue(levels.all { it.second == behind })
        }
    }

    @Test
    fun itFadesAsThePlayerGetsOutOfTheirWayAndEndsOnce() {
        val w = full()
        val levels = listOf(0.0, 2.0, 3.0).map { checkNotNull(w.heardWith(Vec(33.0, 15.0 + it))).first }
        assertTrue(levels.zipWithNext().all { (inLine, aside) -> aside < inLine }, "$levels")
        assertEquals(0.0 to false, w.heardWith(Vec(33.0, 20.0)))
        assertEquals(null, w.heardWith(Vec(33.0, 21.0)))
    }

    @Test
    fun itIsHeardOnlyInTheFullMatchWhileThePlayerHasTheBall() {
        val w = full()
        checkNotNull(w.heardWith(Vec(33.0, 15.0)))
        w.hasBall = false
        assertEquals(0.0 to false, w.heardWith(Vec(33.0, 15.0)))
        val team = duelSetup(rivalStarts = false, seeded(1), team = true).toWorld().placed()
        assertEquals(null, team.heardWith(Vec(33.0, 15.0)))
        w.hasBall = true
        checkNotNull(w.heardWith(Vec(33.0, 15.0)))
        scape.hush()
        assertEquals(0.0 to false, sink.pressings.last())
    }

    @Test
    fun oneInFrontAndOneBehindAreBothHeardAndEndEachOnItsOwn() {
        val w = full()
        w.rivals[2].pos = Vec(28.0, 15.0)
        w.heardWith(Vec(33.0, 15.0))
        assertEquals(listOf(false, true), sink.pressings.map { it.second })
        assertTrue(sink.pressings.all { it.first > 0 })
        w.rivals[2].pos = Vec(5.0, 15.0)
        w.heardWith(Vec(33.0, 15.0))
        assertEquals(0.0 to true, sink.pressings.last())
        assertTrue(sink.pressings.first().first > 0)
    }

    private fun sound(level: Double, behind: Boolean = false) = Mixer(1).run {
        pressing(level, behind)
        renderSeconds(1.4).between(0.4, 1.4)
    }

    @Test
    fun atItsLoudestItIsSofterThanEveryArrowButtonAndBehindItIsALowerTone() {
        for (a in listOf(Arrow.UP, Arrow.DOWN, Arrow.LEFT, Arrow.RIGHT)) {
            val arrow = Mixer(1).run { hold(setOf(a)); renderSeconds(1.4).between(0.4, 1.4) }
            for (behind in listOf(false, true)) assertTrue(sound(1.0, behind).rms() < 0.8 * arrow.rms(), "$a $behind")
        }
        assertTrue(sound(0.3).rms() < sound(1.0).rms() / 2)
        for (behind in listOf(false, true)) {
            val (low, high) = sound(1.0, behind).run { energyAt(392.0) to energyAt(660.0) }
            assertTrue(if (behind) low > 50 * high else high > 50 * low, "$low $high")
        }
    }

    @Test
    fun eachIsOneVoiceThatEndsWithoutAClickAndANumberThatIsNoLevelIsIgnored() {
        val mixer = Mixer(1)
        mixer.pressing(Double.NaN)
        mixer.renderSeconds(0.1)
        assertEquals(0, mixer.voiceCount)
        mixer.pressing(0.5)
        mixer.pressing(1.0)
        assertFalse(mixer.renderSeconds(0.3).isSilent())
        assertEquals(1, mixer.voiceCount)
        mixer.pressing(1.0, behind = true)
        mixer.renderSeconds(0.1)
        assertEquals(2, mixer.voiceCount)
        mixer.pressing(0.0, behind = true)
        mixer.renderSeconds(0.3)
        assertEquals(1, mixer.voiceCount)
        mixer.pressing(0.0)
        mixer.renderSeconds(0.3)
        assertEquals(0, mixer.voiceCount)
        mixer.pressing(1.0)
        mixer.renderSeconds(0.1)
        mixer.silence()
        mixer.renderSeconds(0.1)
        assertEquals(0, mixer.voiceCount)
    }
}
