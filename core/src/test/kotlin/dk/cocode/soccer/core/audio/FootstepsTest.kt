package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.cues.distanceGain
import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.close
import dk.cocode.soccer.core.sim.dist
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// What the one-against-one match (#111) sounds like: the opponent's steps, and his take, shot and goal.
class FootstepsTest {
    private val sink = RecordingSink()
    private val scape = Soundscape(sink)
    private val w = duelSetup(rivalStarts = false, seeded(1)).toWorld()

    @Test
    fun theOpponentsStepsAreHeardWhileHeRunsAndTheKeepersAreNot() {
        checkNotNull(w.keeper).moving = true
        checkNotNull(w.ownKeeper).moving = true
        val rival = checkNotNull(w.rival)
        sink.run(scape, w, 1.0)
        assertEquals(emptyList<Double>(), sink.times(Sound.RIVAL_STEP), "standing still")
        rival.moving = true
        sink.run(scape, w, 2.0)
        assertEvery(0.4, sink.times(Sound.RIVAL_STEP))
        close(0.7 * distanceGain(dist(w.player, rival.pos)), sink.of(Sound.RIVAL_STEP).first().gain)
        assertEquals(emptyList<Double>(), sink.times(Sound.KEEPER_STEP))
    }

    @Test
    fun aKeeperWhoCameOutIsHeardWithTheStepsOfHisSide() {
        val keepers = listOf(checkNotNull(w.keeper), checkNotNull(w.ownKeeper))
        for (k in keepers) {
            k.pos = Vec(k.pos.x + (30 - k.pos.x) / 10, k.pos.y)
            k.moving = true
        }
        sink.run(scape, w, 1.0)
        assertEvery(0.42, sink.times(Sound.RIVAL_STEP))
        assertEvery(0.42, sink.times(Sound.STEP))
        assertTrue(sink.of(Sound.STEP).all { it.behind })
    }

    @Test
    fun hisStepsBehindThePlayerAreDull() {
        val rival = checkNotNull(w.rival)
        rival.moving = true
        rival.pos = Vec(w.player.x - 5, w.player.y)
        sink.run(scape, w, 0.1)
        assertTrue(sink.of(Sound.RIVAL_STEP).single().behind)
    }

    @Test
    fun hisTakeIsATapHisShotAKickAndHisGoalItsOwnSoundWithoutACheer() {
        sink.run(scape, w, 0.01, events = listOf(Event.RivalTake(30.0, 15.0), Event.RivalKick(10.0, 15.0), Event.Clear(9.0, 15.0, own = true), Event.Conceded))
        assertEquals(listOf(1, 2, 1, 0), listOf(Sound.TAP, Sound.KICK, Sound.CONCEDED, Sound.GOAL).map { sink.of(it).size })
        close(1.0, sink.of(Sound.CONCEDED).single().gain)
    }
}
