package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.fullSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val FRAME = 0.02

// The four soft sounds of who comes from the left or the right in the full match (#161).
class ComingTest {
    private val sink = RecordingSink()
    private val scape = Soundscape(sink).also { it.reset(1) }

    // The player in the middle, everybody else far away.
    private fun world() = fullSetup(5, rivalStarts = false, seeded(1)).toWorld().also { w ->
        w.player = Vec(30.0, 15.0)
        w.rivals.forEachIndexed { i, it -> it.pos = Vec(58.0, 4.0 + i) }
        w.mates.forEachIndexed { i, it -> it.pos = Vec(2.0, 4.0 + i) }
    }

    // Somebody runs from one place toward another for so long; the levels of the last frame.
    private fun run(w: World, from: Vec, step: Vec, secs: Double = 1.0, move: (Vec) -> Unit): Map<Coming, Double> {
        sink.comings.clear()
        val frames = (secs / FRAME).toInt()
        for (i in 0..frames) {
            move(Vec(from.x + step.x * i * FRAME, from.y + step.y * i * FRAME))
            sink.run(scape, w, FRAME, dt = FRAME)
        }
        return sink.comings.lastOrNull().orEmpty()
    }

    @Test
    fun eachSideAndTeamHasItsOwn() {
        val w = world()
        assertEquals(setOf(Coming.RIVAL_LEFT), run(w, Vec(30.0, 7.0), Vec(0.0, 3.0)) { w.rivals[0].pos = it }.keys)
        w.rivals[0].pos = Vec(58.0, 4.0)
        assertEquals(setOf(Coming.RIVAL_RIGHT), run(w, Vec(30.0, 23.0), Vec(0.0, -3.0)) { w.rivals[1].pos = it }.keys)
        w.rivals[1].pos = Vec(58.0, 4.0)
        assertEquals(setOf(Coming.MATE_LEFT), run(w, Vec(28.0, 7.0), Vec(0.0, 3.0)) { w.mates[0].pos = it }.keys)
        w.mates[0].pos = Vec(2.0, 4.0)
        assertEquals(setOf(Coming.MATE_RIGHT), run(w, Vec(28.0, 23.0), Vec(0.0, -3.0)) { w.mates[1].pos = it }.keys)
    }

    @Test
    fun itGrowsAsTheyComeNearer() {
        val w = world()
        val far = run(w, Vec(30.0, 7.0), Vec(0.0, 3.0), secs = 0.5) { w.rivals[0].pos = it }.getValue(Coming.RIVAL_LEFT)
        val near = run(w, Vec(30.0, 8.0), Vec(0.0, 3.0), secs = 1.2) { w.rivals[0].pos = it }.getValue(Coming.RIVAL_LEFT)
        assertTrue(far > 0.3 && near > far + 0.2 && near < 1, "$far $near")
    }

    @Test
    fun whoStandsGoesAwayComesFromTheFrontOrIsFarIsNotHeard() {
        val w = world()
        assertEquals(emptyMap<Coming, Double>(), run(w, Vec(30.0, 9.0), Vec.ZERO) { w.rivals[0].pos = it })
        assertEquals(emptyMap<Coming, Double>(), run(w, Vec(30.0, 11.0), Vec(0.0, -3.0)) { w.rivals[0].pos = it })
        assertEquals(emptyMap<Coming, Double>(), run(w, Vec(39.0, 17.0), Vec(-3.0, 0.0)) { w.rivals[0].pos = it })
        assertEquals(emptyMap<Coming, Double>(), run(w, Vec(38.0, 5.0), Vec(-2.0, 2.0), secs = 0.5) { w.rivals[0].pos = it })
        assertEquals(emptyList<Map<Coming, Double>>(), sink.comings, "nothing to end either")
    }

    @Test
    fun itEndsWhenTheyStopWhenThePlayerIsAnotherOneAndWhenTheRoundRests() {
        val w = world()
        fun comes() = run(w, Vec(30.0, 7.0), Vec(0.0, 3.0)) { w.rivals[0].pos = it }.isNotEmpty()
        assertTrue(comes())
        sink.run(scape, w, 1.0, dt = FRAME)
        assertEquals(emptyMap<Coming, Double>(), sink.comings.last())
        assertTrue(comes())
        sink.run(scape, w, FRAME, dt = FRAME, events = listOf(Event.Change(30.0, 15.0)))
        assertEquals(emptyMap<Coming, Double>(), sink.comings.last())
        assertTrue(comes())
        scape.hush()
        assertEquals(emptyMap<Coming, Double>(), sink.comings.last())
    }

    @Test
    fun aFrameThatTakesNoTimeDoesNotSilenceAnybody() {
        val w = world().also { it.rivals[0].pos = Vec(30.0, 7.0) }
        scape.update(w, 0.0, emptyList())
        assertTrue(run(w, Vec(30.0, 7.0), Vec(0.0, 3.0)) { w.rivals[0].pos = it }.isNotEmpty())
    }

    @Test
    fun aChangeOfPlayerOnSuchAFrameIsNotTakenForSomebodyRunning() {
        val w = world().also { it.rivals[0].pos = Vec(30.0, 25.0) }
        scape.update(w, FRAME, emptyList())
        scape.update(w, 0.0, listOf(Event.Change(30.0, 20.0)))
        w.player = Vec(30.0, 20.0)
        sink.comings.clear()
        scape.update(w, FRAME, emptyList())
        assertTrue(sink.comings.all { it.isEmpty() })
    }

    @Test
    fun aLevelThatIsNoSoundIsLeftOut() {
        val mixer = Mixer(1)
        mixer.coming(mapOf(Coming.MATE_LEFT to Double.NaN, Coming.MATE_RIGHT to 0.0, Coming.RIVAL_LEFT to -1.0))
        mixer.render(ShortArray(200), 100)
        assertEquals(0, mixer.voiceCount)
    }

    @Test
    fun theSmallerMatchesHaveNone() {
        val w = duelSetup(rivalStarts = false, seeded(1), team = true).toWorld().also { it.player = Vec(30.0, 15.0) }
        run(w, Vec(30.0, 7.0), Vec(0.0, 3.0)) { w.rivals[0].pos = it }
        assertTrue(sink.comings.isEmpty())
    }

    private fun stereo(from: Coming, headphones: Boolean = false) = Mixer(1).run {
        headphones(headphones)
        coming(mapOf(from to 1.0))
        renderStereo(1.0)
    }

    @Test
    fun theFourAreToldApartAndAreAsSoftAsTheArrowButtons() {
        val place = mapOf(Coming.MATE_LEFT to 392.0, Coming.MATE_RIGHT to 660.0, Coming.RIVAL_LEFT to 950.0, Coming.RIVAL_RIGHT to 2500.0)
        val out = Coming.entries.associateWith { stereo(it).channel(0) }
        for ((c, hz) in place) assertEquals(c, out.maxBy { it.value.bandEnergy(hz - 50, hz + 50) }.key)
        val levels = out.mapValues { it.value.rms() }
        val arrow = Mixer(1).run { hold(setOf(dk.cocode.soccer.core.input.Arrow.UP)); renderSeconds(1.0).rms() }
        assertTrue(levels.values.all { it > arrow / 2 && it < arrow * 2 }, "$levels against $arrow")
    }

    @Test
    fun withHeadphonesItComesFromItsSide() {
        for (c in Coming.entries) {
            val out = stereo(c, headphones = true)
            assertTrue(out.channel(if (c.left) 0 else 1).rms() > 3 * out.channel(if (c.left) 1 else 0).rms())
        }
    }

    @Test
    fun itFollowsTheLevelAndEndsWithoutAClick() {
        val mixer = Mixer(1)
        mixer.coming(mapOf(Coming.MATE_LEFT to 1.0, Coming.RIVAL_LEFT to 0.5))
        mixer.renderSeconds(0.3)
        assertEquals(2, mixer.voiceCount)
        mixer.coming(mapOf(Coming.MATE_LEFT to 1.0))
        mixer.renderSeconds(0.3)
        assertEquals(1, mixer.voiceCount)
        val loud = mixer.renderSeconds(0.3).rms()
        mixer.coming(mapOf(Coming.MATE_LEFT to 0.3))
        mixer.renderSeconds(0.2)
        assertTrue(mixer.renderSeconds(0.3).rms() < loud / 2)
        mixer.silence()
        mixer.renderSeconds(0.2)
        assertEquals(0, mixer.voiceCount)
    }
}
