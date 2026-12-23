package dk.cocode.soccer.game

import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.dist
import org.junit.Assert.assertEquals
import org.junit.Test

// The opponent item of Settings (#127): it steps through easy, medium and hard, says each, keeps the choice, and he plays so.
class SessionStrengthTest {
    @Test
    fun theItemStepsThroughTheStrengthsAndKeepsTheChoice() {
        val r = Rig()
        r.choose(r.en.settings)
        for ((from, to) in listOf(Strength.MEDIUM to Strength.HARD, Strength.HARD to Strength.EASY, Strength.EASY to Strength.MEDIUM)) {
            r.choose(r.en.opponent(from))
            assertEquals(to, r.prefs.strengthNow())
            assertEquals(r.en.opponent(to), r.spoken.last())
        }
    }

    // How far he runs in the first second of a match.
    private fun run(strength: Strength): Double {
        val r = Rig(strength = strength)
        r.choose(r.en.duel)
        r.beginRound()
        val rival = { checkNotNull(r.session.pitch.value).rivals.single() }
        val from = rival()
        r.session.steer(Vec(-1.0, 0.0))
        r.frames(1.0)
        return dist(from, rival())
    }

    @Test
    fun theKeptStrengthIsTheOneHePlaysWith() {
        assertEquals(listOf(2.2, 3.0, 3.6), Strength.entries.map { Math.round(run(it) * 10) / 10.0 })
    }
}
