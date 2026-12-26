package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.ArrowTone
import dk.cocode.soccer.core.input.Arrow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The screen where the arrow buttons swap their sounds (#166): the player chooses two (#177).
class SessionButtonSoundsTest {
    private fun Rig.open() = apply {
        session.resize(400f, 800f)
        choose(en.settings)
        choose(en.buttonSounds)
    }

    private fun Rig.shown() = items.dropLast(1)

    @Test
    fun twoButtonsChosenOneAfterTheOtherSwapTheirSoundsAndTheSinkIsTold() {
        val r = Rig(arrows = true).open()
        assertEquals(listOf("The up button: breeze", "The down button: low hum", "The left button: waves", "The right button: cricket"), r.shown())
        assertEquals(listOf(r.en.buttonSoundsIntro, r.shown()[0]), r.spoken.takeLast(2))
        r.session.choose(0)
        assertEquals(r.en.swapWith("The up button: breeze"), r.spoken.last())
        assertEquals(listOf(r.spoken.last(), "The down button: low hum"), r.shown().take(2))
        r.session.choose(1)
        assertEquals(listOf("The up button: low hum", "The down button: breeze", "The left button: waves", "The right button: cricket"), r.shown())
        assertEquals("The down button: breeze. The up button: low hum", r.spoken.last())
        r.session.back()
        assertEquals(Screen.Settings, r.screen)
        r.choose(r.en.backToMenu)
        assertEquals(listOf(ArrowTone.HUM, ArrowTone.BREEZE), listOf(Arrow.UP, Arrow.DOWN).map(r.sink.arrowSounds::of))
    }

    @Test
    fun theSameButtonTwiceOrLeavingTheScreenChangesNothing() {
        val r = Rig(arrows = true).open()
        val before = r.shown()
        r.session.choose(0)
        r.session.choose(0)
        assertEquals(before, r.shown())
        assertEquals(before[0], r.spoken.last())
        r.session.choose(1)
        r.session.back()
        r.choose(r.en.buttonSounds)
        assertEquals(before, r.shown())
    }

    @Test
    fun theSoundIsHeardAfterItsNameForAMomentAndTheChoiceIsKept() {
        val r = Rig(arrows = true).open()
        r.session.choose(3)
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
