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

// The sound of an opponent who comes near and into line with the player who has the ball (#193).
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

    private fun sound(level: Double, behind: Boolean = false) = Mixer(1).run {
        pressing(level, behind)
        renderSeconds(1.4).between(0.4, 1.4)
    }

    @Test
    fun atItsLoudestItIsSofterThanEveryArrowButtonAndMuchDullerBehind() {
        for (a in listOf(Arrow.UP, Arrow.DOWN, Arrow.LEFT, Arrow.RIGHT)) {
            val arrow = Mixer(1).run { hold(setOf(a)); renderSeconds(1.4).between(0.4, 1.4) }
            assertTrue(sound(1.0).rms() < 0.8 * arrow.rms(), "$a ${sound(1.0).rms()} ${arrow.rms()}")
        }
        assertTrue(sound(0.3).rms() < sound(1.0).rms() / 2)
        assertTrue(sound(1.0, behind = true).rms() < 0.6 * sound(1.0).rms())
        assertTrue(sound(1.0, behind = true).bandEnergy(1930.0, 2030.0) < sound(1.0).bandEnergy(1930.0, 2030.0) / 50)
    }

    @Test
    fun itIsOneVoiceThatEndsWithoutAClickAndANumberThatIsNoLevelIsIgnored() {
        val mixer = Mixer(1)
        mixer.pressing(Double.NaN)
        mixer.renderSeconds(0.1)
        assertEquals(0, mixer.voiceCount)
        mixer.pressing(0.5)
        mixer.pressing(1.0)
        assertFalse(mixer.renderSeconds(0.3).isSilent())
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
