package dk.cocode.soccer.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// A round sent to us by email (#79): only the one the player chooses, and only when they choose it.
class SessionSendTest {
    @Test
    fun onlyTheRoundChosenIsWrittenInTheEmail() {
        val r = Rig()
        val summary = r.findThreeBalls { r.tap(1, 100f, 200f) }
        assertTrue(r.mail.sent.isEmpty())
        r.choose(r.en.sendRound(2))
        val (title, text) = r.mail.sent.single()
        assertEquals("level 1, round 2", title)
        val lines = text.lines()
        assertEquals(listOf("", "", summary.result.rounds[1].toString()), lines.take(3)) // room for a note first
        assertTrue(text, "0.0 finger 1 DOWN 100.0 200.0" in lines)
        assertEquals(1, lines.count { it.endsWith("Take") })
        assertTrue(lines.any { " run " in it } && lines.any { " player " in it && " ball " in it })
        assertTrue(r.screen is Screen.Summary) // and another round can be sent
    }

    @Test
    fun withNoEmailAppTheGameSaysSo() {
        val r = Rig(emailApp = false)
        r.findThreeBalls()
        r.choose(r.en.sendRound(1))
        r.frames(0.1)
        assertEquals(r.en.noMail, r.spoken.last())
        assertTrue(r.mail.sent.isEmpty())
    }

    @Test
    fun aLevelStartedAgainStartsNewLogs() {
        val r = Rig()
        r.findThreeBalls()
        r.choose(r.en.backToMenu)
        assertEquals(3, r.findThreeBalls().logs.size)
    }
}
