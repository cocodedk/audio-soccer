package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.random.Random

// Draws from a list, in turn, and then 0.99.
private class Draws(vararg shares: Double) : Random() {
    private val left = ArrayDeque(shares.toList())
    override fun nextBits(bitCount: Int) = if (nextDouble() < 0.5) 0 else (1 shl bitCount) - 1
    override fun nextDouble() = left.removeFirstOrNull() ?: 0.99
    override fun nextDouble(from: Double, until: Double) = from + nextDouble() * (until - from)
}

// The bit of chance in a shot, in the matches with an opponent (#150).
class HitsTest {
    // A shot by the player along y = 10, or by the opponent the other way, past somebody of the other side at x = 30.
    private fun shot(vararg shares: Double, ours: Boolean = true, team: Boolean = false, side: Double = 0.3): World {
        val w = duelSetup(rivalStarts = false, Always(0.5), team).toWorld()
        w.rivals = w.rivals.map { Rival(Vec(45.0, 28.0), Draws(*shares)) }
        w.hasBall = false
        w.lastOurs = ours
        w.player = Vec(3.0, 28.0)
        val near = Vec(30.0, 10.0 + side)
        if (ours) w.rivals.first().pos = near else if (team) checkNotNull(w.mate).pos = near else w.player = near
        w.ball = Vec(if (ours) 28.0 else 32.0, 10.0)
        w.ballVel = Vec(if (ours) KICK_SPEED else -KICK_SPEED, 0.0)
        w.shot = true
        return w
    }

    // The ball's own movement and the hits, nobody else moving.
    private fun fly(w: World, steps: Int = 36): List<Event> = mutableListOf<Event>().also { events ->
        repeat(steps) {
            moveBall(w, DT, events)
            hitPlayers(w, events)
        }
    }

    @Test
    fun aShotThatHitsAnOpponentComesBackAndIsTheirsLast() {
        val w = shot(0.1, 0.1, 0.5)
        assertEquals(Body.RIVAL, fly(w).ofType<Event.Hit>().single().on)
        assertTrue(w.ballVel.x < 0 && abs(w.ballVel.y) < 1e-6 && !w.shot && !w.lastOurs)
    }

    @Test
    fun orItOnlyTurnsToEitherSideAndIsStillAShot() {
        for ((side, sign) in listOf(0.1 to 1, 0.9 to -1)) {
            val w = shot(0.1, 0.9, 0.5, side)
            assertTrue(fly(w).has<Event.Hit>())
            assertTrue(w.ballVel.x > 0 && w.ballVel.y * sign > 1 && w.shot, "${w.ballVel}")
        }
    }

    @Test
    fun oneDrawForEachPlayerItPassesAndNoneForOneFurtherAway() {
        val w = shot(0.9, 0.1, 0.1) // a second draw would hit him
        assertFalse(fly(w).has<Event.Hit>())
        assertTrue(w.shot && w.close.isEmpty())
        assertFalse(fly(shot(0.1, 0.1, side = 1.0)).has<Event.Hit>())
    }

    @Test
    fun theOpponentsShotCanHitThePlayerOrTheirTeammate() {
        assertEquals(Body.PLAYER, fly(shot(0.1, 0.1, ours = false)).ofType<Event.Hit>().single().on)
        assertEquals(Body.MATE, fly(shot(0.1, 0.1, ours = false, team = true)).ofType<Event.Hit>().single().on)
    }

    @Test
    fun aPassAndASlowBallHitNobodyAndNeitherDoesAShotWithoutAnOpponent() {
        val passed = shot(0.1, 0.1).also { it.shot = false }
        val slow = shot(0.1, 0.1).also { it.ballVel = Vec(4.0, 0.0) }
        val alone = shot(0.1, 0.1, ours = false).also { it.rivals = emptyList() }
        for (w in listOf(passed, slow, alone)) assertFalse(fly(w).has<Event.Hit>())
    }

    // A shot on the left post of the goal the player attacks, or of their own.
    private fun post(vararg shares: Double, own: Boolean = false): Pair<World, List<Event>> {
        val w = shot(*shares, ours = !own)
        w.rivals.single().pos = Vec(30.0, 28.0)
        w.player = Vec(30.0, 2.0)
        w.ball = Vec(if (own) 1.0 else PITCH_L - 1, POST_LEFT)
        return w to fly(w, 12)
    }

    @Test
    fun aShotOnThePostGoesInOrOutOrComesBackIntoPlay() {
        for (own in listOf(false, true)) {
            val (scored, goal) = post(0.05, own = own)
            assertTrue(scored.scored && goal.has<Event.Post>() && (if (own) goal.has<Event.Conceded>() else goal.has<Event.Goal>()))
            assertEquals(Restart.GOAL_KICK to own, post(0.3, own = own).second.ofType<Event.Out>().first().let { it.restart to it.ours })
            val (w, back) = post(0.9, 1.0, own = own)
            assertFalse(w.scored || back.has<Event.Out>())
            assertTrue(w.ballVel.x * (if (own) 1 else -1) > 0 && w.ballVel.y > 3 && w.offPost, "${w.ballVel}")
        }
    }

    @Test
    fun offThePostItCanHitADefenderUntilItIsSlow() {
        val (w, _) = post(0.9, 0.5, 0.1, 0.1)
        w.rivals.single().pos = Vec(w.ball.x - 0.7, w.ball.y)
        assertTrue(fly(w, 12).has<Event.Hit>())
        assertFalse(w.offPost)
        val (slow, _) = post(0.9, 0.5)
        fly(slow, 180)
        assertFalse(slow.offPost)
    }

    // A shot at the keeper, outBy metres off his line. A share from 0.6 to 0.65 slips off his hands.
    private fun atKeeper(vararg shares: Double, outBy: Double = 0.0): Pair<World, List<Event>> {
        val w = shot()
        w.rivals.single().pos = Vec(30.0, 28.0)
        w.keeper = Keeper(Vec(KEEPER_X, 15.2), match = Draws(*shares)).also { it.pos = Vec(KEEPER_X - outBy, 15.2) }
        w.ball = Vec(KEEPER_X - outBy - 2, 14.9)
        return w to mutableListOf<Event>().also { events ->
            repeat(30) {
                moveKeeper(w, DT, events)
                moveBall(w, DT, events)
            }
        }
    }

    @Test
    fun offTheKeepersHandsItGoesInOrOntoThePost() {
        val (w, goal) = atKeeper(0.0, 0.62, 0.9)
        assertTrue(w.scored && goal.ofType<Event.Hit>().single().on == Body.KEEPER && goal.has<Event.Goal>())
        val post = atKeeper(0.0, 0.62, 0.1).second
        assertTrue(!post.has<Event.Save>() && post.has<Event.Hit>() && post.ofType<Event.Post>().first().y == POST_LEFT)
    }

    // The draws: how fast he dives, whether his dive can stop it, that it slips, and which way it turns.
    @Test
    fun awayFromHisLineItFliesOnPastHim() {
        val (w, events) = atKeeper(0.0, 0.1, 0.62, 0.0, 0.1, outBy = 6.0)
        assertEquals(1, events.count { it is Event.Hit })
        assertTrue(w.ball.x > KEEPER_X - 6 && w.ballVel.x > 0 && !w.lastOurs, "${w.ball}")
    }

    @Test
    fun aBallThatWentOutHitsNobody() {
        val w = shot()
        w.rivals = listOf(Rival(Vec(30.3, 29.5), Always(0.1)))
        w.ball = Vec(30.0, 29.95)
        w.ballVel = Vec(10.0, 10.0)
        val events = step(w, DT)
        assertTrue(events.has<Event.Out>() && !events.has<Event.Hit>())
    }
}
