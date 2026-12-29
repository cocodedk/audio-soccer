package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.game.FULL_LEVEL
import dk.cocode.soccer.core.input.Phase
import org.junit.Assert.assertEquals
import org.junit.Test

// Three fingers tapped together pause wherever they land (the tester, #220): 10 of 12 did not, with one on a button.
// In a 400 by 800 screen the shot button is around (200, 440) and the defend button around (200, 744).
class SessionPauseTest {
    private val free = listOf(30f to 300f, 370f to 300f)

    private fun rig() = Rig(arrows = true).apply {
        session.resize(400f, 800f)
        choose(en.settings)
        choose(en.shotButton(false))
        choose(en.defendButton(false))
        session.back()
        choose(en.full(5, 5))
        beginRound()
        repeat(2) { tap(9, 30f, 300f) } // cuts off the start line
        frames(0.1)
    }

    private fun Rig.kicks() = sink.plays.count { it == Sound.KICK }

    @Test
    fun threeFingersPauseAndDoNothingElseWhicheverOfThemIsOnAButton() {
        for (button in listOf(200f to 440f, 200f to 744f, 200f to 120f)) {
            for (at in 0..2) {
                val r = rig()
                val kicks = r.kicks()
                val said = r.spoken.size
                r.together(free.toMutableList().apply { add(at, button) })
                assertEquals("$button $at", Screen.Paused(FULL_LEVEL), r.screen)
                assertEquals(listOf(r.en.paused, r.en.resume), r.spoken.drop(said))
                assertEquals(kicks, r.kicks())
            }
        }
    }

    @Test
    fun threeFingersOnThreeButtonsPauseToo() {
        val r = rig()
        r.together(listOf(200f to 440f, 200f to 744f, 200f to 120f))
        assertEquals(Screen.Paused(FULL_LEVEL), r.screen)
    }

    // Two thumbs on the buttons, as in the tester's round (#223).
    @Test
    fun quickPressesOfTwoButtonsDoNotPause() {
        val r = rig()
        val kicks = r.kicks()
        r.touch(Phase.DOWN, 1, 200f, 120f)
        r.now += 17
        r.touch(Phase.DOWN, 2, 200f, 440f)
        r.now += 33
        r.touch(Phase.UP, 2, 200f, 440f)
        r.now += 100
        r.touch(Phase.DOWN, 3, 200f, 440f)
        r.now += 33
        r.touch(Phase.UP, 1, 200f, 120f)
        r.touch(Phase.UP, 3, 200f, 440f)
        r.frames(0.4)
        assertEquals(Screen.Play(FULL_LEVEL), r.screen)
        assertEquals(kicks + 1, r.kicks()) // the ball was gone for the second
    }

    // A fourth finger that stays down: the three are a pause once it is no tap any more.
    @Test
    fun aFourthFingerHeldOnAButtonDoesNotStopThePause() {
        val r = rig()
        r.touch(Phase.DOWN, 7, 200f, 120f)
        r.together(free + (200f to 440f))
        assertEquals(Screen.Play(FULL_LEVEL), r.screen)
        r.frames(0.4)
        assertEquals(Screen.Paused(FULL_LEVEL), r.screen)
    }

    @Test
    fun theShotButtonStillKicksWithAnArrowAndAfterAPause() {
        val r = rig()
        r.together(free + (200f to 440f))
        r.choose(r.en.resume)
        repeat(2) { r.tap(9, 30f, 300f) }
        val kicks = r.kicks()
        r.together(listOf(200f to 120f, 200f to 440f))
        r.frames(0.1)
        assertEquals(kicks + 1, r.kicks())
    }
}
