package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// What a keeper does with a shot he saved, in the matches with an opponent (#143): held, he kicks it to the middle; off his foot, it
// flies on. Behind for a corner is in RestartsTest.
class KeeperHoldTest {
    // A shot straight at one of the keepers on his line. share: 0.9 he holds it, 0.5 it goes off his foot (see Always).
    private fun saved(share: Double, own: Boolean = true, team: Boolean = false): Pair<World, List<Event>> {
        val w = duelSetup(rivalStarts = false, Always(share), team).toWorld()
        w.hasBall = false
        w.player = Vec(30.0, 2.0)
        w.ball = Vec(if (own) 2.0 else PITCH_L - 2, 15.0)
        w.ballVel = Vec(if (own) -KICK_SPEED else KICK_SPEED, 0.0)
        w.shot = true
        val events = mutableListOf<Event>()
        while (!events.has<Event.Save>()) events += step(w, DT)
        assertEquals(own, events.ofType<Event.Save>().single().own)
        return w to events
    }

    @Test
    fun heHoldsTheBallForAMomentAndKicksItToTheMiddle() {
        for (own in listOf(true, false)) {
            val (w, events) = saved(0.9, own)
            assertTrue(w.keeperHolds && !events.has<Event.Clear>())
            assertFalse(run(w, 1.4).has<Event.Clear>())
            assertEquals(Vec.ZERO, w.ballVel)
            assertEquals(own, run(w, 0.2).ofType<Event.Clear>().single().own)
            assertTrue(!w.keeperHolds && w.ballVel.x * (if (own) 1 else -1) > 0, "off to the middle")
            assertEquals(own, w.lastOurs)
        }
    }

    @Test
    fun nobodyTakesTheBallHeHoldsAndEverybodyElseRunsToTheMiddle() {
        val (w, _) = saved(0.9, team = true)
        w.player = w.ball
        val near = Vec(6.0, 12.0)
        w.rivals.forEach { it.pos = near }
        checkNotNull(w.mate).pos = near
        val events = run(w, 1.2)
        assertFalse(events.has<Event.Take>() || events.has<Event.RivalTake>() || events.has<Event.MateTake>())
        assertTrue(w.keeperHolds && !w.hasBall)
        assertTrue((w.rivals.map { it.pos } + checkNotNull(w.mate).pos).all { it.x > near.x + 2 && it.y == near.y })
    }

    @Test
    fun aBallThePlayerRunsIntoHisGoalIsTheKeepersToo() {
        val w = duelSetup(rivalStarts = false, Always(0.9)).toWorld()
        w.player = Vec(3.0, 15.0)
        w.ball = Vec(2.0, 15.0)
        w.hasBall = true
        while (!w.keeperHolds) step(w, DT, arrows("Down"))
        assertFalse(w.hasBall)
        assertTrue(run(w, 1.6, arrows("Down")).has<Event.Clear>() && !w.hasBall)
    }

    @Test
    fun heDoesNotRunAfterTheBallHeKicked() {
        for (share in listOf(0.5, 0.9)) {
            val (w, _) = saved(share)
            w.rivals.single().pos = Vec(30.0, 28.0)
            val line = checkNotNull(w.ownKeeper).pos.x
            repeat(3 * 120) {
                step(w, DT)
                assertEquals(line, checkNotNull(w.ownKeeper).pos.x)
            }
        }
    }

    @Test
    fun offHisFootTheBallFliesOnAtOnceAndStaysOnThePitch() {
        for (own in listOf(true, false)) {
            val (w, events) = saved(0.5, own)
            assertEquals(own, events.ofType<Event.Clear>().single().own)
            assertFalse(w.keeperHolds || w.shot)
            w.rivals.single().pos = Vec(30.0, 28.0)
            assertFalse(run(w, 1.0).has<Event.Out>())
            assertTrue((if (own) w.ball.x else PITCH_L - w.ball.x) > 5, "${w.ball}")
        }
    }
}
