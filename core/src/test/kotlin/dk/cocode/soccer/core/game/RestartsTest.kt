package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Throw-ins, corners and goal kicks in the matches with an opponent (#138).
class RestartsTest {
    private val s = gameStrings(Lang.EN)

    private fun world(team: Boolean = false, share: Double = 0.9) = duelSetup(rivalStarts = false, Always(share), team).toWorld()

    // A shot from a place, the player's side having had the ball last or not: how play goes on when it is out.
    private fun out(from: Vec, vel: Vec, ours: Boolean, share: Double = 0.9): Pair<Restart, Boolean> {
        val w = world(share = share)
        w.hasBall = false
        w.lastOurs = ours
        w.ball = from
        w.ballVel = vel
        w.shot = true
        return run(w, 0.5).ofType<Event.Out>().first().let { it.restart to it.ours }
    }

    @Test
    fun theSideThatDidNotTouchItLastHasTheBallNext() {
        assertEquals(Restart.THROW_IN to false, out(Vec(30.0, 1.0), Vec(0.0, -KICK_SPEED), ours = true))
        assertEquals(Restart.THROW_IN to true, out(Vec(30.0, 29.0), Vec(0.0, KICK_SPEED), ours = false))
        val theirEnd = Vec(KICK_SPEED, 0.0)
        assertEquals(Restart.GOAL_KICK to false, out(Vec(58.0, 3.0), theirEnd, ours = true))
        assertEquals(Restart.CORNER to true, out(Vec(58.0, 3.0), theirEnd, ours = false))
        val ourEnd = Vec(-KICK_SPEED, 0.0)
        assertEquals(Restart.GOAL_KICK to true, out(Vec(2.0, 3.0), ourEnd, ours = false))
        assertEquals(Restart.CORNER to false, out(Vec(2.0, 3.0), ourEnd, ours = true))
    }

    @Test
    fun someSavesGoBehindForACornerOnTheLineAndAwayFromIt() {
        assertEquals(Restart.CORNER to true, out(Vec(58.0, 15.0), Vec(KICK_SPEED, 0.0), ours = true, share = 0.1))
        val w = world(share = 0.1)
        w.hasBall = false
        checkNotNull(w.keeper).pos = Vec(55.0, 15.0)
        w.ball = Vec(50.0, 15.0)
        w.ballVel = Vec(KICK_SPEED, 0.0)
        w.shot = true
        val events = run(w, 0.5)
        assertTrue(events.has<Event.Save>())
        assertEquals(Event.Out(Restart.CORNER, true, 60.0, 15.0), events.ofType<Event.Out>().first())
    }

    @Test
    fun withoutAnOpponentTheBoardsKeepTheBallInPlay() {
        val w = setupRound(2, seeded(1)).toWorld()
        w.hasBall = false
        w.ball = Vec(30.0, 1.0)
        w.ballVel = Vec(0.0, -KICK_SPEED)
        val events = run(w, 0.5)
        assertTrue(events.has<Event.Board>() && !events.has<Event.Out>())
    }

    private fun after(e: Event.Out, w: World = world(team = true)) = restart(w, e, seeded(2))

    @Test
    fun oneHasTheBallThereAndEverybodyElseStandsBack() {
        for (restart in Restart.entries) for (ours in listOf(true, false)) for (y in listOf(0.0, PITCH_W)) {
            val byKeeper = restart == Restart.GOAL_KICK && !ours
            val ownEnd = (restart == Restart.GOAL_KICK) == ours
            val w = after(Event.Out(restart, ours, if (ownEnd) 0.0 else PITCH_L, y))
            assertEquals(ours, w.hasBall)
            assertEquals(if (ours || byKeeper) 0 else 1, w.rivals.count { it.hasBall })
            assertEquals(byKeeper, w.keeperHolds)
            val others = w.rivals.filter { !it.hasBall }.map { it.pos } + w.mates.single().pos + if (w.hasBall) emptyList() else listOf(w.player)
            assertTrue(others.all { dist(it, w.ball) >= 5.9 && it.x in 0.0..PITCH_L && it.y in 0.0..PITCH_W }, "$restart $ours $others")
        }
    }

    @Test
    fun atAGoalKickTheirKeeperKicksItToTheMiddle() {
        val w = after(Event.Out(Restart.GOAL_KICK, false, PITCH_L, 3.0))
        assertFalse(run(w, 1.6).ofType<Event.Clear>().single().own)
        assertTrue(w.ballVel.x < 0)
    }

    // The tester's wish (#215): he tries his strongest shots there.
    @Test
    fun aGoalKickOfThePlayersIsTheirs() {
        val w = after(Event.Out(Restart.GOAL_KICK, true, 0.0, 3.0))
        assertTrue(w.hasBall && !w.keeperHolds && w.ball == Vec(6.0, PITCH_W / 2))
        assertTrue(step(w, DT, kick = Strike(speed = 22.0, passes = false)).has<Event.Kick>())
        assertTrue(w.ballVel.x > 21)
    }

    @Test
    fun aKickFromACornerGoesToTheTeammateInFrontOfTheGoal() {
        val w = after(Event.Out(Restart.CORNER, true, PITCH_L, 0.0))
        w.rivals.forEach { it.pos = Vec(5.0, 5.0) }
        assertTrue(step(w, DT, kick = Strike()).has<Event.Kick>())
        assertTrue(run(w, 2.5).has<Event.MateTake>())
    }

    @Test
    fun anArrowHeldAtACornerOnlyAimsAndAloneThereIsNoCross() {
        val w = after(Event.Out(Restart.CORNER, true, PITCH_L, 0.0))
        val from = w.player to w.ball
        w.rivals.forEach { it.pos = Vec(5.0, 5.0) }
        run(w, 0.3, arrows("Right"))
        assertNotNull(w.cross)
        assertEquals(from, w.player to w.ball)
        val lost = after(Event.Out(Restart.CORNER, true, PITCH_L, 0.0))
        lost.hasBall = false
        step(lost, DT)
        assertNull(lost.cross)
        assertNull(after(Event.Out(Restart.CORNER, true, PITCH_L, 0.0), world()).cross)
        assertNull(after(Event.Out(Restart.CORNER, false, 0.0, 0.0)).cross)
    }

    @Test
    fun theGameSaysWhoseItIsAndWaitsForThePlayer() {
        val h = GameHarness().apply { game.startLevel(DUEL_LEVEL) }
        h.tick(0.1, UP)
        val before = h.world
        before.hasBall = false
        before.rivals.single().pos = Vec(40.0, 28.0)
        before.ball = Vec(30.0, 0.5)
        before.ballVel = Vec(0.0, -KICK_SPEED)
        h.game.update(0.05, Vec.ZERO)
        assertEquals("Throw-in for your opponent, on the left. You 0, opponent 0. 5 minutes left.", h.texts().last())
        assertTrue(h.world !== before && h.world.rivalsHaveBall)
        val still = h.world.rivals.single().pos
        val time = h.game.time
        h.tick(1.0)
        assertEquals(still to time, h.world.rivals.single().pos to h.game.time)
        h.tick(0.5, UP)
        assertFalse(still == h.world.rivals.single().pos)
    }

    // The tester gets ready for the side before he runs (#165). With a teammate to cross to, the kick goes to him.
    @Test
    fun aCornerOfThePlayersEndsWithTheWayToTheGoal() {
        val e = Event.Out(Restart.CORNER, true, PITCH_L, 0.0)
        fun text(e: Event.Out, team: Boolean) = after(e, world(team)).let { outText(DUEL_LEVEL, RoundStats(0.0, false), e, it, s) }
        assertEquals("Corner for you, on the left. You 0, opponent 0. 5 minutes left. Goal, 16 metres, move 10 metres right.", text(e, team = false))
        assertTrue(text(e, team = true).endsWith("left."))
        assertTrue(text(e.copy(restart = Restart.THROW_IN, x = 50.0), team = false).endsWith("left."))
    }

    // He runs and shoots along the line from the corner to the player's goal, so that is where to be (#173).
    @Test
    fun aCornerOfTheOpponentsEndsWithTheWayIntoTheShot() {
        fun text(player: Vec, strings: GameStrings = s): String {
            val e = Event.Out(Restart.CORNER, false, 0.0, 0.0)
            return outText(DUEL_LEVEL, RoundStats(0.0, false), e, after(e).also { it.player = player }, strings)
        }
        val shot = "To be in the way of the shot, move"
        assertTrue(text(Vec(12.0, 15.0)).endsWith("5 minutes left. $shot 6 metres back and 9 metres left."), text(Vec(12.0, 15.0)))
        assertTrue(text(Vec(0.0, 9.0)).endsWith("$shot 6 metres forward and 3 metres left."), text(Vec(0.0, 9.0)))
        assertTrue(text(Vec(20.0, 2.0)).endsWith("$shot 11 metres back."), "past the ball: to the ball")
        assertTrue(text(Vec(1.0, 2.0)).endsWith("$shot 5 metres forward and 4 metres right."), text(Vec(1.0, 2.0)))
        assertTrue(text(Vec(6.0, 6.0)).endsWith("5 minutes left."), "there already")
        assertTrue(text(Vec(20.0, 2.0), gameStrings(Lang.FA)).endsWith("برای اینکه در مسیر شوت باشید، ۱۱ متر به عقب بروید."))
    }

    @Test
    fun aBallThatGoesOutAsTimeRunsOutEndsTheMatch() {
        val h = GameHarness().apply { game.startLevel(DUEL_LEVEL) }
        while (h.game.time < MATCH_SECONDS - 0.05) {
            h.world.rivals.single().pos = Vec(1.0, 1.0)
            h.world.ball = Vec(30.0, 15.0)
            h.world.player = Vec(29.5, 15.0)
            h.game.update(0.05, UP)
        }
        h.world.hasBall = false
        h.world.ball = Vec(30.0, 0.01)
        h.world.ballVel = Vec(0.0, -KICK_SPEED)
        h.game.update(0.05, UP)
        assertTrue(h.texts().any { it.startsWith("Throw-in") })
        assertEquals(Phase.BETWEEN, h.game.phase)
    }

    @Test
    fun eachRestartHasItsLine() {
        fun line(r: Restart, ours: Boolean, crosses: Boolean = false) = outLine(Event.Out(r, ours, 0.0, PITCH_W), crosses, s)
        assertEquals("Corner for you, on the right. ${s.crossHint}", line(Restart.CORNER, true, crosses = true))
        assertEquals("Corner for your opponent, on the right.", line(Restart.CORNER, false))
        assertEquals("Goal kick for you.", line(Restart.GOAL_KICK, true))
    }
}
