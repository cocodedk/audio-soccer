package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.ArrowTone
import dk.cocode.soccer.core.input.Arrow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The screen where the arrow buttons swap their sounds (#166).
class SessionButtonSoundsTest {
    private fun Rig.open() = apply {
        session.resize(400f, 800f)
        choose(en.settings)
        choose(en.buttonSounds)
    }

    private fun Rig.shown() = items.dropLast(1)

    @Test
    fun aButtonTakesTheNextSoundAndTheOneThatHadItTakesItsAndTheSinkIsTold() {
        val r = Rig(arrows = true).open()
        assertEquals(listOf("The up button: breeze", "The down button: low hum", "The left button: waves", "The right button: cricket"), r.shown())
        assertEquals(listOf(r.en.buttonSoundsIntro, r.shown()[0]), r.spoken.takeLast(2))
        r.session.choose(0)
        assertEquals(listOf("The up button: low hum", "The down button: breeze"), r.shown().take(2))
        assertEquals("The up button: low hum", r.spoken.last())
        r.session.back()
        assertEquals(Screen.Settings, r.screen)
        r.choose(r.en.backToMenu)
        assertEquals(listOf(ArrowTone.HUM, ArrowTone.BREEZE), listOf(Arrow.UP, Arrow.DOWN).map(r.sink.arrowSounds::of))
    }

    @Test
    fun theSoundIsHeardAfterItsNameForAMomentAndTheChoiceIsKept() {
        val r = Rig(arrows = true).open()
        r.session.choose(2)
        r.frames(1.0)
        assertEquals(setOf(Arrow.LEFT), r.sink.holds.last())
        r.frames(1.0)
        assertTrue(r.sink.holds.last().isEmpty())
        assertEquals(listOf("start", "stop"), r.audio.calls)
        val sounds = r.prefs.arrowSoundsNow()
        assertEquals(listOf(ArrowTone.CHIRR, ArrowTone.WAVES), listOf(Arrow.LEFT, Arrow.RIGHT).map(sounds::of))
        r.choose(r.en.settings)
        assertEquals(Screen.Settings, r.screen)
    }
}
