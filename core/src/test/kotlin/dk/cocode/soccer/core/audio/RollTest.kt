package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.distanceGain
import dk.cocode.soccer.core.input.Arrow
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The steady sounds of a rolling ball, on hard floors (#75, #87, #90, #193).
class RollTest {
    private val steady = Floor.entries
    private val chosen = BallSound.entries.mapNotNull { it.floor }
    private val loose = LooseBall.entries.flatMap { listOf(it.left, it.right) } // these too are heard behind without being deep (#257, #268)

    private fun rolling(sound: Floor, behind: Boolean = false, deep: Boolean = false, gain: Double = 1.0) = Mixer(1).run {
        roll(sound, gain, behind, deep = deep)
        renderSeconds(1.2).between(0.2, 1.2)
    }

    // The rattle as the soundscape plays it for a ball at 5 m/s.
    private fun rattling() = Mixer(1).run {
        (1..10).map {
            play(Sound.RATTLE, 0.65)
            renderSeconds(0.115)
        }.reduce(ShortArray::plus)
    }

    // The tester: constant, but with hardly any noise under the knocks (#93). Between two knocks the sound falls far below them
    // (in 0.1.11 to a third at most), and never to silence: the ringing of the last knock and the trace of noise are left.
    @Test
    fun betweenTheKnocksTheSoundFallsFarButNotToSilence() {
        fun quietest(out: ShortArray) = (0 until 200).minOf { out.between(it / 200.0, (it + 1) / 200.0).rms() } / out.rms()
        for (s in steady) assertTrue(quietest(rolling(s)) in 0.01..0.17, "$s ${quietest(rolling(s))}")
        assertEquals(0.0, quietest(rattling()))
    }

    // The tester: at least 50% louder than the other sounds. Against what sounds with it in play, at the gains of play.
    @Test
    fun aSteadyBallIsAtLeastHalfAsLoudAgainAsTheOtherSounds() {
        fun loudest(sound: Sound, gain: Double) = playOnce(sound, 1.0, gain).let { o -> (0 until 10).maxOf { o.between(it / 10.0, (it + 1) / 10.0).rms() } }
        val others = mapOf(
            "rattle" to rattling().rms(),
            "step" to loudest(Sound.STEP, STEP_GAIN),
            "chime" to loudest(Sound.CHIME, CHIME_GAIN),
            "keeper" to loudest(Sound.KEEPER_STEP, 0.7),
            "tick" to loudest(Sound.TICK, TICK_GAIN),
        ) + Arrow.entries.map { a -> // a held arrow button, there for as long as the player runs
            "arrow $a" to Mixer(1).run {
                hold(setOf(a))
                renderSeconds(1.2).between(0.2, 1.2).rms()
            }
        }
        for (s in steady) for ((name, rms) in others) assertTrue(rolling(s).rms() >= 1.5 * rms, "$s ${rolling(s).rms()} $name $rms")
    }

    // A far ball is softer, to tell its distance, but the ball matters most: it stays above a held arrow button. The shot and the
    // defend button are only tapped, and may be louder (#148).
    @Test
    fun evenAFarBallIsLouderThanAHeldArrow() {
        val loudest = Arrow.entries.filter { it.runs }.maxOf { a ->
            Mixer(1).run {
                hold(setOf(a))
                renderSeconds(1.2).between(0.2, 1.2).rms()
            }
        }
        for (s in steady) assertTrue(rolling(s, gain = distanceGain(50.0)).rms() > loudest, "$s")
    }

    // Measured plainly, so not quite 1: the ear hears a low tone less, and wood is given a little more.
    @Test
    fun theFloorsAreAboutAsLoudAsEachOtherAheadAndBehind() {
        val wood = rolling(Floor.WOOD).rms()
        for (s in steady) {
            assertEquals(1.0, rolling(s).rms() / wood, 0.2, "$s")
            assertEquals(0.5, rolling(s, behind = true, deep = true).rms() / rolling(s).rms(), 0.1, "$s deep")
        }
        for (s in chosen + loose) assertEquals(1.0, rolling(s, behind = true).rms() / rolling(s).rms(), 0.2, "$s behind")
    }

    // What makes it a ball and not a wind: knocks that stand out of the roll, as many a second as in the tester's own sounds (18
    // to 30).
    @Test
    fun theBumpsOfTheBallKnockOnTheFloor() {
        for (s in steady) {
            val out = rolling(s)
            val ms = (0 until 1000).map { out.between(it / 1000.0, (it + 1) / 1000.0).rms() }
            val knocks = ms.indices.count { i -> ms[i] > 1.6 * ms.sorted()[500] && ms[i] == ms.subList(maxOf(0, i - 8), minOf(1000, i + 9)).max() }
            assertTrue(knocks in 15..35, "$s $knocks")
        }
    }

    @Test
    fun eachFloorRingsInItsOwnToneAndABallBehindIsDull() {
        val tone = mapOf(Floor.WOOD to 410.0, Floor.TILE to 2150.0, Floor.GLASS to 2900.0, Floor.BARREL to 290.0, Floor.METAL to 3600.0, Floor.TILE_LEFT to 1600.0, Floor.TILE_RIGHT to 3225.0,
            Floor.GLASS_LEFT to 1870.0, Floor.GLASS_RIGHT to 5000.0)
        val ahead = steady.associateWith { rolling(it) }
        for ((s, hz) in tone) {
            fun at(floor: Floor) = ahead.getValue(floor).bandEnergy(hz - 100, hz + 100)
            assertEquals(s, steady.maxBy(::at))
            fun left(from: Double, deep: Boolean) = rolling(s, behind = true, deep).bandEnergy(from, from + 500) / ahead.getValue(s).bandEnergy(from, from + 500)
            if (s in chosen + loose) assertTrue(left(5000.0, deep = false) < 0.1, "$s")
            assertTrue(left(5000.0, deep = true) < 0.1, "$s deep")
        }
    }

    @Test
    fun itFollowsTheBallAsOneVoiceUntilItIsEnded() {
        val m = Mixer(1)
        m.headphones(true)
        m.roll(Floor.WOOD, 1.0, pan = -1.0)
        val left = m.renderStereo(1.3)
        assertTrue(left.channel(1).isSilent() && !left.channel(0).isSilent())
        m.roll(Floor.WOOD, 0.3, pan = 1.0)
        val right = m.renderStereo(1.3)
        assertTrue(right.channel(0).isSilent())
        assertEquals(0.3, right.channel(1).between(0.1, 1.3).rms() / left.channel(0).between(0.1, 1.3).rms(), 0.06)
        assertEquals(1, m.voiceCount)
        m.roll(Floor.WOOD, Double.NaN)
        m.renderSeconds(0.1)
        assertEquals(1, m.voiceCount) // not a gain: ignored
        m.endRoll()
        m.renderSeconds(0.1)
        assertEquals(0, m.voiceCount)
    }

    @Test
    fun onAnotherFloorTheBallSoundsAnewAndTheOneBeforeEnds() {
        val m = Mixer(1)
        m.roll(Floor.WOOD, 1.0)
        m.renderSeconds(0.2)
        m.roll(Floor.GLASS, 1.0)
        val ring = m.renderSeconds(1.2).between(0.2, 1.2).bandEnergy(2800.0, 3000.0)
        assertEquals(1, m.voiceCount)
        assertTrue(ring > 5 * rolling(Floor.WOOD).bandEnergy(2800.0, 3000.0), "glass rings, not wood")
    }

    @Test
    fun aBallAnOpponentTakesOnTheSameFloorTurnsDeep() { // #193
        val m = Mixer(1)
        m.roll(Floor.WOOD, 1.0, behind = true)
        m.renderSeconds(0.2)
        m.roll(Floor.WOOD, 1.0, behind = true, deep = true)
        assertEquals(0.5, m.renderSeconds(1.2).between(0.2, 1.2).rms() / rolling(Floor.WOOD).rms(), 0.1)
        assertEquals(1, m.voiceCount)
    }

    @Test
    fun silenceEndsItAndABallThatRollsAfterItSoundsAgain() {
        val m = Mixer(1)
        m.roll(Floor.WOOD, 1.0)
        m.renderSeconds(0.2)
        m.silence()
        m.renderSeconds(0.2)
        assertEquals(0, m.voiceCount)
        m.roll(Floor.WOOD, 1.0)
        assertTrue(m.renderSeconds(0.2).rms() > 0)
    }

    @Test
    fun withHeadphonesOffBothEarsHearTheSame() {
        val m = Mixer(1)
        m.roll(Floor.WOOD, 1.0, pan = 1.0)
        val out = m.renderStereo(0.2)
        assertArrayEquals(out.channel(0), out.channel(1))
    }
}
