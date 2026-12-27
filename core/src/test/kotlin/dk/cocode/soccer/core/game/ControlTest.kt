package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import dk.cocode.soccer.core.speech.Priority
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The player is always the one of their side who plays the ball (#152).
class ControlTest {
    private val left = Vec(0.0, -1.0)
    private val right = Vec(0.0, 1.0)
    private val ahead = Vec(1.0, 0.0)
    private val behind = Vec(-1.0, 0.0)

    // Five a side, the opponents far away and everybody of the player's side set out: the back, the left, the right, the player.
    private fun world(player: Vec, back: Vec, l: Vec, r: Vec, ball: Vec, hasBall: Boolean = false): World {
        val w = fullSetup(5, rivalStarts = false, Always(0.9)).toWorld()
        w.rivals.forEachIndexed { i, it -> it.pos = Vec(57.0, 4.0 + 7 * i) }
        w.mates.zip(listOf(back, l, r)).forEach { (mate, at) -> mate.pos = at }
        w.player = player
        w.ball = ball
        w.hasBall = hasBall
        return w
    }

    private fun changes(w: World, secs: Double = DT, dir: Vec = Vec.ZERO) = run(w, secs, dir).ofType<Event.Change>()

    @Test
    fun thePlayerBecomesTheTeammateWhoGetsTheBallAndTheyChangePlaces() {
        val w = world(player = Vec(20.0, 15.0), back = Vec(8.0, 15.0), l = Vec(30.0, 6.0), r = Vec(30.0, 24.0), ball = Vec(30.2, 6.0))
        val homes = w.mates.map { it.home } to w.control?.home
        val events = run(w, DT)
        assertEquals(listOf("Change", "Take"), events.map { it.name })
        assertTrue(w.hasBall && dist(w.player, Vec(30.0, 6.0)) < 0.1)
        assertTrue(dist(w.mates[1].pos, Vec(20.0, 15.0)) < 0.2)
        assertEquals(homes.first[1] to homes.second, w.control?.home to w.mates[1].home)
    }

    @Test
    fun thePlayerBecomesATeammateWhoIsClearlyNearerButNotTwiceInASecond() {
        val w = world(player = Vec(10.0, 15.0), back = Vec(8.0, 15.0), l = Vec(30.0, 6.0), r = Vec(31.0, 24.0), ball = Vec(30.0, 10.0))
        assertTrue(changes(w, 0.9).isEmpty())
        assertEquals(1, changes(w, 0.2).size)
        assertTrue(w.player.x > 25 && w.player.y < 12, "the one on the left, on the way to the place in the team")
        w.ball = Vec(31.0, 20.0)
        assertTrue(changes(w, 0.5).isEmpty())
        assertEquals(1, changes(w, 0.6).size)
    }

    @Test
    fun nobodyChangesWhileAKickIsOnItsWayOrAKeeperHoldsTheBallOrThePlayerHasIt() {
        fun w(hasBall: Boolean = false) = world(player = Vec(10.0, 15.0), back = Vec(8.0, 15.0), l = Vec(30.0, 6.0), r = Vec(31.0, 24.0), ball = Vec(30.0, 10.0), hasBall)
        val flying = w().apply { ballVel = Vec(KICK_SPEED, 0.0); shot = true }
        assertTrue(changes(flying, 0.4).isEmpty() && flying.flying)
        assertTrue(changes(w(hasBall = true).apply { ball = Vec(10.5, 15.0) }, 2.0).isEmpty())
        val held = restart(w(), Event.Out(Restart.GOAL_KICK, true, 0.0, 10.0), seeded(1)).apply { player = Vec(40.0, 15.0) }
        assertTrue(held.keeperHolds && held.mates.any { dist(it.pos, held.ball) + 2 < dist(held.player, held.ball) })
        assertTrue(changes(held, 0.1).isEmpty() && held.keeperHolds)
    }

    @Test
    fun aKickWithASideHeldGoesToTheFreestTeammateOnThatSide() {
        val w = world(player = Vec(20.0, 15.0), back = Vec(8.0, 12.0), l = Vec(28.0, 6.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
        val control = checkNotNull(w.control)
        assertEquals(Vec(28.0, 6.0), control.receiver(w, left))
        assertEquals(Vec(28.0, 24.0), control.receiver(w, right))
        assertEquals(null, control.receiver(w, ahead), "nobody is straight ahead")
        kick(w, left, mutableListOf())
        assertFalse(w.hasBall)
        assertTrue(w.ballVel.x > 0 && w.ballVel.y < 0 && !w.shot, "a pass, which hits nobody on its way")
        assertEquals(1, changes(w, 3.0).size)
        assertTrue(w.hasBall, "it reached the teammate, who the player is now")
    }

    // Whether a teammate gets the ball that is on its way, and has it half a second later, with that direction held.
    private fun taken(w: World, held: Vec): Boolean {
        repeat(480) {
            if (step(w, DT, held).any { it is Event.Take || it is Event.RivalTake }) {
                repeat(60) { step(w, DT, held) }
                return w.hasBall
            }
        }
        return false
    }

    // The arrow is still held after the kick: the one it goes to must not run off before it is there.
    @Test
    fun aPassReachesTheTeammateWhateverIsHeldAfterTheKick() {
        for (held in listOf(Vec(1.0, 0.0), Vec(-1.0, 0.0), left, right)) for (x in listOf(24.0, 30.0, 38.0)) {
            val w = world(player = Vec(20.0, 15.0), back = Vec(8.0, 12.0), l = Vec(x, 6.0), r = Vec(28.0, 28.0), ball = Vec(20.5, 15.0), hasBall = true)
            run(w, 1.5) // so long that a change would be due
            w.player = Vec(20.0, 15.0)
            w.ball = Vec(20.5, 15.0)
            w.hasBall = true
            w.mates[1].pos = Vec(x, 6.0)
            kick(w, left, mutableListOf())
            assertTrue(taken(w, held), "held $held, from x $x")
        }
    }

    @Test
    fun soDoesACornerCross() {
        for (held in listOf(Vec(1.0, 0.0), Vec(-1.0, 0.0), left, right)) {
            val there = Vec(52.0, 15.0)
            val w = world(player = Vec(58.5, 1.0), back = Vec(30.0, 12.0), l = there, r = Vec(40.0, 28.0), ball = Vec(59.0, 1.0), hasBall = true)
            run(w, 1.5)
            w.player = Vec(58.5, 1.0)
            w.ball = Vec(59.0, 1.0)
            w.hasBall = true
            w.cross = there
            w.mates[1].pos = there
            kick(w, held, mutableListOf())
            assertTrue(taken(w, held), "held $held")
        }
    }

    @Test
    fun theVoiceStopsBeforeTheNewPlayerIsSpokenTo() {
        val h = GameHarness(size = 5)
        h.game.startLevel(FULL_LEVEL)
        val mate = h.world.mates.first()
        h.place(player = Vec(5.0, 5.0), ball = mate.pos)
        h.world.hasBall = false
        h.game.update(0.05, left)
        assertEquals(1, h.hushed, "the start line was cut off")
        assertTrue(h.said.last().let { it.text == "Got the ball" && it.priority == Priority.HIGH && it.cut })
    }

    @Test
    fun nobodyBehindOrTooFarOrTooNearIsPassedToAndAShotAtTheGoalStaysAShot() {
        val w = world(player = Vec(20.0, 15.0), back = Vec(8.0, 12.0), l = Vec(21.0, 13.0), r = Vec(50.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
        assertEquals(listOf(null, null), listOf(left, right).map { checkNotNull(w.control).receiver(w, it) })
        val near = world(player = Vec(44.0, 19.0), back = Vec(8.0, 12.0), l = Vec(48.0, 10.0), r = Vec(48.0, 27.0), ball = Vec(44.5, 19.0), hasBall = true)
        assertEquals(listOf(null, Vec(48.0, 27.0)), listOf(left, right).map { checkNotNull(near.control).receiver(near, it) })
    }

    @Test
    fun aCornerGoesInFrontOfTheGoalWhicheverSideIsHeld() {
        for (dir in listOf(left, right, Vec.ZERO)) {
            val w = world(player = Vec(59.0, 0.5), back = Vec(8.0, 12.0), l = Vec(45.0, 10.0), r = Vec(52.0, 15.0), ball = Vec(59.5, 0.5), hasBall = true)
            w.cross = Vec(52.0, 15.0)
            kick(w, dir, mutableListOf())
            assertEquals(passed(w.ball, Vec(52.0, 15.0)), w.ballVel)
            assertTrue(w.shot)
        }
    }

    @Test
    fun withUpOrDownHeldAKickGoesToATeammateStraightAheadOrBack() { // #194
        val w = world(player = Vec(20.0, 15.0), back = Vec(8.0, 12.0), l = Vec(30.0, 11.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
        val control = checkNotNull(w.control)
        assertEquals(listOf(Vec(30.0, 11.0), Vec(8.0, 12.0), null), listOf(ahead, behind, Vec.ZERO).map { control.receiver(w, it) })
        val shot = world(player = Vec(46.0, 15.0), back = Vec(36.0, 15.0), l = Vec(54.0, 15.0), r = Vec(28.0, 24.0), ball = Vec(46.5, 15.0), hasBall = true)
        assertEquals(listOf(null, null), listOf(ahead, behind).map { checkNotNull(shot.control).receiver(shot, it) }, "a shot at the goal stays a shot")
    }

    // With the player in the middle and everybody else too far to pass to but those named.
    private fun called(w: World, secs: Double) = run(w, secs).ofType<Event.Call>().map { it.way }

    @Test
    fun aCallIsOneWordSaidOnceAndBackOnlyWhenNobodyElseIsFree() { // #194
        val far = Vec(55.0, 29.0)
        fun w(mate: Vec, other: Vec = far) = world(player = Vec(20.0, 15.0), back = mate, l = other, r = far, ball = Vec(20.5, 15.0), hasBall = true).also { it.mates.forEach { m -> m.home = null } }
        assertEquals(Way.AHEAD, called(w(Vec(30.0, 15.0)), 1.1).single())
        assertEquals(Way.BACK, called(w(Vec(10.0, 15.0)), 1.1).single())
        assertEquals(Way.LEFT, called(w(Vec(10.0, 15.0), other = Vec(26.0, 6.0)), 1.1).single())
    }

    @Test
    fun theSameCallIsNotSaidAgainUntilThePlayerGetsTheBallAnew() {
        val w = world(player = Vec(20.0, 15.0), back = Vec(3.0, 12.0), l = Vec(28.0, 6.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
        w.rivals[0].pos = Vec(30.0, 24.0)
        fun looks(secs: Double) = buildList { // nobody moves
            repeat((secs / 0.1).toInt()) { mutableListOf<Event>().also { events -> checkNotNull(w.control).update(w, 0.1, events); addAll(events) } }
        }.ofType<Event.Call>().map { it.way }
        assertEquals(listOf(Way.LEFT), looks(10.0))
        w.rivals[0].pos = Vec(30.0, 6.0)
        assertEquals(listOf(Way.RIGHT), looks(10.0))
        w.rivals[0].pos = Vec(30.0, 24.0)
        assertEquals(emptyList<Way>(), looks(10.0), "left was said before right")
        w.rivals[0].pos = Vec(30.0, 6.0)
        w.hasBall = false
        w.ball = Vec(20.5, 15.0)
        looks(0.1)
        w.hasBall = true
        assertEquals(listOf(Way.RIGHT), looks(2.0))
    }

    @Test
    fun aFreeTeammateCallsNowAndThenWhileThePlayerHasTheBall() {
        fun calls(marked: Int): List<Way> {
            val w = world(player = Vec(20.0, 15.0), back = Vec(3.0, 12.0), l = Vec(28.0, 6.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
            assertTrue(run(w, 0.95).ofType<Event.Call>().isEmpty())
            w.mates.drop(1).take(marked).zip(w.rivals).forEach { (mate, rival) -> rival.pos = Vec(mate.pos.x + 2, mate.pos.y) }
            return run(w, 0.1).ofType<Event.Call>().map { it.way }
        }
        assertEquals(listOf(Way.RIGHT), calls(marked = 1))
        assertEquals(listOf(Way.BACK), calls(marked = 2))
    }
}
