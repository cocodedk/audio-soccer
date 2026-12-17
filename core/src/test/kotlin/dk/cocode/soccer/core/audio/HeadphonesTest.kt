package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Side
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.ballWorld
import dk.cocode.soccer.core.sim.close
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The Sound setting (#38): with headphones a sound comes from its side and the mix is twice as loud; on the speaker both
// ears hear the same mix as before.
class HeadphonesTest {
    private fun stereo(headphones: Boolean, sound: Sound = Sound.TICK, pan: Double = 0.0, seconds: Double = 0.1): ShortArray {
        val mixer = Mixer(1)
        mixer.headphones(headphones)
        mixer.play(sound, pan = pan)
        return mixer.renderStereo(seconds)
    }

    @Test
    fun onTheSpeakerAPannedSoundIsTheSameInBothEars() {
        val out = stereo(headphones = false, pan = 1.0)
        assertArrayEquals(out.channel(0), out.channel(1))
        assertArrayEquals(playOnce(Sound.TICK, 0.1), out.channel(0), "the speaker's mix is unchanged")
    }

    @Test
    fun withHeadphonesASoundToTheRightIsInTheRightEarOnly() {
        val right = stereo(headphones = true, pan = 1.0)
        assertTrue(right.channel(0).isSilent())
        assertTrue(right.channel(1).peak() > 0)
        val left = stereo(headphones = true, pan = -1.0)
        assertArrayEquals(right.channel(1), left.channel(0))
        assertTrue(left.channel(1).isSilent())
        val half = stereo(headphones = true, pan = 0.5)
        assertArrayEquals(right.channel(1), half.channel(1), "the near ear keeps the full level")
        close(0.5, half.channel(0).peak().toDouble() / half.channel(1).peak(), 0.01)
    }

    @Test
    fun withHeadphonesTheMixIsTwiceAsLoud() {
        val speaker = stereo(headphones = false).channel(0)
        val phones = stereo(headphones = true)
        assertArrayEquals(phones.channel(0), phones.channel(1), "a sound in the middle is the same in both ears")
        close(2.0, phones.channel(0).peak().toDouble() / speaker.peak(), 0.01)
    }

    @Test
    fun withHeadphonesEvenALoudMixStaysUnderFullScale() {
        val mixer = Mixer(1)
        mixer.headphones(true)
        repeat(20) { mixer.play(Sound.GOAL) }
        val out = mixer.renderStereo(1.0)
        assertTrue(out.peak() <= Loudness.HEADPHONES.ceiling * Short.MAX_VALUE, "peak ${out.peak()}")
    }

    @Test
    fun aPanThatIsNotANumberIsTheMiddleAndOneBeyondAnEarIsThatEar() {
        val nan = stereo(headphones = true, pan = Double.NaN)
        assertArrayEquals(nan.channel(0), nan.channel(1))
        assertArrayEquals(stereo(headphones = true, pan = 1.0), stereo(headphones = true, pan = 7.0))
    }

    @Test
    fun takingTheHeadphonesOffPutsNewSoundsBackInTheMiddle() {
        val mixer = Mixer(1)
        mixer.headphones(true)
        mixer.headphones(false)
        mixer.play(Sound.TICK, pan = 1.0)
        val out = mixer.renderStereo(0.1)
        assertArrayEquals(out.channel(0), out.channel(1))
    }

    @Test
    fun theSoundscapePansASoundByItsSideOfThePlayer() {
        val sink = RecordingSink()
        val scape = Soundscape(sink)
        val w = ballWorld(Vec(30.0, 10.0), player = Vec(10.0, 10.0))
        scape.update(w, 0.01, listOf(Event.Bump(Side.LEFT, 10.0, 0.0), Event.Bump(Side.RIGHT, 12.0, 15.0)))
        val boards = sink.of(Sound.BOARD)
        assertEquals(-1.0, boards[0].pan, "10 m to the left: the left ear only")
        assertEquals(0.5, boards[1].pan)
        assertTrue(sink.of(Sound.STEP).all { it.pan == 0.0 }, "footsteps are at the player's feet")
    }
}
