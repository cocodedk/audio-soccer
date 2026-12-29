package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Offside in the full match (the tester, #226).
class OffsideTest {
    // The player has the ball 40 m up the pitch, and the last defender is at 45 m. Everybody else is near the middle.
    private fun match() = fullSetup(Team.of(5), false, seeded(1)).toWorld().also { w ->
        w.player = Vec(39.5, 15.0)
        w.ball = Vec(40.0, 15.0)
        w.hasBall = true
        w.mates.forEach { it.pos = Vec(29.0, 25.0) }
        w.rivals.forEach { it.pos = Vec(32.0, 5.0) }
        w.rivals.last().pos = Vec(45.0, 5.0)
    }

    private fun World.marksMateAt(x: Double): Boolean {
        mates.first().pos = Vec(x, 25.0)
        markOffside(by = this)
        return offside == setOf<Any>(mates.first())
    }

    @Test
    fun aTeammateBeyondTheLastDefenderAndTheBallIsOffside() {
        val w = match()
        assertTrue(w.marksMateAt(45.1))
        assertFalse(w.marksMateAt(44.9), "the defender is behind them")
        w.ball = Vec(50.0, 15.0)
        assertTrue(w.marksMateAt(50.1))
        assertFalse(w.marksMateAt(49.9), "the ball is in front of them")
        w.ball = Vec(20.0, 15.0)
        w.rivals.forEach { it.pos = Vec(10.0, 5.0) }
        assertTrue(w.marksMateAt(30.1))
        assertFalse(w.marksMateAt(29.9), "in their own half")
    }

    @Test
    fun theOpponentsAreOffsideTheOtherWay() {
        val w = match()
        w.ball = Vec(25.0, 15.0)
        w.player = Vec(15.0, 15.0)
        for ((x, off) in listOf(14.9 to true, 15.1 to false)) {
            w.rivals.first().pos = Vec(x, 25.0)
            w.markOffside(by = w.rivals.last())
            assertEquals(off, w.rivals.first() in w.offside, "$x")
        }
        w.rivals.first().pos = Vec(14.0, 25.0)
        w.markOffside(by = w.rivals.first())
        assertTrue(w.offside.isEmpty(), "but nobody by their own kick")
    }

    @Test
    fun aPassToATeammateWhoIsOffsideGivesTheOpponentAFreeKick() {
        val w = match()
        val to = Vec(50.0, 25.0)
        w.mates.first().pos = to
        w.rivals.forEach { it.pos = Vec(5.0, 5.0) }
        val events = step(w, DT, arrows("Right"), Strike(passes = true)).toMutableList()
        assertEquals(setOf<Any>(w.mates.first()), w.offside)
        while (events.none { it is Event.Out } && w.t < 5) events += step(w, DT, Vec.ZERO)
        val out = events.ofType<Event.Out>().single()
        assertTrue(out.restart == Restart.FREE_KICK && !out.ours && out.offside)
        assertTrue(!w.hasBall && dist(Vec(out.x, out.y), to) < 3)
    }

    @Test
    fun anOpponentWhoIsOffsideGivesThePlayerAFreeKick() {
        val h = GameHarness(team = Team.of(5))
        h.game.startLevel(FULL_LEVEL)
        h.tick(0.1, UP)
        val w = h.world
        w.hasBall = false
        w.ball = Vec(20.0, 25.0)
        w.offside = setOf(w.rivals.first().also { it.pos = w.ball })
        h.game.update(0.05, Vec.ZERO)
        assertTrue(h.world !== w && h.world.hasBall && h.world.taking == Restart.FREE_KICK)
        assertTrue(h.texts().last().startsWith("Offside. Free kick for you."))
    }

    @Test
    fun whoeverTouchesTheBallFirstEndsIt() {
        val w = match()
        val mate = w.mates.first()
        val events = mutableListOf<Event>()
        w.offside = setOf(mate)
        assertFalse(w.isOffside(w.rivals.first(), events) || w.isOffside(mate, events))
        assertTrue(events.isEmpty())
    }

    @Test
    fun whoChangesPlacesTakesTheMarkAlong() {
        val w = match()
        val (one, other) = w.mates
        w.offside = setOf(one, other)
        w.swapOffside(one)
        assertEquals(setOf(w, other), w.offside)
        w.swapOffside(one)
        assertEquals(setOf<Any>(one, other), w.offside)
    }

    @Test
    fun fromAThrowInACornerAndAGoalKickNobodyIsOffside() {
        for (restart in Restart.entries) {
            val w = restart(match(), Event.Out(restart, ours = true, 40.0, 0.0), Always(0.5))
            w.mates.forEach { it.pos = Vec(29.0, 25.0) }
            w.rivals.forEach { it.pos = Vec(5.0, 5.0) }
            w.ball = Vec(40.0, 15.0)
            assertEquals(restart == Restart.FREE_KICK, w.marksMateAt(50.0), "$restart")
            assertTrue(w.marksMateAt(50.0), "but from the next kick")
        }
        assertFalse(restart(match(), Event.Out(Restart.GOAL_KICK, ours = false, PITCH_L, 10.0), Always(0.5)).offsideExempt, "the keeper kicks")
        val w = restart(match(), Event.Out(Restart.THROW_IN, ours = true, 40.0, 0.0), Always(0.5))
        assertTrue(w.offsideExempt)
        w.isOffside(w, mutableListOf())
        assertFalse(w.offsideExempt, "until somebody has the ball")
    }

    @Test
    fun theFrontLineRunsToTheLastDefenderAndPastHim() {
        val w = match()
        val front = Team.of(5).places().single { it.front }
        val at = placeAt(front, w.ball)
        fun defendersAt(x: Double) = w.rivals.forEach { it.pos = Vec(x, 5.0) }
        fun runs(ours: Boolean = true) = (0..700).map { w.t = it / 100.0; w.runTo(front, ours).x }
        w.lastOurs = true
        defendersAt(at.x + 4)
        assertEquals(at.x + 1, runs().min(), 0.01)
        assertEquals(at.x + 7, runs().max(), 0.01)
        defendersAt(at.x + 20)
        assertTrue(runs().all { it == (at.x + 8).coerceAtMost(PITCH_L - INSIDE) }, "no further than this")
        w.lastOurs = false
        assertTrue(runs().all { it == at.x }, "the opponents have the ball")
        w.mates.forEach { it.pos = Vec(20.0, 25.0) }
        val theirs = front.mirrored()
        assertTrue(w.runTo(theirs, ours = false).x < placeAt(theirs, w.ball).x, "they run the other way")
    }
}
