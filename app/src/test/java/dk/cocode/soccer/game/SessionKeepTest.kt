package dk.cocode.soccer.game

import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.Part
import dk.cocode.soccer.core.sim.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A full match left in a pause is kept on the phone, and the main menu begins with it (the tester, #280).
class SessionKeepTest {
    private val nearlyOver = KeptMatch(7, 10, 2, 1, time = 630.0, Part.ADDED, ends = 630.5, ours = true)
    private val item = "Go on with your match: 7 against 7. You 2, opponent 1. Added time: 1 second left."

    private fun Rig.playToTheEnd() {
        repeat(20) {
            session.steer(Vec(1.0, 0.0))
            frames(0.5)
        }
    }

    @Test
    fun everyPauseKeepsTheMatchAndTheMenuBeginsWithIt() {
        val r = Rig()
        r.choose(r.en.full(5, 5))
        r.beginRound()
        assertNull(r.prefs.keptMatch.value)
        r.session.steer(Vec(1.0, 0.0))
        r.frames(5.0)
        r.session.foreground(false) // a call, after which the phone may close the app
        val kept = checkNotNull(r.prefs.keptMatch.value)
        assertEquals(5.0, kept.time, 0.1)
        r.session.foreground(true)
        r.choose(r.en.leaveMatch)
        assertEquals("Go on with your match: 5 against 5. ${kept.standing(r.game)}", r.items.first())
        assertTrue(kept.standing(r.game), kept.standing(r.game).endsWith("2 minutes 25 seconds left in the first half."))
    }

    @Test
    fun itGoesOnAsItWasAndIsGoneOnceItIsOver() {
        val r = Rig(kept = nearlyOver)
        r.choose(item)
        r.beginRound()
        assertTrue(r.spoken.last(), r.spoken.last().startsWith("The match goes on. You have the ball. You 2, opponent 1. "))
        assertEquals(6, checkNotNull(r.session.pitch.value).rivals.size)
        assertEquals(7 to 10, r.prefs.teamSizeNow() to r.prefs.matchMinutes.value)
        r.playToTheEnd()
        assertEquals("Match over. You won 2 to 1.", (r.screen as Screen.Summary).result.summary)
        assertNull(r.prefs.keptMatch.value)
        r.choose(r.en.backToMenu)
        assertFalse(r.items.any { it.startsWith("Go on") })
    }

    @Test
    fun aMatchGivenUpIsNotKeptEitherAndAnotherMatchThatEndsLeavesTheKeptOne() {
        val r = Rig(kept = nearlyOver)
        r.choose(r.en.full(5, 5))
        r.beginRound()
        r.session.steer(Vec(1.0, 0.0))
        r.frames(1.0)
        assertEquals(nearlyOver, r.prefs.keptMatch.value)
        r.pause()
        assertEquals(5, r.prefs.keptMatch.value?.size) // the match left last is the one that is kept
        r.choose(r.en.giveUp)
        r.pause() // in the moment before the summary
        assertNull(r.prefs.keptMatch.value)
    }

    @Test
    fun withTheScreenReaderOnItGoesOnAfterTheHandOver() {
        val r = Rig(kept = nearlyOver, readerOn = true)
        r.choose(item)
        assertTrue(r.screen is Screen.HandOver)
        r.reader.on.value = false
        r.beginRound()
        assertTrue(r.spoken.any { it.startsWith("The match goes on.") })
    }
}
