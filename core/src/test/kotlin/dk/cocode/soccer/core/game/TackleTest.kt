package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Tackles, fouls and free kicks in the full match (the tester, #225).
class TackleTest {
    private val s = gameStrings(Lang.EN)

    // An opponent runs at the player's goal with the ball, the player ahead of him or behind; every draw is that one.
    private fun world(draw: Double, ahead: Double = -2.0, tackling: Boolean = true): World =
        fullSetup(Team.of(5), rivalStarts = true, Always(draw)).toWorld().also { w ->
            val foe = w.rivals.single { it.hasBall }
            foe.pos = Vec(30.0, 15.0)
            w.ball = Vec(29.5, 15.0)
            w.player = Vec(w.ball.x + ahead, 15.0)
            w.mates.forEach { it.pos = Vec(5.0, 3.0) }
            checkNotNull(w.control).tackling = tackling
        }

    private fun events(w: World) = mutableListOf<Event>().also { tackle(w, it) }

    @Test
    fun aTackleWinsTheBallFromFurtherAway() {
        val w = world(0.6)
        val out = events(w)
        assertTrue(out.has<Event.Tackle>() && w.hasBall && !w.rivalsHaveBall)
        assertTrue(dist(w.player, w.ball) < 0.6)
        val take = out.filterIsInstance<Event.Take>().single()
        assertEquals("Good tackle!", gotLine(take, duel = true, s).text) // the tester, #238
        assertEquals("Got the ball", gotLine(Event.Take(1.0, 2.0), duel = true, s).text)
    }

    @Test
    fun itCanMissOrBeAFoulAndFromBehindMoreOften() {
        val missed = world(0.9)
        assertEquals(listOf("Tackle"), events(missed).map { it.name })
        assertTrue(missed.rivalsHaveBall && missed.rest > 0)
        assertTrue(events(missed).isEmpty(), "not again at once")
        assertEquals(listOf(Event.Out(Restart.FREE_KICK, false, 29.5, 15.0)), events(world(0.7)).drop(1))
        assertEquals(listOf(Event.Out(Restart.FREE_KICK, false, 29.5, 15.0)), events(world(0.7, ahead = 2.0)).drop(1))
        assertTrue(events(world(0.4, ahead = 2.0)).has<Event.Take>())
    }

    // The tester, #239: the same draw, and from the same place.
    @Test
    fun aStrongerTackleReachesFurtherAndWinsMoreButIsMoreOftenAFoul() {
        fun how(tackles: Tackles, draw: Double, ahead: Double = -1.5) =
            events(world(draw, ahead).also { checkNotNull(it.control).tackles = tackles }).lastOrNull()?.name
        assertEquals(listOf("Tackle", "Take", "Take"), Tackles.entries.map { how(it, 0.6) })
        assertEquals(listOf("Tackle", "Tackle", "Out"), Tackles.entries.map { how(it, 0.9) })
        assertEquals(listOf(null, null, "Take"), Tackles.entries.map { how(it, 0.1, ahead = -2.3) })
    }

    @Test
    fun theOpponentsGoAlongAndAChoiceInThePauseCountsAtOnce() {
        fun takes(tackles: Tackles, draw: Double): Boolean {
            val w = fullSetup(Team.of(5), false, seeded(1)).toWorld().also { checkNotNull(it.control).tackles = tackles }
            w.rivals = listOf(Rival(w.ball, Draws(draw, 0.9), home = w.rivals.first().home))
            return step(w, DT).has<Event.RivalTake>()
        }
        assertEquals(listOf(false, true, true), Tackles.entries.map { takes(it, 0.38) })
        assertEquals(listOf(false, false, true), Tackles.entries.map { takes(it, 0.43) })
        val h = GameHarness(team = Team.of(5)).apply { game.startLevel(FULL_LEVEL) }
        h.game.pause()
        h.tackles = Tackles.GENTLE
        h.game.resume()
        assertEquals(Tackles.GENTLE, checkNotNull(h.world.control).tackles)
    }

    @Test
    fun nobodyTacklesUnaskedOrFromFurtherAwayOrWithoutAnOpponentOnTheBall() {
        assertTrue(events(world(0.1, tackling = false)).isEmpty())
        assertTrue(events(world(0.1, ahead = -2.6)).isEmpty())
        assertTrue(events(world(0.1).also { w -> w.rivals.forEach { it.hasBall = false } }).isEmpty())
        assertTrue(events(duelSetup(rivalStarts = true, Always(0.1)).toWorld().also { it.player = Vec(it.ball.x - 2, it.ball.y) }).isEmpty())
    }

    @Test
    fun someOfTheOpponentsFailedTriesAreFouls() {
        fun tried(before: World, vararg draws: Double): List<Event> {
            before.rivals = listOf(Rival(before.ball, Draws(*draws), home = before.rivals.first().home))
            return step(before, DT)
        }
        fun full() = fullSetup(Team.of(5), false, seeded(1)).toWorld()
        val e = tried(full(), 0.9, 0.05).ofType<Event.Out>().single()
        assertEquals(Restart.FREE_KICK to true, e.restart to e.ours)
        assertFalse(tried(full(), 0.9, 0.5).has<Event.Out>())
        assertFalse(tried(duelSetup(false, seeded(1)).toWorld(), 0.9, 0.05).has<Event.Out>())
    }

    @Test
    fun aFreeKickIsTakenWhereTheFoulWasButNotTooNearToAGoal() {
        val before = world(0.8)
        fun at(x: Double, y: Double, ours: Boolean) = restart(before, Event.Out(Restart.FREE_KICK, ours, x, y), seeded(1))
        assertEquals(Vec(25.0, 12.0), at(25.0, 12.0, true).ball)
        assertEquals(listOf(Vec(11.0, 1.0), Vec(49.0, 29.0)), listOf(at(2.0, 0.2, false).ball, at(59.0, 30.0, true).ball))
        assertTrue(at(25.0, 12.0, true).hasBall && at(25.0, 12.0, false).rivalsHaveBall)
        assertEquals("Foul. Free kick for you.", outLine(Event.Out(Restart.FREE_KICK, true, 1.0, 1.0), false, s))
        assertEquals("Foul. Free kick for your opponent.", outLine(Event.Out(Restart.FREE_KICK, false, 1.0, 1.0), false, s))
    }

    @Test
    fun theButtonHeldStartsTheTacklesAndHeldAgainItEndsThem() {
        val h = GameHarness(team = Team.of(5)).apply { game.startLevel(FULL_LEVEL) }
        fun tackling() = checkNotNull(h.world.control).tackling
        assertFalse(tackling())
        h.world.hasBall = false // with the ball a short press is a long pass (#54)
        h.game.action(Action.TACKLE)
        assertEquals("Tackles on" to true, h.texts().last() to tackling())
        h.game.action(Action.DEFEND)
        assertEquals("Everybody back" to true, h.texts().last() to tackling()) // the tester, #245
        h.game.action(Action.TACKLE)
        assertEquals("Tackles off" to false, h.texts().last() to tackling())
        h.game.action(Action.TACKLE)
        h.tick(0.1, UP)
        h.world.hasBall = false
        h.world.ball = Vec(30.0, 0.1)
        h.world.ballVel = Vec(0.0, -10.0)
        val before = h.world
        h.tick(0.1, UP)
        assertTrue(h.world !== before && tackling(), "they go on after a throw-in")
        h.game.startLevel(FULL_LEVEL)
        assertFalse(tackling(), "a new match begins without")
    }
}
