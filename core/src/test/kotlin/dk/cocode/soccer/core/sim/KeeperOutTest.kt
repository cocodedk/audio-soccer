package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The keepers of the one-against-one match who come out of their goals (#122).
class KeeperOutTest {
    // A free ball 8 m from the player's goal, everybody far from it. share: see Always.
    private fun world(share: Double) = duelSetup(rivalStarts = false, Always(share)).toWorld().also {
        it.player = Vec(45.0, 2.0)
        it.hasBall = false
        it.ball = Vec(8.0, 15.0)
        him(it).pos = Vec(45.0, 28.0)
    }

    private fun him(w: World) = w.rivals.single()
    private fun own(w: World) = checkNotNull(w.ownKeeper)

    @Test
    fun heComesOutToAFreeBallKicksItToTheMiddleAndGoesBack() {
        val w = world(0.5)
        val events = run(w, 3.0)
        assertTrue(events.ofType<Event.Clear>().single().own)
        assertTrue(w.ballVel.x > 0 && w.ball.x > 10, "off to the middle")
        assertTrue(own(w).isOut && own(w).moving)
        run(w, 4.0)
        assertFalse(own(w).isOut)
    }

    @Test
    fun heTakesTheBallFromTheOpponentAndTheOtherKeeperTakesItFromThePlayer() {
        val w = world(0.1)
        him(w).pos = Vec(12.0, 15.0)
        him(w).hasBall = true
        assertTrue(run(w, 2.6).ofType<Event.Clear>().single().own)
        assertFalse(him(w).hasBall)

        val other = world(0.1)
        other.player = Vec(52.0, 15.0)
        other.ball = Vec(52.5, 15.0)
        other.hasBall = true
        assertFalse(run(other, 3.0).ofType<Event.Clear>().first().own)
        assertFalse(other.hasBall)
    }

    @Test
    fun heMissesTheBallStandsStillAndTheOpponentScores() {
        val w = world(0.5)
        him(w).pos = Vec(12.0, 15.0)
        him(w).hasBall = true
        val before = run(w, 2.3)
        assertTrue(own(w).isOut && !own(w).moving && him(w).hasBall && !before.has<Event.Clear>())
        assertTrue(run(w, 2.5).has<Event.Conceded>())
    }

    @Test
    fun heLeavesABallOfHisOwnSideAndOneFarAway() {
        val w = world(0.5)
        w.player = Vec(7.5, 15.0)
        w.hasBall = true
        run(w, 0.5)
        assertFalse(own(w).isOut)
        assertFalse(checkNotNull(w.keeper).isOut)
    }

    @Test
    fun aShotThatHitsHimAwayFromHisLineIsSavedAndOneTooFastIsNotTaken() {
        val w = world(0.4) // he saves it, with his foot
        own(w).pos = Vec(4.0, 15.0)
        w.ball = Vec(6.0, 15.0)
        w.ballVel = Vec(-KICK_SPEED, 0.0)
        w.shot = true
        assertTrue(run(w, 0.3).ofType<Event.Save>().single().own)
        assertTrue(!w.shot && w.ballVel.x > 0)

        w.ball = own(w).pos
        w.ballVel = Vec(0.0, TAKE_MAX_SPEED + 1)
        val events = mutableListOf<Event>()
        moveKeeper(w, DT, events)
        assertTrue(events.isEmpty())
    }

    // He is 5 m from his line, and a shot passes 1.5 m to his side.
    private fun shotBeside(share: Double): Pair<World, List<Event>> {
        val w = world(share)
        own(w).pos = Vec(5.0, 14.5)
        w.ball = Vec(11.0, 16.0)
        w.ballVel = Vec(-KICK_SPEED, 0.0)
        w.shot = true
        return w to run(w, 1.2)
    }

    @Test
    fun awayFromHisLineHeDivesOnceToWhereTheShotPassesAndSavesIt() {
        val (_, events) = shotBeside(0.1)
        assertEquals(1, events.ofType<Event.Dive>().size)
        assertTrue(events.ofType<Event.Save>().single().own)
    }

    @Test
    fun aDiveThatMissesLetsTheShotPastAndHeLiesThere() {
        val (w, events) = shotBeside(0.9)
        assertEquals(1, events.ofType<Event.Dive>().size)
        assertTrue(events.has<Event.Conceded>() && !events.has<Event.Save>())
        close(16.0, own(w).pos.y)
        assertTrue(own(w).isOut && !own(w).moving)
    }

    @Test
    fun farToTheSideHeDivesTooAndAfterAWideShotHeLiesThere() {
        val w = world(0.9)
        own(w).pos = Vec(5.0, 20.0)
        w.ball = Vec(6.0, 15.0) // nearer to the goal than he is, but not past him
        w.ballVel = Vec(-KICK_SPEED, 0.0)
        w.shot = true
        assertTrue(step(w, DT).has<Event.Dive>())

        val wide = world(0.9)
        own(wide).pos = Vec(3.0, 20.0)
        wide.ball = Vec(9.0, 22.0)
        wide.ballVel = Vec(-KICK_SPEED, KICK_SPEED / 4)
        wide.shot = true
        run(wide, 1.5)
        assertTrue(own(wide).isOut && !own(wide).moving)
    }

    @Test
    fun aShotTheOtherWayPassesHimAndHeGoesBack() {
        val w = world(0.5)
        own(w).pos = Vec(4.0, 15.0)
        w.ball = Vec(4.2, 15.0)
        w.ballVel = Vec(KICK_SPEED, 0.0)
        w.shot = true
        assertFalse(run(w, 0.3).has<Event.Save>())
        assertTrue(w.shot && own(w).pos.x < 4.0)
    }

    @Test
    fun aShotAfterHeCameOutGetsADiveOfItsOwn() {
        val k = Keeper(Vec(PITCH_L - KEEPER_X, 15.0), match = seeded(3))
        val w = world(0.5)
        val first = k.speed(shot = true)
        k.move(w, DT, mutableListOf()) // out to the free ball
        assertTrue(k.isOut)
        assertNotEquals(first, k.speed(shot = true))
    }

    @Test
    fun aShotPastAKeeperWhoIsOutIsAGoal() {
        val w = world(0.5)
        own(w).pos = Vec(6.0, 15.0)
        w.ball = Vec(5.6, 15.0) // past him, though still within his reach
        w.ballVel = Vec(-KICK_SPEED, 0.0)
        w.shot = true
        assertEquals(1, run(w, 0.5).count { it is Event.Conceded })
    }
}
