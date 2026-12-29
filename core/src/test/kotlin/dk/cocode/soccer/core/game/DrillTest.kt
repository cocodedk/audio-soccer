package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.cues.Cues
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.PLAYER_SPEED
import dk.cocode.soccer.core.sim.POST_LEFT
import dk.cocode.soccer.core.sim.POST_RIGHT
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.close
import dk.cocode.soccer.core.sim.crosses
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.sim.step
import dk.cocode.soccer.core.sim.tenthsOf
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.text.FaGame
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.hypot
import kotlin.math.pow

// The speed drill (#61, #66): ten one-round stages, levels 4 to 13.
class DrillTest {
    @Test
    fun eachStageRollsTheBallTenPercentFasterAtThePlayersGoalAndThePlayerRunsTwiceAsFast() {
        val rand = seeded(1)
        for (stage in 1..DRILL_STAGES) {
            val w = setupRound(drillLevel(stage), rand).toWorld()
            val speed = hypot(w.ballVel.x, w.ballVel.y)
            close(speed, 3.0 * 1.1.pow(stage - 1), 1e-9)
            close(w.speed, speed * 2, 1e-9)
            val y = w.crosses(0.0) // where it crosses the player's goal line
            assertTrue(y in POST_LEFT..POST_RIGHT, "stage $stage crosses at $y")
        }
        assertEquals(PLAYER_SPEED, setupRound(2, rand).toWorld().speed) // the levels keep their speed
        assertEquals(1, levelSpec(13).rounds)
        assertEquals(listOf(false, true, true), listOf(3, 4, 13).map(::isDrill))
    }

    @Test
    fun theDrillsBallRollsWithoutSlowingIsTakenAtAnySpeedFromAFootballsReachAndBeepsAsItPasses() {
        val w = setupRound(13, seeded(1)).toWorld()
        val v = w.ballVel
        step(w, 1.0)
        assertEquals(v, w.ballVel)
        w.player = Vec(w.ball.x - 1.25, w.ball.y)
        assertTrue(step(w, 0.001).none { it is Event.Take }) // just out of reach
        w.player = Vec(w.ball.x - 1.15, w.ball.y)
        assertTrue(step(w, 0.001).any { it is Event.Take })
        val past = setupRound(4, seeded(1)).toWorld()
        past.player = Vec(past.ball.x - 0.5, 1.0) // to the side, so the ball rolls by
        val beeps = (1..100).map { step(past, 0.01).count { it is Event.Past } }
        assertEquals(1, beeps.sum())
        assertEquals(1, beeps.indexOf(1) / 10) // in the second tenth of a second: 0.5 m at 3 m/s
        past.player = Vec(past.ball.x - 0.02, 1.0) // both move in the step, and the ball ends up behind the player: a beep
        assertTrue(step(past, 0.01, Vec(1.0, 0.0)).any { it is Event.Past })
    }

    @Test
    fun aStageIsOneRoundSummedUpByItsStage() {
        val h = GameHarness()
        h.game.startLevel(5)
        assertEquals("Stage 2. Stop the ball before it reaches your goal.", h.texts().last())
        val start = h.world.ball
        h.tick(5.0)
        assertEquals(start, h.world.ball) // the ball waits for the player's first move
        h.tick(0.05, UP)
        h.tick(30.0)
        assertEquals(listOf("The ball reached your goal.", "Stage 2: not stopped."), h.texts().takeLast(2))
        assertEquals(Phase.IDLE, h.game.phase)
        assertEquals("Stage 2: not stopped.", h.done.single().summary)
        assertEquals("سطح ۲: متوقف نشد.", FaGame.stageMissed(2))
    }

    @Test
    fun aStoppedStageSaysTheTimeAndTheMetresLeftAndKeepsItsBestTimeButNoAllWon() {
        val h = GameHarness()
        h.game.startLevel(5)
        h.place(Vec(10.0, 15.0), Vec(12.0, 15.0), Vec(-3.0, 0.0))
        val take = generateSequence { h.game.update(0.01, UP) }.take(100).flatten().filterIsInstance<Event.Take>().first()
        val round = h.game.rounds.single()
        assertEquals(take.x, round.left) // where it was taken, not where the running player then knocked it
        assertTrue(h.world.ball.x != take.x)
        h.nextRound()
        assertEquals(Records(mapOf(5 to tenthsOf(round.time))), h.done.single().records)
        val rounds = listOf(round.copy(time = 4.2, left = 12.4))
        assertEquals("Stage 2: stopped in 4.2 seconds, 12 metres from your goal. New record: 4.2 seconds.", levelResult(5, rounds, Records(), h.strings).summary)
        val before = Records(mapOf(5 to 42, 6 to 50)) // as fast as the best: no record, and nothing kept is lost
        val again = levelResult(5, rounds, before, h.strings)
        assertEquals("Stage 2: stopped in 4.2 seconds, 12 metres from your goal.", again.summary)
        assertEquals(before, again.records)
        assertEquals(mapOf(5 to 42, 6 to 50), levelResult(5, rounds, Records(mapOf(5 to 60, 6 to 50)), h.strings).records.best)
        assertEquals("سطح ۲: در ۴٫۲ ثانیه متوقف شد، در فاصلهٔ ۱۲ متر از دروازهٔ شما.", summarySpeech(5, rounds, FaGame))
    }

    @Test
    fun inTheDrillWithHeadphonesOnlyRunningAwayFromTheBallIsSpokenAWordSpacedTwoSecondsApart() {
        val said = mutableListOf<Line>()
        val cues = Cues(GameHarness().strings, { said += it }, { false }, { true }) { 0L }
        val w = setupRound(4, seeded(1)).toWorld()
        w.player = Vec(10.0, 15.0)
        w.ball = Vec(30.0, 15.0)
        cues.reset(w)
        w.player = Vec(10.5, 15.0) // toward the ball: nothing
        cues.update(w)
        w.player = Vec(10.0, 15.0) // away from it: one word toward it
        cues.update(w)
        assertEquals(listOf(Triple("ahead", "side", 2000L)), said.map { Triple(it.text, it.key, it.gapMs) }) // the queue spaces them
    }
}
