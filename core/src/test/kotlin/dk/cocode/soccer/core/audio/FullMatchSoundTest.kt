package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.game.fullSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// What the ball and the steps sound like in the full match only (#193).
class FullMatchSoundTest {
    private val sink = RecordingSink()
    private var choice = BallSound.WOOD
    private var loose = LooseBall.TILES
    private val scape = Soundscape(sink) { BallSounds(choice, loose) }.also { it.reset(1) }
    private val w = fullSetup(Team.of(5), rivalStarts = false, seeded(1)).toWorld().also {
        it.player = Vec(30.0, 15.0)
        it.ballVel = Vec(4.0, 0.0)
    }

    // An opponent runs with the ball there: the floor it is heard on.
    private fun floorAt(at: Vec): Floor {
        w.hasBall = false
        w.rivals[0].hasBall = true
        w.rivals[0].pos = at
        w.ball = at
        sink.run(scape, w, 0.01)
        return sink.rolls.last().floor
    }

    @Test
    fun anOpponentWithTheBallHasASoundForEachSideAndOneInLine() {
        assertEquals(Floor.BARREL, floorAt(Vec(40.0, 10.0)))
        assertEquals(Floor.WOOD, floorAt(Vec(40.0, 14.5)), "in line: the player's choice")
        assertEquals(Floor.METAL, floorAt(Vec(40.0, 20.0)))
        assertEquals(Floor.METAL, floorAt(Vec(40.0, 16.3)), "not yet in line")
        floorAt(Vec(40.0, 15.0))
        assertEquals(Floor.WOOD, floorAt(Vec(40.0, 16.3)), "still in line: it does not flutter")
        w.hasBall = true
        w.rivals[0].hasBall = false
        sink.run(scape, w, 0.01)
        assertEquals(Floor.METAL, floorAt(Vec(40.0, 16.3)), "after the player had it, it starts anew")
        floorAt(Vec(40.0, 15.0))
        w.ballVel = Vec.ZERO
        sink.run(scape, w, 0.01)
        w.ballVel = Vec(4.0, 0.0)
        assertEquals(Floor.METAL, floorAt(Vec(40.0, 16.3)), "and after it lay still")
    }

    @Test
    fun aHalfEndsWithAWhistle() {
        scape.update(w, 0.01, listOf(Event.Whistle))
        assertEquals(1, sink.of(Sound.WHISTLE).size)
    }

    @Test
    fun behindThePlayerItIsDeepAndSoIsTheRattle() {
        floorAt(Vec(20.0, 10.0))
        assertTrue(sink.rolls.last().let { it.behind && it.deep })
        choice = BallSound.RATTLE
        w.ball = Vec(20.0, 15.0)
        sink.run(scape, w, 0.3)
        assertTrue(sink.of(Sound.RATTLE).last().let { it.behind && it.deep })
    }

    @Test
    fun anOpponentInLineDoesNotSoundAsABallNoOpponentHas() { // #257, #268
        fun inLine(own: BallSound, free: LooseBall): Floor {
            choice = own
            loose = free
            return floorAt(Vec(40.0, 15.0))
        }
        assertEquals(listOf(Floor.WOOD, Floor.WOOD), LooseBall.entries.map { inLine(BallSound.TILE, it) })
        assertEquals(listOf(Floor.GLASS, Floor.WOOD), LooseBall.entries.map { inLine(BallSound.GLASS, it) })
    }

    // The tester, #252, #257: a ball no opponent has, kicked or not, is on tiles, or on glass for who chose that (#268).
    @Test
    fun aBallThatNobodyHasHasTheThreeSoundsTooButIsNotDeep() {
        fun free(at: Vec, events: List<Event> = emptyList()): Floor {
            w.hasBall = false
            w.ball = at
            scape.update(w, 0.1, events)
            return sink.rolls.last().also { assertTrue(it.behind && !it.deep) }.floor
        }
        assertEquals(listOf(Floor.TILE_LEFT, Floor.TILE, Floor.TILE_RIGHT), listOf(10.0, 15.0, 20.0).map { free(Vec(20.0, it)) })
        assertEquals(Floor.TILE_RIGHT, free(Vec(20.0, 20.0), listOf(Event.Kick(20.0, 20.0))))
        assertEquals(Floor.TILE, free(Vec(20.0, 15.0)))
        w.mates[0].hasBall = true
        assertEquals(Floor.TILE_LEFT, free(Vec(20.0, 10.0)), "a teammate has it")
        loose = LooseBall.GLASS
        assertEquals(listOf(Floor.GLASS_LEFT, Floor.GLASS, Floor.GLASS_RIGHT), listOf(10.0, 15.0, 20.0).map { free(Vec(20.0, it)) })
    }

    @Test
    fun thePlayersOwnBallRattlesSoftlyAndTheirStepsAreSilent() {
        w.hasBall = true
        w.playerMoving = true
        w.ball = Vec(30.9, 15.0)
        w.mates.forEach { it.pos = Vec(3.0, 3.0) }
        sink.run(scape, w, 1.0)
        assertTrue(sink.rolls.isEmpty() && sink.of(Sound.STEP).isEmpty())
        assertTrue(sink.of(Sound.RATTLE).let { r -> r.size > 5 && r.all { it.gain < 0.35 } })
    }

    @Test
    fun aTeammatesStepsBehindAreDullAsElsewhere() {
        w.mates[0].pos = Vec(24.0, 15.0)
        w.mates[0].move(w, 0.01, mutableListOf()) // off to their place in the team
        sink.run(scape, w, 0.1)
        assertTrue(sink.of(Sound.STEP).single().let { it.behind && !it.deep })
    }

    @Test
    fun anOpponentsStepsBehindAreDeepAndMuchDuller() {
        w.rivals[0].moving = true
        w.rivals[0].pos = Vec(20.0, 15.0)
        sink.run(scape, w, 0.1)
        assertTrue(sink.of(Sound.RIVAL_STEP).single().let { it.behind && it.deep })
        fun step(behind: Boolean) = playOnce(Sound.RIVAL_STEP, 0.2, 0.7, behind, deep = true)
        assertTrue(step(true).rms() < 0.65 * step(false).rms(), "${step(true).rms()} ${step(false).rms()}")
    }
}
