package dk.cocode.soccer.game

import dk.cocode.soccer.core.game.FULL_LEVEL
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// How the player's team stands in the full match (#198, #200): from Settings, and from the pause menu of that match.
class SessionTacticsTest {
    @Test
    fun theItemsStepSayTheChoiceAndKeepItForThatSize() {
        val r = Rig()
        r.choose(r.en.settings)
        r.choose(r.en.yourTeam)
        assertEquals("System, from defence to attack: 1 2 1", r.spoken.last())
        r.choose(r.en.system(listOf(1, 2, 1), false))
        assertEquals("System, from defence to attack: 2 2", r.spoken.last())
        r.choose(r.en.stayBack(0))
        assertEquals("Players who stay in the defending third: 1", r.spoken.last())
        r.choose(r.en.stayForward(0))
        assertEquals("Players who stay in the attacking third: 1", r.spoken.last())
        assertEquals(Team(listOf(2, 2), back = 1, forward = 1), r.prefs.teamNow(5))
        r.choose(r.en.tackles(Tackles.MEDIUM))
        assertEquals("Tackles, yours and your opponents': very strong" to Tackles.VERY_STRONG, r.spoken.last() to r.prefs.tacklesNow())
        assertTrue(r.session.back())
        assertEquals(Screen.Settings, r.screen)
        r.choose(r.en.teamSize(5))
        r.choose(r.en.yourTeam)
        assertEquals(r.en.system(listOf(2, 3, 1), false), r.items.first())
        r.choose(r.en.settings)
        assertEquals(Screen.Settings, r.screen)
    }

    @Test
    fun chosenInThePauseOfAFullMatchTheTeamGoesToItsNewPlaces() {
        val r = Rig()
        r.choose(r.en.full(5, 5))
        r.beginRound()
        r.session.steer(Vec(-1.0, 0.0))
        r.frames(0.2)
        r.pause()
        r.choose(r.en.yourTeam)
        repeat(3) { r.choose(r.en.stayBack(it)) }
        r.choose(r.en.resume)
        assertEquals(Screen.Play(FULL_LEVEL), r.screen)
        r.session.steer(Vec.ZERO)
        r.frames(6.0)
        r.pause()
        r.choose(r.en.yourTeam)
        assertTrue(r.en.stayBack(3) in r.items)
        assertTrue(r.session.back())
        assertTrue(r.session.pitch.value!!.mates.count { it.x <= 21 } >= 2)
        r.pause()
        r.choose(r.en.backToMenu)
        r.start(2)
        r.pause()
        assertFalse(r.en.yourTeam in r.items)
    }
}
