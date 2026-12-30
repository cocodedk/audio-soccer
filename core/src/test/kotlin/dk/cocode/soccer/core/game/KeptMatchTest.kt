package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// A full match that is left in a pause and goes on later (#280).
class KeptMatchTest {
    private val match = KeptMatch(5, 5, 2, 1, time = 200.25, Part.SECOND, ends = 310.0, ours = false)

    private fun playing() = GameHarness().also {
        it.game.startLevel(FULL_LEVEL)
        it.tick(1.0, DOWN)
    }

    private fun GameHarness.left(): KeptMatch? {
        game.pause()
        return game.kept.also { game.resume() }
    }

    @Test
    fun itIsOneLineOfTextAndBack() {
        assertEquals(match, KeptMatch.decode(match.encode()))
        val wrong = listOf(null, "", "5 5 2 1", match.copy(size = 4).encode(), match.copy(minutes = 7).encode(), match.encode().replace("SECOND", "THIRD")) +
            listOf(match.copy(part = Part.WHOLE), match.copy(time = Double.NaN), match.copy(ends = Double.POSITIVE_INFINITY), match.copy(time = -1.0), match.copy(conceded = -1)).map { it.encode() }
        assertTrue(wrong.all { KeptMatch.decode(it) == null })
    }

    @Test
    fun itGoesOnWithTheScoreTheTimeAndTheOneWhoHadTheBall() {
        for (ours in listOf(true, false)) {
            val h = GameHarness()
            h.game.startLevel(FULL_LEVEL, match.copy(ours = ours))
            assertEquals(ours to !ours, h.world.hasBall to h.world.rivalsHaveBall)
            assertTrue(h.game.standsStill && !h.game.waitsForTap)
            val who = if (ours) "You have" else "Your opponent has"
            assertEquals("The match goes on. $who the ball. You 2, opponent 1. 1 minute 50 seconds left in the second half.", h.texts().single())
            assertEquals(match.copy(ours = ours), h.left())
        }
    }

    @Test
    fun aHalfThatWasBegunEndsWhenItWouldHave() {
        val added = levelSpec(FULL_LEVEL).halves(5, match.copy(part = Part.ADDED, ends = 170.0))
        assertNull(added.reached(169.9, seeded(1)))
        assertEquals(Mark.HALF_TIME, added.reached(170.0, seeded(1)))
        assertEquals(320.0 to Part.SECOND, added.ends to added.part)
        val second = levelSpec(FULL_LEVEL).halves(5, match)
        assertEquals(Mark.ADDED, second.reached(310.0, seeded(1)))
        assertEquals(Mark.OVER, second.reached(second.ends, seeded(1)))
    }

    @Test
    fun whoHasTheBallNextIsKept() {
        val h = playing()
        assertEquals(true, h.left()?.ours)
        h.world.hasBall = false
        h.world.rivals.first().hasBall = true
        assertEquals(false, h.left()?.ours)
        h.world.rivals.first().hasBall = false
        h.place(Vec(20.0, 15.0), Vec(59.9, 15.0), Vec(12.0, 0.0))
        h.world.keeper = null
        h.tick(0.1)
        assertEquals("Goal!", h.texts().last())
        val kept = checkNotNull(h.left())
        assertEquals(Triple(1, 0, false), Triple(kept.goals, kept.conceded, kept.ours)) // the opponents kick off
    }

    @Test
    fun noOtherMatchIsKeptAndNoneThatIsOver() {
        val duel = GameHarness().also { it.game.startLevel(DUEL_LEVEL) }
        assertNull(duel.left())
        val over = playing()
        over.game.action(Action.GIVE_UP)
        assertNull(over.left())
    }

    @Test
    fun theTexts() {
        val fa = gameStrings(Lang.FA)
        assertEquals("مسابقه ادامه پیدا می‌کند. توپ با شماست.", fa.goesOn(true))
        assertEquals("مسابقه ادامه پیدا می‌کند. توپ با حریف است.", fa.goesOn(false))
        assertEquals("You 2, opponent 1. 1 minute 50 seconds left in the second half.", match.standing(gameStrings(Lang.EN)))
        assertFalse(match.standing(fa).any { it in '0'..'9' })
    }
}
