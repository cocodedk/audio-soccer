package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The steady sounds of a rolling ball (#75, #87).
class RollTest {
    private val steady = listOf(BallSound.SMOOTH, BallSound.ROUGH)

    private fun rolling(sound: BallSound, behind: Boolean = false, gain: Double = 1.0) = Mixer(1).run {
        roll(sound, gain, behind)
        renderSeconds(1.2).between(0.2, 1.2)
    }

    // The rattle as the soundscape plays it for a ball at 5 m/s.
    private fun rattling() = Mixer(1).run {
        (1..10).map {
            play(Sound.RATTLE, 0.65)
            renderSeconds(0.115)
        }.reduce(ShortArray::plus)
    }

    @Test
    fun aSteadyBallHasNoGapsWhereTheRattleDoes() {
        fun gaps(out: ShortArray) = (0 until 100).count { out.between(it / 100.0, (it + 1) / 100.0).rms() < out.rms() / 4 }
        for (s in steady) assertEquals(0, gaps(rolling(s)), "$s")
        assertTrue(gaps(rattling()) > 20)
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
        ) + Arrow.entries.map { a -> // a held arrow button's wind, there for as long as the player runs
            "wind $a" to Mixer(1).run {
                wind(setOf(a))
                renderSeconds(1.2).between(0.2, 1.2).rms()
            }
        }
        for (s in steady) for ((name, rms) in others) assertTrue(rolling(s).rms() >= 1.5 * rms, "$s ${rolling(s).rms()} $name $rms")
    }

    @Test
    fun theTwoAreAboutAsLoudAsEachOther() {
        assertEquals(1.0, rolling(BallSound.SMOOTH).rms() / rolling(BallSound.ROUGH).rms(), 0.15)
    }

    @Test
    fun fromBehindTheHissIsGoneTheRumbleStaysAndTheMakeupKeepsItAsLoud() {
        for (s in steady) {
            val ahead = rolling(s)
            val behind = rolling(s, behind = true, gain = ROLL_BEHIND_MAKEUP)
            assertTrue(behind.bandEnergy(7000.0, 9000.0) < ahead.bandEnergy(7000.0, 9000.0) / 20)
            assertTrue(behind.bandEnergy(250.0, 500.0) > ahead.bandEnergy(250.0, 500.0))
            assertEquals(1.0, behind.rms() / ahead.rms(), 0.2)
        }
    }

    @Test
    fun itFollowsTheBallAsOneVoiceUntilItIsEnded() {
        val m = Mixer(1)
        m.headphones(true)
        m.roll(BallSound.SMOOTH, 1.0, pan = -1.0)
        val left = m.renderStereo(0.3)
        assertTrue(left.channel(1).isSilent() && !left.channel(0).isSilent())
        m.roll(BallSound.SMOOTH, 0.3, pan = 1.0)
        val right = m.renderStereo(0.3)
        assertTrue(right.channel(0).isSilent())
        assertEquals(0.3, right.channel(1).between(0.1, 0.3).rms() / left.channel(0).between(0.1, 0.3).rms(), 0.06)
        assertEquals(1, m.voiceCount)
        m.roll(BallSound.SMOOTH, Double.NaN)
        m.renderSeconds(0.1)
        assertEquals(1, m.voiceCount) // not a gain: ignored
        m.endRoll()
        m.renderSeconds(0.1)
        assertEquals(0, m.voiceCount)
    }

    @Test
    fun silenceEndsItAndABallThatRollsAfterItSoundsAgain() {
        val m = Mixer(1)
        m.roll(BallSound.SMOOTH, 1.0)
        m.renderSeconds(0.2)
        m.silence()
        m.renderSeconds(0.2)
        assertEquals(0, m.voiceCount)
        m.roll(BallSound.SMOOTH, 1.0)
        assertTrue(m.renderSeconds(0.2).rms() > 0)
    }

    @Test
    fun withHeadphonesOffBothEarsHearTheSame() {
        val m = Mixer(1)
        m.roll(BallSound.SMOOTH, 1.0, pan = 1.0)
        val out = m.renderStereo(0.2)
        assertArrayEquals(out.channel(0), out.channel(1))
    }
}
