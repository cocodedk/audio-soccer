package dk.cocode.soccer.core.cues

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.fullSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// In the full match no word says where the ball is or the way to line up (#193); the thirds and the boards are still named.
class CuesFullMatchTest {
    private fun said(w: World, headphones: Boolean): List<String> {
        val h = SpeechHarness(headphones = headphones)
        w.player = Vec(30.0, 15.0)
        w.hasBall = false
        w.ball = Vec(40.0, 5.0)
        h.cues.reset(w)
        for ((player, ball) in listOf(30.0 to 40.0, 30.0 to 20.0, 45.0 to 20.0)) {
            w.player = Vec(player, 15.0)
            w.ball = Vec(ball, 5.0)
            h.cues.update(w)
            h.finishAll()
            h.t += 5000
        }
        w.player = Vec(45.0, 1.0)
        h.cues.update(w)
        h.finishAll()
        w.hasBall = true
        w.player = Vec(30.0, 5.0)
        h.cues.reset(w)
        h.cues.update(w)
        h.finishAll()
        return h.spoken
    }

    @Test
    fun onlyThePlaceOnThePitchIsSaid() {
        for (headphones in listOf(true, false)) {
            assertEquals(listOf("Attacking third", "left board"), said(fullSetup(Team.of(5), rivalStarts = false, seeded(1)).toWorld(), headphones))
            assertTrue("left" in said(duelSetup(rivalStarts = false, seeded(1), team = true).toWorld(), headphones))
        }
    }
}
