package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.input.Arrow
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The sound of a held arrow button (#80, #90): it comes at once without a click, lasts while held, and goes when let go.
class ArrowSoundTest {
    @Test
    fun aHeldButtonsSoundComesAtOnceLastsAndGoesWhenLetGo() {
        val mixer = Mixer(1)
        mixer.hold(setOf(Arrow.UP))
        val on = mixer.renderSeconds(1.0)
        assertTrue(on.between(0.0, 0.002).rms() < on.between(0.5, 1.0).rms() / 5, "no click")
        assertTrue(on.between(0.06, 0.1).rms() > on.between(0.5, 1.0).rms() / 2, "full within 60 ms")
        mixer.hold(setOf(Arrow.UP, Arrow.LEFT)) // a second button joins; up goes on (a sound let go would be gone by now)
        mixer.renderSeconds(0.2)
        assertEquals(2, mixer.voiceCount)
        mixer.hold(emptySet())
        assertTrue(mixer.renderSeconds(0.2).between(0.06, 0.2).isSilent())
        assertEquals(0, mixer.voiceCount)
    }

    private fun stereo(a: Arrow, headphones: Boolean = false, seconds: Double = 0.5, sounds: ArrowSounds = ArrowSounds()) = Mixer(1).run {
        headphones(headphones)
        arrowSounds(sounds)
        hold(setOf(a))
        renderStereo(seconds)
    }

    // The tester: each arrow a sound of its own. Each is the strongest of them all in a place of its own.
    @Test
    fun eachArrowHasItsOwnPlaceInTheRangeOfTones() {
        val place = mapOf(Arrow.UP to 3300.0, Arrow.DOWN to 294.0, Arrow.LEFT to 700.0, Arrow.RIGHT to 1960.0, Arrow.SHOT to 1175.0, Arrow.DEFEND to 440.0)
        val out = Arrow.entries.associateWith { stereo(it, seconds = 1.0).channel(0) }
        for ((a, hz) in place) assertEquals(a, out.maxBy { it.value.bandEnergy(hz - 50, hz + 50) }.key)
        val levels = out.mapValues { it.value.rms() }
        val runs = levels.filterKeys { it.runs }.values
        assertTrue(runs.max() < 2 * runs.min(), "balanced: $levels")
        for (a in listOf(Arrow.SHOT, Arrow.DEFEND)) assertTrue(levels.getValue(a) > 2 * runs.max(), "$a is louder (#148): $levels")
    }

    @Test
    fun theShotButtonSoundsFromTheFirstMoment() {
        val out = stereo(Arrow.SHOT).channel(0)
        assertTrue(out.between(0.005, 0.015).rms() > 0.75 * out.between(0.1, 0.4).rms())
    }

    @Test
    fun withHeadphonesLeftIsInTheLeftEarAndRightInTheRight() {
        val left = stereo(Arrow.LEFT, true)
        assertTrue(left.channel(0).rms() > 3 * left.channel(1).rms())
        val right = stereo(Arrow.RIGHT, true)
        assertTrue(right.channel(1).rms() > 3 * right.channel(0).rms())
        for (a in listOf(Arrow.UP, Arrow.DOWN)) {
            val ahead = stereo(a, true)
            assertArrayEquals(ahead.channel(0), ahead.channel(1)) // up and down sound in the middle
        }
        val speaker = stereo(Arrow.LEFT)
        assertArrayEquals(speaker.channel(0), speaker.channel(1))
    }

    // The tester swaps them (#166): with headphones it still comes from the side of the button.
    @Test
    fun aButtonWithTheSoundOfAnotherIsHeardOnItsOwnSide() {
        val left = stereo(Arrow.LEFT, true, seconds = 1.0, sounds = ArrowSounds().swapped(Arrow.LEFT, Arrow.RIGHT))
        assertTrue(left.channel(0).rms() > 3 * left.channel(1).rms())
        assertTrue(left.channel(0).bandEnergy(1910.0, 2010.0) > 10 * left.channel(0).bandEnergy(650.0, 750.0))
    }

    @Test
    fun silenceEndsTheSoundAndAButtonHeldAfterItSoundsAgain() {
        val mixer = Mixer(1)
        mixer.hold(setOf(Arrow.RIGHT))
        mixer.renderSeconds(0.2)
        mixer.silence()
        mixer.renderSeconds(0.2)
        assertEquals(0, mixer.voiceCount)
        mixer.hold(setOf(Arrow.RIGHT))
        assertTrue(mixer.renderSeconds(0.2).rms() > 0)
    }
}
