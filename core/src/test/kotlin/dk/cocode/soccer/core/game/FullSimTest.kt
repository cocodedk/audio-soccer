package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.cues.SideWord
import dk.cocode.soccer.core.cues.dirOf
import dk.cocode.soccer.core.cues.lineUpWord
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.dist
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val FRAME = 1.0 / 60
private const val DELAY = 36 // frames after which the player acts on a word
private const val MATCHES = 4 // enough to see that both sides score; 12 or more to measure

// Whole matches at each size (#152), played as in DuelSimTest by a simulated player who follows the spoken words, passes when an
// opponent is near and shoots at the goal.
class FullSimTest {
    private class Sums(var mine: Int = 0, var theirs: Int = 0, var changes: Int = 0, var near: Double = 0.0, var frames: Int = 0, var had: Int = 0) {
        override fun toString() = "%d:%d in %d matches, %.1f changes a minute, %.1f players within 10 m, the ball %.0f%% of the time"
            .format(mine, theirs, MATCHES, changes / (frames * FRAME / 60), near / frames, 100.0 * had / frames)
    }

    private fun play(size: Int, seed: Int, sums: Sums) {
        val h = GameHarness(seed, team = Team.of(size))
        h.game.startLevel(FULL_LEVEL)
        val heard = ArrayDeque<SideWord>()
        var word: SideWord? = null
        var frames = 0
        while (h.done.isEmpty() && frames++ < 60_000) {
            val w = h.world
            if (h.game.waitsForTap) h.game.action(Action.KICK) // the second half (#277)
            word = lineUpWord(w.player, w.ball, word).also(heard::addLast)
            val late = if (heard.size > DELAY) heard.removeFirst() else SideWord.AHEAD
            val dir = if (w.hasBall) withBall(h, w) else dirOf.getValue(late)
            sums.changes += h.game.update(FRAME, dir).count { it is Event.Change }
            sums.near += (w.rivals.map { it.pos } + w.mates.map { it.pos }).count { dist(it, w.player) < 10 }
            if (w.hasBall) sums.had++
        }
        sums.frames += frames
        val s = h.done.single().rounds.single()
        sums.mine += s.goals
        sums.theirs += s.conceded
    }

    private fun withBall(h: GameHarness, w: World): Vec {
        fun kick(side: SideWord) = dirOf.getValue(side).also { h.game.action(Action.KICK) }
        val free = listOf(SideWord.LEFT, SideWord.RIGHT).firstOrNull { w.control?.receiver(w, dirOf.getValue(it)) != null }
        return when {
            w.setPiece -> kick(SideWord.AHEAD)
            w.ball.x > 50 -> kick(SideWord.RIGHT) // across the keeper
            free != null && w.rivals.any { dist(it.pos, w.player) < 4 } -> kick(free)
            w.player.y < 12.2 -> dirOf.getValue(SideWord.RIGHT)
            w.player.y > 13.8 -> dirOf.getValue(SideWord.LEFT)
            else -> dirOf.getValue(SideWord.AHEAD)
        }
    }

    @Test
    fun atEverySizeBothSidesScore() {
        val sums = TEAM_SIZES.associateWith { size -> Sums().also { s -> (1..MATCHES).forEach { play(size, it, s) } } }
        println(sums.entries.joinToString("\n") { "FULL ${it.key}: ${it.value}" })
        assertTrue(sums.values.all { it.mine > 0 && it.theirs > 0 }, "$sums")
    }
}
