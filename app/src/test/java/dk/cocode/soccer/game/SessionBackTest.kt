package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The system's back, screen by screen.
class SessionBackTest {
    // A self-voicing player drags in from the screen's edge, which is the back gesture: it must not close the app unheard.
    @Test
    fun backOnHomeDoesNothingWhileTheGameSpeaksForItselfAndLeavesWithAScreenReader() {
        val r = Rig()
        assertTrue(r.session.back())
        assertEquals(Screen.Home, r.screen)
        assertEquals(listOf(r.en.greeting), r.spoken)
        r.reader.on.value = true
        assertFalse(r.session.back())
    }

    @Test
    fun backGoesBackOneScreen() {
        val r = Rig()
        r.choose(r.en.settings)
        assertTrue(r.session.back())
        assertEquals(Screen.Home, r.screen)
        r.start(1)
        assertTrue(r.session.back())
        assertEquals(Screen.Paused(1), r.screen)
        assertTrue(r.session.back()) // back on the pause menu goes on with the round
        assertEquals(Screen.Play(1), r.screen)
        assertTrue(r.session.back())
        r.choose(r.en.settings)
        assertEquals(Screen.PausedSettings, r.screen)
        assertEquals(r.en.speechSpeed(null), r.spoken.last())
        assertTrue(r.session.back()) // and so does back on its Settings
        assertEquals(Screen.Play(1), r.screen)
        assertTrue(r.session.back())
        r.choose(r.en.backToMenu)
        assertEquals(Screen.Home, r.screen)
        r.choose(r.en.howToPlay)
        assertTrue(r.session.back())
        assertEquals(Screen.Home, r.screen)
    }

    // A speed drill stage is played again and again (#66): back from its summary goes to the stages, and says the first.
    @Test
    fun backFromAStagesSummaryGoesToTheStages() {
        val r = Rig()
        r.choose(r.en.speedDrill)
        assertEquals(Screen.Drill, r.screen)
        assertEquals(r.en.stage(1), r.spoken.last())
        r.choose(r.en.stage(1))
        r.beginRound()
        r.runToBall()
        r.frames(3.1)
        assertTrue(r.screen is Screen.Summary)
        assertTrue(r.session.back())
        assertEquals(Screen.Drill, r.screen)
        assertTrue(r.session.back())
        assertEquals(Screen.Home, r.screen)
    }

    // The gesture that pauses also resumes (#56): three fingers tapped together on the pause menu.
    @Test
    fun aThreeFingerTapOnThePauseMenuResumes() {
        val r = Rig()
        r.start(1)
        r.session.back()
        assertEquals(Screen.Paused(1), r.screen)
        (1..3).forEach { r.touch(Phase.DOWN, it, 100f * it, 300f) }
        r.now += 50
        (1..3).forEach { r.touch(Phase.UP, it, 100f * it, 300f) }
        assertEquals(Screen.Play(1), r.screen)
    }
}
