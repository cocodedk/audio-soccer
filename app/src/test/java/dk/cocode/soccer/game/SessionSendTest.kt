package dk.cocode.soccer.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// A round sent to us by email (#79): only the one the player chooses, and only when they choose it.
class SessionSendTest {
    // Level 1 played through, with a tap at the start of each round at a height of its own: first, first + 1 and first + 2.
    private fun Rig.playTapping(first: Int): Screen.Summary {
        var y = first
        return findThreeBalls { tap(1, 100f, (y++).toFloat()) }
    }

    private fun taps(text: String) = text.lines().filter { "DOWN" in it }.map { it.substringAfter("DOWN ").substringBefore(" at") }

    @Test
    fun onlyTheRoundChosenIsWrittenInTheEmail() {
        val r = Rig()
        val summary = r.playTapping(200)
        assertTrue(r.mail.sent.isEmpty())
        r.choose(r.en.sendRound(2))
        val (title, text) = r.mail.sent.single()
        assertEquals("level 1, round 2", title)
        val lines = text.lines()
        assertEquals(listOf("", "", summary.result.rounds[1].toString(), "the phone, buttons []"), lines.take(4)) // room for a note first
        assertEquals(listOf("100.0 201.0"), taps(text)) // the second round's log, not another's
        assertEquals(1, lines.count { it.endsWith("Take") })
        assertTrue(lines.any { " run " in it } && lines.any { " player " in it && " ball " in it })
        r.choose(r.en.sendRound(3)) // still on the summary: another can be sent
        assertEquals(listOf("100.0 202.0"), taps(r.mail.sent.last().second))
    }

    @Test
    fun aRoundCanBeCopiedInsteadAndIsTheSameText() {
        val r = Rig()
        r.playTapping(200)
        r.choose(r.en.sendRound(2))
        r.choose(r.en.copyRound(2))
        r.frames(0.1)
        assertEquals(r.mail.sent, r.mail.copied)
        assertEquals(r.en.copied, r.spoken.last())
    }

    // With a screen reader on the game says nothing itself, so the email side shows the words, for the reader to say.
    @Test
    fun withNoEmailAppThePlayerIsToldWithAScreenReaderOrWithout() {
        val r = Rig(emailApp = false)
        r.findThreeBalls()
        r.choose(r.en.sendRound(1))
        r.frames(0.1)
        assertEquals(r.en.noMail, r.spoken.last())
        val said = r.spoken.size
        r.reader.on.value = true
        r.choose(r.en.sendRound(1))
        r.frames(0.1)
        assertEquals(said, r.spoken.size)
        assertEquals(listOf(r.en.noMail, r.en.noMail), r.mail.refused)
    }

    // So that a player whose game paused by itself can send us why (#249).
    @Test
    fun theLogSaysWhatPausedTheRound() {
        val r = Rig()
        val pauses = listOf<() -> Unit>({ r.pause() }, { r.session.back() }, { r.session.foreground(false) }).iterator() // one in each round
        val logs = r.findThreeBalls {
            pauses.next()()
            r.session.foreground(true)
            r.choose(r.en.resume)
        }.logs
        assertEquals(listOf("FINGERS", "BACK", "AWAY"), logs.flatMap(String::lines).filter { "paused by" in it }.map { it.substringAfter("paused by ") })
    }

    @Test
    fun aScreenReaderThatComesOnIsNotTakenForAnotherApp() { // in the log (#259)
        val r = Rig()
        val logs = r.findThreeBalls {
            r.reader.on.value = true
            r.reader.on.value = false
            r.choose(r.en.resume)
        }.logs
        assertEquals(List(3) { "READER" }, logs.flatMap(String::lines).filter { "paused by" in it }.map { it.substringAfter("paused by ") })
    }

    @Test
    fun aLevelStartedAgainStartsNewLogs() {
        val r = Rig()
        r.playTapping(200)
        r.choose(r.en.backToMenu)
        assertEquals(listOf("100.0 300.0", "100.0 301.0", "100.0 302.0"), r.playTapping(300).logs.flatMap(::taps))
    }
}
