package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.random.Random

// The opponent of the one-against-one match (#111), step by step.
class RivalTest {
    // Every draw is this share of its range.
    private class Always(private val share: Double) : Random() {
        override fun nextBits(bitCount: Int) = 0
        override fun nextDouble() = share
        override fun nextDouble(from: Double, until: Double) = from + share * (until - from)
    }

    private fun world(share: Double, rivalStarts: Boolean = false) = duelSetup(rivalStarts, Always(share)).toWorld()

    private val World.him get() = checkNotNull(rival)

    @Test
    fun heRunsToAFreeBallTakesItRunsAtThePlayersGoalAndShoots() {
        val w = world(0.5)
        w.player = Vec(20.0, 2.0)
        w.ball = Vec(35.0, 15.0)
        w.hasBall = false
        val events = run(w, 4.0)
        assertTrue(events.has<Event.RivalTake>() && w.him.hasBall && w.him.moving)
        assertTrue(w.ball.x < w.him.pos.x, "the ball is ahead of him, toward the player's goal")
        val shot = run(w, 11.0).ofType<Event.RivalKick>().first()
        assertEquals(10.0, shot.x, 0.7)
    }

    @Test
    fun heTakesTheBallFromThePlayerWhoThenStandsOffAndCanTakeItBack() {
        val w = world(0.1)
        w.player = Vec(29.5, 15.0)
        w.ball = Vec(30.0, 15.0) // too far out for him to shoot
        w.him.pos = w.ball
        assertTrue(step(w, DT, Vec.ZERO).has<Event.RivalTake>())
        assertFalse(w.hasBall)
        assertFalse(run(w, 1.4).has<Event.Take>(), "robbed a moment ago")
        w.player = w.ball
        w.rest = 0.0
        assertTrue(step(w, DT, Vec.ZERO).has<Event.Take>())
        assertTrue(w.hasBall && !w.him.hasBall)
        assertFalse(run(w, 1.0).has<Event.RivalTake>(), "now he stands off")
        assertFalse(w.him.moving)
    }

    @Test
    fun heMissesTheBallTooAndShoutsOnceAsHeComes() {
        val w = world(0.9)
        w.him.pos = Vec(w.ball.x + 8, w.ball.y)
        val events = run(w, 3.0)
        assertEquals(1, events.count { it is Event.Voy })
        assertTrue(w.hasBall && !events.has<Event.RivalTake>())
        w.him.pos = Vec(w.ball.x + 9, w.ball.y) // away again, so he shouts anew
        assertEquals(1, run(w, 2.5).count { it is Event.Voy })
    }

    // The opponent's shot from the middle at this share of the goal's width, with the player's keeper at keeperY.
    private fun shoot(share: Double, keeperY: Double): Pair<World, List<Event>> {
        val w = world(share, rivalStarts = true)
        w.player = Vec(30.0, 2.0)
        w.him.pos = Vec(9.0, 15.0)
        w.ball = Vec(8.5, 15.0)
        checkNotNull(w.ownKeeper).pos = Vec(0.4, keeperY)
        return w to run(w, 0.9)
    }

    @Test
    fun hisShotIsAGoalASaveAPostOrWideAtThePlayersEnd() {
        val (goal, scored) = shoot(0.4, 17.5)
        assertTrue(scored.has<Event.Conceded>() && goal.scored && goal.ball.x < 0)
        val (saved, events) = shoot(0.5, 15.0)
        assertEquals(0.0, events.ofType<Event.Save>().single().x)
        assertTrue(!saved.scored && saved.ball.x > 0)
        assertEquals(0.0, shoot(0.8 / 6.1, 17.5).second.ofType<Event.Post>().single().x)
        assertEquals(null, shoot(0.0, 17.5).second.ofType<Event.EndWall>().single().wide)
    }

    @Test
    fun onlyTheKeeperOfTheGoalShotAtDives() {
        for (x in listOf(0.2, 30.0, PITCH_L - 0.2)) for (way in listOf(14.0, -14.0)) { // also past a keeper, just before the line
            val w = world(0.0) // the slowest dive, slower than a keeper's walk
            w.hasBall = false
            w.shot = true
            w.ball = Vec(x, 17.0)
            w.ballVel = Vec(way, 0.0)
            moveKeeper(w, 0.1, mutableListOf())
            close(15.0 + (if (way > 0) DIVE_SLOW else KEEPER_SPEED) * 0.1, checkNotNull(w.keeper).pos.y)
            close(15.0 + (if (way < 0) DIVE_SLOW else KEEPER_SPEED) * 0.1, checkNotNull(w.ownKeeper).pos.y)
        }
    }

    @Test
    fun aKeeperDivesAtEachShotAtASpeedOfItsOwn() {
        val k = Keeper(Vec(KEEPER_X, 15.0), dives = seeded(3))
        val first = k.speed(shot = true)
        assertEquals(first, k.speed(shot = true))
        assertEquals(KEEPER_SPEED, k.speed(shot = false))
        val second = k.speed(shot = true)
        assertTrue(abs(first - second) > 0.01 && listOf(first, second).all { it in DIVE_SLOW..DIVE_FAST })
        assertEquals(0.0, Keeper(Vec(KEEPER_X, 15.0)).speed(shot = true)) // the keeper of the levels stands still
    }

    @Test
    fun aFastBallAtHisFeetIsNotTakenAndHeStaysWhereHeIs() {
        val w = world(0.9)
        w.him.pos = w.ball
        w.hasBall = false
        w.ballVel = Vec(6.0, 0.0) // too fast to take
        val at = w.him.pos
        val events = mutableListOf<Event>()
        w.him.move(w, DT, events)
        assertEquals(at, w.him.pos)
        assertTrue(events.isEmpty())
    }
}
