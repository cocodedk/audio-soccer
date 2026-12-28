package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.game.MATCH_LEVEL
import dk.cocode.soccer.core.input.PlayInput
import dk.cocode.soccer.core.sim.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FRAME = 1.0 / 60
private const val LONGEST = 40_000 // frames: far more than the match, its pauses and the way back to the ball take

// The match (#40) as it is played: opened from Home, goals that do not end it, and its record on the menu afterwards.
class SessionMatchTest {
    // Runs up the pitch a little to the side of the keeper and shoots; goes after the ball when it is lost.
    private fun Rig.playOn() {
        val p = session.pitch.value ?: return frames(FRAME)
        when {
            !p.hasBall -> steerToward(p.ball)
            p.player.x < 48 -> steerToward(Vec(50.0, 16.6))
            else -> session.play(PlayInput.KICK)
        }
        frames(FRAME)
    }

    @Test
    fun aWholeMatchIsPlayedWithItsGoalsInOneLogAndItsRecordOnTheMenu() {
        val r = Rig()
        r.choose(r.en.match)
        r.beginRound()
        repeat(LONGEST) { if (r.screen is Screen.Play) r.playOn() }
        val summary = r.screen as Screen.Summary
        val goals = summary.result.rounds.single().goals
        assertEquals(MATCH_LEVEL, summary.result.level)
        assertTrue("$goals goals", goals > 1)
        assertTrue(summary.logs.single().lines().count { it.endsWith("Goal") } in 1..goals) // a long log keeps its end (#236)
        assertEquals("Match over: $goals goals. New record: $goals goals.", summary.result.summary)
        r.choose(r.en.backToMenu)
        assertEquals("${r.en.match}. Best $goals goals.", r.items[3])
    }

    // One against one stands still until the player's move: no ticking ball and no calls until then (the tester, #149),
    // only the goal, since the ball is theirs (#216).
    @Test
    fun aMatchWithAnOpponentIsQuietUntilThePlayerMoves() {
        val r = Rig()
        r.choose(r.en.duel)
        r.beginRound()
        val said = r.spoken.size
        fun others() = r.sink.plays.count { it != Sound.CHIME }
        val played = others()
        r.sink.crowd = 0.3 // the cheer of a goal just before
        r.frames(4.0)
        assertEquals(0.045, r.sink.crowd, 0.0)
        assertEquals(said to played, r.spoken.size to others())
        assertTrue(Sound.CHIME in r.sink.plays)
        r.session.steer(Vec(1.0, 0.0))
        r.frames(1.0)
        assertTrue(others() > played)
    }
}
