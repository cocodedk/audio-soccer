package dk.cocode.soccer.game

import dk.cocode.soccer.core.sim.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The full match (#152): its item on the main menu, the setting for how many are on each side, and that the match has as many.
class SessionFullMatchTest {
    @Test
    fun theSettingStepsThroughTheSizesAndTheMatchHasAsMany() {
        val r = Rig()
        r.choose(r.en.settings)
        for ((from, to) in listOf(5 to 7, 7 to 9, 9 to 11, 11 to 3)) {
            r.choose(r.en.teamSize(from))
            assertEquals(to, r.prefs.teamSizeNow())
            assertEquals(r.en.teamSize(to), r.spoken.last())
        }
        r.choose(r.en.backToMenu)
        r.choose(r.en.full(3, 5))
        r.beginRound()
        val pitch = checkNotNull(r.session.pitch.value)
        assertEquals(2 to 1, pitch.rivals.size to pitch.mates.size) // the player and the goalkeepers are the others
    }

    @Test
    fun theSettingStepsThroughTheLengthsAndTheMatchSaysIt() {
        val r = Rig()
        r.choose(r.en.settings)
        for ((from, to) in listOf(5 to 10, 10 to 20, 20 to 30, 30 to 60, 60 to 90, 90 to 5, 5 to 10)) {
            r.choose(r.en.matchLength(from))
            assertEquals(to, r.prefs.matchMinutes.value)
            assertEquals(r.en.matchLength(to), r.spoken.last())
        }
        r.choose(r.en.backToMenu)
        r.choose(r.en.full(5, 10))
        r.beginRound()
        assertTrue(r.spoken.any { it.startsWith("5 against 5. You have 10 minutes, in two halves.") })
    }

    @Test
    fun afterAChangeOfPlayerTheCallsStartOverFromWhereThePlayerIsNow() {
        val r = Rig()
        r.choose(r.en.full(5, 5))
        r.beginRound()
        r.session.steer(Vec(-1.0, 0.0)) // away from the ball, until a teammate or an opponent has it
        r.frames(12.0)
        assertTrue(r.log.any { it == "event Change" })
    }
}
