package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Throw-ins by hand, short or long (the tester, #230), and the corner line that names the player's own keeper (#229).
class ThrowInTest {
    private val short = Strike(passes = true)
    private val long = Strike(passes = false)
    private val near = Vec(33.0, 8.0)
    private val far = Vec(48.0, 20.0)
    private val behind = Vec(20.0, 6.0)

    // A throw-in of the player's from the left, 30 m from their own line, with three teammates and one opponent.
    private fun throwIn(marked: Vec = Vec(5.0, 28.0)): World {
        val before = fullSetup(Team.of(5), false, seeded(1)).toWorld()
        return restart(before, Event.Out(Restart.THROW_IN, true, 30.0, 0.0), seeded(2)).also { w ->
            assertTrue(w.throwIn && w.hasBall)
            w.mates.zip(listOf(near, far, behind)).forEach { (mate, at) -> mate.pos = at }
            w.rivals.forEach { it.pos = marked }
        }
    }

    private fun assertThrown(to: Vec, w: World, dir: Vec, strike: Strike) {
        val e = step(w, DT, dir, strike).ofType<Event.Kick>().single()
        assertTrue(e.thrown && !w.throwIn && !w.shot)
        val aim = toward(w.ball, to)
        assertEquals(1.0, (aim.x * w.ballVel.x + aim.y * w.ballVel.y) / dist(Vec.ZERO, w.ballVel), 1e-3, "$to $dir")
    }

    @Test
    fun aShortPressThrowsToTheNearestAndALongOneToTheFurthest() {
        assertThrown(near, throwIn(), Vec.ZERO, short)
        assertThrown(far, throwIn(), Vec.ZERO, long)
        assertThrown(far, throwIn().also { it.mates[2].pos = Vec(62.0 - 1, 20.0) }, Vec.ZERO, long) // over 30 m
    }

    @Test
    fun anArrowChoosesTheSide() {
        for (strike in listOf(short, long)) assertThrown(behind, throwIn(), Vec(-1.0, 0.0), strike)
        assertThrown(far, throwIn(), Vec(1.0, 0.0), long)
        assertThrown(near, throwIn(), Vec(0.0, 1.0), short)
        assertThrown(near, throwIn(), Vec(0.0, -1.0), short) // nobody stands off the pitch, so anybody
    }

    @Test
    fun whoHasRoomGoesFirstAndWithNobodyInReachTheNearestGetsIt() {
        assertThrown(behind, throwIn(marked = near), Vec.ZERO, short)
        val w = throwIn().also { it.ball = Vec(1.0, 1.0) }.also { it.player = Vec(0.5, 1.0) }
        w.mates.forEachIndexed { i, mate -> mate.pos = Vec(40.0 + 5 * i, 25.0) }
        assertThrown(Vec(40.0, 25.0), w, Vec.ZERO, long)
    }

    @Test
    fun theThrowReachesTheTeammateWhoIsThenThePlayer() {
        for (strike in listOf(short, long)) {
            val w = throwIn()
            val events = step(w, DT, kick = strike) + run(w, 4.0)
            assertTrue(events.has<Event.Change>() && w.hasBall)
        }
    }

    @Test
    fun anArrowOnlyAimsAThrowInOrACornerAndTheKickStartsPlay() {
        for ((ball, vel) in listOf(Vec(30.0, 0.1) to Vec(0.0, -10.0), Vec(59.9, 3.0) to Vec(10.0, 0.0))) {
            val h = GameHarness(team = Team.of(5)).apply { game.startLevel(FULL_LEVEL) }
            h.tick(0.1, UP)
            h.world.also { it.hasBall = false }.also { it.lastOurs = false }.also { it.ball = ball }.ballVel = vel
            h.tick(0.1, UP)
            val w = h.world
            fun places() = listOf(w.player, w.ball) + w.mates.map { it.pos } + w.rivals.map { it.pos }
            val before = places()
            assertTrue(w.setPiece)
            h.tick(0.5, UP)
            assertEquals(true to before, h.game.standsStill to places())
            h.game.action(Action.KICK, short)
            assertTrue(h.game.update(0.05, UP).has<Event.Kick>() && !h.game.standsStill)
            h.tick(0.1, UP)
            assertFalse(w.setPiece)
        }
    }

    @Test
    fun theOnlyOneOnTheSideOfTheArrowGetsItHoweverFar() {
        val w = throwIn().also { it.mates[1].pos = Vec(61.0, 20.0) }.also { it.mates[0].pos = Vec(31.0, 8.0) }
        assertThrown(Vec(61.0, 20.0), w, Vec(1.0, 0.0), short)
    }

    @Test
    fun whoLostTheBallThrowsNoMore() {
        val w = throwIn()
        w.hasBall = false
        w.rest = 1.0
        step(w, DT)
        assertFalse(w.throwIn)
    }

    @Test
    fun anOpponentThrowsToOneOfTheirsAtOnceAndAloneHeRuns() {
        val before = fullSetup(Team.of(5), false, seeded(1)).toWorld()
        val w = restart(before, Event.Out(Restart.THROW_IN, false, 30.0, 0.0), seeded(2))
        val e = step(w, DT).ofType<Event.RivalKick>().single()
        assertTrue(e.thrown && e.pass && !w.rivalsHaveBall && !w.shot)
        val alone = restart(duelSetup(false, seeded(1)).toWorld(), Event.Out(Restart.THROW_IN, false, 30.0, 0.0), seeded(2))
        assertFalse(run(alone, 0.5).has<Event.RivalKick>())
    }

    @Test
    fun theCornerLineNamesThePlayersOwnKeeper() {
        val s = gameStrings(Lang.EN)
        val pushed = Event.Out(Restart.CORNER, false, 0.0, 14.0, ownKeeper = true)
        assertEquals("Your keeper pushed it behind the goal. Corner for your opponent, on the left.", outLine(pushed, false, s))
        assertEquals("Corner for your opponent, on the left.", outLine(pushed.copy(ownKeeper = false), false, s))
        val w = fullSetup(Team.of(5), false, Always(0.1)).toWorld() // the draw of a keeper who tips it over the line
        val events = mutableListOf<Event>()
        checkNotNull(w.ownKeeper).stops(w, Vec(0.0, 14.0), 10.0, events)
        assertTrue(events.ofType<Event.Out>().single().ownKeeper)
        checkNotNull(w.keeper).stops(w, Vec(PITCH_L, 14.0), 10.0, events)
        assertFalse(events.ofType<Event.Out>().last().ownKeeper)
    }
}
