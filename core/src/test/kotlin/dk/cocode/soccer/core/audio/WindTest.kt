package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The wind of a held arrow button (#80): it comes at once without a click, lasts while held, and goes when let go.
class WindTest {
    @Test
    fun aHeldButtonsWindComesAtOnceLastsAndGoesWhenLetGo() {
        val mixer = Mixer(1)
        mixer.wind(setOf(Arrow.UP))
        val on = mixer.renderSeconds(1.0)
        assertTrue(on.between(0.0, 0.002).rms() < on.between(0.5, 1.0).rms() / 5, "no click")
        assertTrue(on.between(0.06, 0.1).rms() > on.between(0.5, 1.0).rms() / 2, "full within 60 ms")
        mixer.wind(setOf(Arrow.UP, Arrow.LEFT)) // a second button joins; up goes on (a wind let go would be gone by now)
        mixer.renderSeconds(0.2)
        assertEquals(2, mixer.voiceCount)
        mixer.wind(emptySet())
        assertTrue(mixer.renderSeconds(0.2).between(0.06, 0.2).isSilent())
        assertEquals(0, mixer.voiceCount)
    }

    @Test
    fun upIsBrighterThanDownAndWithHeadphonesLeftsWindIsInTheLeftEar() {
        fun stereo(a: Arrow, headphones: Boolean) = Mixer(1).run {
            headphones(headphones)
            wind(setOf(a))
            renderStereo(0.5)
        }
        val up = stereo(Arrow.UP, false).channel(0)
        val down = stereo(Arrow.DOWN, false).channel(0)
        assertTrue(up.bandEnergy(1500.0, 2200.0) > down.bandEnergy(1500.0, 2200.0))
        val left = stereo(Arrow.LEFT, true)
        assertTrue(left.channel(0).rms() > 3 * left.channel(1).rms())
        val right = stereo(Arrow.RIGHT, true)
        assertTrue(right.channel(1).rms() > 3 * right.channel(0).rms())
        for (a in listOf(Arrow.UP, Arrow.DOWN)) {
            val ahead = stereo(a, true)
            assertArrayEquals(ahead.channel(0), ahead.channel(1)) // up and down sound in the middle
        }
        val speaker = stereo(Arrow.LEFT, false)
        assertArrayEquals(speaker.channel(0), speaker.channel(1))
    }

    @Test
    fun silenceEndsTheWindAndAButtonHeldAfterItSoundsAgain() {
        val mixer = Mixer(1)
        mixer.wind(setOf(Arrow.RIGHT))
        mixer.renderSeconds(0.2)
        mixer.silence()
        mixer.renderSeconds(0.2)
        assertEquals(0, mixer.voiceCount)
        mixer.wind(setOf(Arrow.RIGHT))
        assertTrue(mixer.renderSeconds(0.2).rms() > 0)
    }
}
