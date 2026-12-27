package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// A teammate calls for the ball with one word, and a kick with that arrow held goes to them (#194).
class CallTest {
    private val ahead = Vec(1.0, 0.0)
    private val behind = Vec(-1.0, 0.0)

    @Test
    fun withUpOrDownHeldAKickGoesToATeammateStraightAheadOrBack() {
        val w = fiveASide(player = Vec(20.0, 15.0), back = Vec(8.0, 12.0), l = Vec(30.0, 11.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
        val control = checkNotNull(w.control)
        assertEquals(listOf(Vec(30.0, 11.0), Vec(8.0, 12.0), null), listOf(ahead, behind, Vec.ZERO).map { control.receiver(w, it) })
        val shot = fiveASide(player = Vec(46.0, 15.0), back = Vec(36.0, 15.0), l = Vec(54.0, 15.0), r = Vec(28.0, 24.0), ball = Vec(46.5, 15.0), hasBall = true)
        assertEquals(listOf(null, null), listOf(ahead, behind).map { checkNotNull(shot.control).receiver(shot, it) }, "a shot at the goal stays a shot")
    }

    // With the player in the middle and everybody else too far to pass to but those named.
    private fun called(w: World, secs: Double) = run(w, secs).ofType<Event.Call>().map { it.way }

    @Test
    fun aCallIsOneWordSaidOnceAndBackOnlyWhenNobodyElseIsFree() {
        val far = Vec(55.0, 29.0)
        fun w(mate: Vec, other: Vec = far) = fiveASide(player = Vec(20.0, 15.0), back = mate, l = other, r = far, ball = Vec(20.5, 15.0), hasBall = true).also { it.mates.forEach { m -> m.home = null } }
        assertEquals(Way.AHEAD, called(w(Vec(30.0, 15.0)), 1.1).single())
        assertEquals(Way.BACK, called(w(Vec(10.0, 15.0)), 1.1).single())
        assertEquals(Way.LEFT, called(w(Vec(10.0, 15.0), other = Vec(26.0, 6.0)), 1.1).single())
    }

    @Test
    fun theSameCallIsNotSaidAgainUntilThePlayerGetsTheBallAnew() {
        val w = fiveASide(player = Vec(20.0, 15.0), back = Vec(3.0, 12.0), l = Vec(28.0, 6.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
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
            val w = fiveASide(player = Vec(20.0, 15.0), back = Vec(3.0, 12.0), l = Vec(28.0, 6.0), r = Vec(28.0, 24.0), ball = Vec(20.5, 15.0), hasBall = true)
            assertTrue(run(w, 0.95).ofType<Event.Call>().isEmpty())
            w.mates.drop(1).take(marked).zip(w.rivals).forEach { (mate, rival) -> rival.pos = Vec(mate.pos.x + 2, mate.pos.y) }
            return run(w, 0.1).ofType<Event.Call>().map { it.way }
        }
        assertEquals(listOf(Way.RIGHT), calls(marked = 1))
        assertEquals(listOf(Way.BACK), calls(marked = 2))
    }
}
