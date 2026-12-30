package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue

// The two halves of the full match and the time added to each (#272), and how long that match is (#273).
class HalvesTest {
    private val h = GameHarness()

    // The seconds added to the first and to the second half of a match of so many minutes.
    private fun added(minutes: Int, seed: Int): List<Double> {
        val half = minutes * 30.0
        val halves = levelSpec(FULL_LEVEL).halves(minutes)
        val rand = seeded(seed)
        assertNull(halves.reached(half - 0.01, rand))
        assertEquals(Mark.ADDED, halves.reached(half, rand))
        val first = halves.left(half)
        assertNull(halves.reached(half + first - 0.01, rand))
        assertEquals(Mark.HALF_TIME, halves.reached(half + first, rand))
        assertEquals(half, halves.left(half + first))
        assertEquals(Mark.ADDED, halves.reached(2 * half + first, rand))
        val second = halves.left(2 * half + first)
        assertEquals(Mark.OVER, halves.reached(2 * half + first + second, rand))
        return listOf(first, second)
    }

    @Test
    fun eachHalfHasATimeOfItsOwnAddedThatGrowsWithTheMatch() {
        val short = (1..300).flatMap { added(5, it) }
        assertEquals(3.0 to 24.0, short.min() to short.max())
        assertTrue((1..20).any { seed -> added(5, seed).let { it[0] != it[1] } })
        val long = (1..300).flatMap { added(90, it) }
        assertTrue(long.min() in 54.0..70.0 && long.max() in 410.0..432.0, "${long.min()} ${long.max()}")
    }

    @Test
    fun theOtherMatchesHaveOnePart() {
        val halves = levelSpec(DUEL_LEVEL).halves(90)
        assertNull(halves.reached(299.9, seeded(1)))
        assertEquals(Mark.OVER, halves.reached(300.0, seeded(1)))
    }

    // The clock of play jumps to time, and a frame passes.
    private fun at(time: Double): List<Event> {
        h.game.stats.time = time
        return h.game.update(0.05, Vec.ZERO)
    }

    private fun begin() {
        h.game.startLevel(FULL_LEVEL)
        h.tick(0.05, DOWN) // the clock starts
    }

    @Test
    fun theMatchGoesThroughBothHalvesAndTheOpponentsStartTheSecond() {
        begin()
        assertTrue(h.texts().last().startsWith("5 against 5. You have 5 minutes, in two halves."))
        h.game.action(Action.WHERE)
        assertTrue(h.texts().last().startsWith("You 0, opponent 0. 2 minutes 30 seconds left in the first half. "), h.texts().last())
        assertFalse(Event.Whistle in at(150.0))
        assertTrue(Regex("Added time: \\d+ seconds left\\.").matches(h.texts().last()), h.texts().last())
        assertEquals(Phase.PLAY, h.game.phase)
        assertTrue(Event.Whistle in at(180.0))
        assertEquals("Half-time. You 0, opponent 0. Your opponent starts the second half.", h.texts().last())
        h.game.pause()
        h.game.resume()
        assertTrue(h.texts().last().endsWith("left in the second half."), "no tap is asked for before it counts")
        h.nextRound()
        assertTrue(h.world.rivalsHaveBall && h.game.standsStill)
        assertTrue(h.texts().last().endsWith("left in the second half. Tap the middle of the screen to start the second half."), h.texts().last())
        h.tick(1.0, DOWN)
        assertTrue(h.game.standsStill && h.game.waitsForTap, "a held arrow starts nothing (#277)")
        h.game.pause()
        h.game.resume()
        assertTrue(h.strings.startHalf in h.texts().last(), h.texts().last())
        h.game.action(Action.KICK)
        h.tick(0.05)
        assertFalse(h.game.standsStill || h.game.waitsForTap)
        h.game.action(Action.WHERE)
        assertFalse(h.strings.startHalf in h.texts().last())
        at(330.0)
        assertTrue(h.texts().last().startsWith("Added time: "), h.texts().last())
        assertTrue(Event.Whistle in at(360.0))
        assertEquals("Time is up.", h.texts().last())
        h.nextRound()
        assertEquals("Match over. A draw, 0 to 0.", h.done.single().summary)
    }

    @Test
    fun aGoalAsAHalfRunsOutCountsAndTheOpponentsStartTheSecond() {
        begin()
        at(150.0)
        h.place(Vec(20.0, 15.0), Vec(0.1, 15.0), Vec(-12.0, 0.0)) // over the player's own goal line
        h.world.hasBall = false
        h.world.ownKeeper?.pos = Vec(1.0, 5.0)
        h.tick(0.1)
        assertEquals("Goal for your opponent!", h.texts().last())
        h.game.stats.time = 180.0
        h.nextRound()
        assertEquals("Half-time. You 0, opponent 1. Your opponent starts the second half.", h.texts().last())
        h.nextRound()
        assertTrue(h.world.rivalsHaveBall, "not the player, who would have started after that goal")
    }

    @Test
    fun timeAddedDuringThePauseAfterAGoalIsSaidOnceByTheKickOff() {
        begin()
        h.place(Vec(20.0, 15.0), Vec(59.9, 15.0), Vec(12.0, 0.0))
        h.world.hasBall = false
        h.world.keeper = null
        h.tick(0.1)
        assertEquals("Goal!", h.texts().last())
        h.game.stats.time = 150.0
        h.nextRound()
        assertEquals(1, h.texts().count { "Added time" in it })
        assertTrue(h.texts().last().startsWith("You 1, opponent 0. Added time: "), h.texts().last())
    }

    @Test
    fun thePersianTexts() {
        val fa = gameStrings(Lang.FA)
        assertEquals("۲ دقیقه و ۱۰ ثانیه از نیمهٔ اول مانده.", fa.timeLeft(2, 10, Part.FIRST))
        assertEquals("۱ دقیقه از نیمهٔ دوم مانده.", fa.timeLeft(1, 0, Part.SECOND))
        assertEquals("وقت اضافه: ۹ ثانیه مانده.", fa.timeLeft(0, 9, Part.ADDED))
        assertEquals("پایان نیمهٔ اول. شما ۲، حریف ۱. نیمهٔ دوم را حریف شروع می‌کند.", fa.halfTime(fa.score(2, 1)))
        assertEquals("برای شروع نیمهٔ دوم، یک بار وسط صفحه ضربه بزنید.", fa.startHalf)
        assertTrue(fa.fullIntro(5, 90).startsWith("۵ به ۵. ۹۰ دقیقه وقت دارید، در دو نیمه."))
    }
}
