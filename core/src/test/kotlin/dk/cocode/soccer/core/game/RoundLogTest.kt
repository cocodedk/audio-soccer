package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.createWorld
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import dk.cocode.soccer.core.input.Phase as TouchPhase

// The log of a round that a player may choose to send us (#79).
class RoundLogTest {
    @Test
    fun aRoundIsLoggedAsFingersRunsEventsAndPlacesTwiceASecond() {
        val log = RoundLog("the phone")
        val w = createWorld(Vec(5.0, 15.0), Vec(20.04, 15.0), hasBall = false, keeper = false)
        log.frame(0.0, w, Vec.ZERO, emptyList())
        log.frame(0.0, w, Vec.ZERO, emptyList()) // the clock stands until the first move: nothing new
        log.touch(0.0, TouchPhase.DOWN, Touch(1, 100f, 200.5f, 0), 40)
        log.touch(0.1, TouchPhase.MOVE, Touch(1, 100f, 150f, 100), 100)
        log.frame(0.1, w, UP, emptyList())
        log.frame(0.2, w, UP, listOf(Event.Take(1.0, 2.0), Event.NoKick))
        log.touch(0.3, TouchPhase.UP, Touch(1, 100f, 150f, 300), 312)
        log.frame(0.5, w, Vec.ZERO, emptyList())
        val places = "player 5.0 15.0 ball 20.0 15.0"
        assertEquals(
            listOf("the phone", "0.0 $places", "0.0 finger 1 DOWN 100.0 200.5 at 0 late 40", "0.1 run 1.0 0.0", "0.2 Take", "0.2 NoKick", "0.3 finger 1 UP 100.0 150.0 at 300 late 12", "0.5 run 0.0 0.0", "0.5 $places"),
            log.text.lines(),
        )
    }

    @Test
    fun aKeeperIsLoggedTooAndTheTitleNamesTheRoundOrTheStage() {
        val log = RoundLog("the phone")
        val w = createWorld(Vec(5.0, 15.0), Vec(5.5, 15.0), hasBall = true, keeper = true)
        log.frame(0.0, w, Vec.ZERO, emptyList())
        checkNotNull(w.keeper).pos = Vec(58.0, 14.26)
        log.frame(0.5, w, Vec(-0.7071, 0.7071), emptyList()) // back and to the right
        assertEquals(listOf("0.5 run -0.7 0.7", "0.5 player 5.0 15.0 ball 5.5 15.0 keeper 58.0 14.3"), log.text.lines().takeLast(2))
        assertEquals("level 2, round 3", roundTitle(2, 3))
        assertEquals("stage 4", roundTitle(drillLevel(4), 1))
        assertEquals("match", roundTitle(MATCH_LEVEL, 1))
        assertEquals("one against one", roundTitle(DUEL_LEVEL, 1))
        val duel = RoundLog("the phone")
        duel.frame(0.0, duelSetup(rivalStarts = true, seeded(1)).toWorld(), Vec.ZERO, emptyList())
        assertTrue(" opponent 42.0 " in duel.text, duel.text)
        val stats = RoundStats(startDist = 17.0, startBehind = true, time = 9.5, ending = Ending.SUCCESS)
        val report = roundReport(stats, "the log").lines()
        assertEquals(listOf("", "", "the log"), report - report[2])
        assertTrue("time=9.5" in report[2] && "ending=SUCCESS" in report[2], report[2])
    }

    // A long match: Android does not hand over all of it (#236).
    @Test
    fun aLongLogKeepsThePhoneAndTheEnd() {
        val log = RoundLog("the phone")
        val w = createWorld(Vec(5.0, 15.0), Vec(5.5, 15.0), hasBall = true, keeper = false)
        repeat(20_000) { log.frame(it / 10.0, w, Vec.ZERO, listOf(Event.NoKick)) }
        assertTrue(log.text.length in 99_900..100_010, "${log.text.length}")
        assertEquals("the phone", log.text.lines().first())
        assertEquals("1999.9 NoKick", log.text.lines().last())
    }
}
