package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.audio.RecordingSink
import dk.cocode.soccer.core.audio.Sound
import dk.cocode.soccer.core.audio.Soundscape
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Side
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import dk.cocode.soccer.core.text.whereText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The two-against-two match (#129): how it starts, what it says and what it sounds like.
class TeamTest {
    private val s = gameStrings(Lang.EN)
    private fun world() = duelSetup(rivalStarts = false, seeded(1), team = true).toWorld()

    @Test
    fun itStartsWithTwoOnEachSideAndSaysHowToPass() {
        val h = GameHarness().apply { game.startLevel(TEAM_LEVEL) }
        assertEquals(s.teamIntro, h.texts().last())
        assertEquals(2, h.world.rivals.size)
        assertTrue(h.world.mates.single().pos.x > h.world.player.x)
        assertEquals("two against two", roundTitle(TEAM_LEVEL, 1))
        assertTrue(setupRound(DUEL_LEVEL, seeded(1)).mates.isEmpty())
    }

    @Test
    fun itSaysTheCallThePassesAndWhereEverybodyIs() {
        fun said(e: Event) = eventLine(e, s, full = false)?.text
        assertEquals("Here, left!", said(Event.Here(Side.LEFT)))
        assertEquals("Here, right!", said(Event.Here(Side.RIGHT)))
        assertEquals("Your teammate has the ball", said(Event.MateTake(1.0, 1.0)))
        assertEquals("Pass to you!", said(Event.MateKick(1.0, 1.0, pass = true)))
        assertEquals("Your teammate shoots!", said(Event.MateKick(1.0, 1.0, pass = false)))
        assertNull(said(Event.RivalKick(1.0, 1.0, pass = true)))
        val where = whereText(world(), s)
        assertEquals(listOf(1, 2), listOf("Teammate ", "Opponent ").map { where.split(it).size - 1 })
        val log = RoundLog("the phone").apply { frame(0.0, world(), Vec.ZERO, emptyList()) }.text
        assertEquals(listOf(1, 2), listOf(" teammate ", " opponent ").map { log.split(it).size - 1 })
    }

    @Test
    fun theTeammateHasAStepLikeThePlayersAndGettingTheBallMakesNoSound() {
        val sink = RecordingSink()
        val scape = Soundscape(sink)
        val w = world()
        val mate = w.mates.single()
        mate.move(w, 0.01, mutableListOf())
        assertTrue(mate.moving)
        sink.run(scape, w, 1.0)
        assertEquals(3, sink.of(Sound.STEP).size)
        w.hasBall = false
        mate.hasBall = true
        w.ballVel = Vec(3.0, 0.0) // he runs with it
        val before = sink.plays.size
        sink.run(scape, w, 0.02, events = listOf(Event.MateTake(20.0, 15.0), Event.Here(Side.LEFT)))
        assertEquals(emptyList<Sound>(), sink.plays.drop(before).map { it.sound } - setOf(Sound.RATTLE, Sound.STEP))
        sink.run(scape, w, 0.02, events = listOf(Event.MateKick(20.0, 15.0, pass = true)))
        assertEquals(1, sink.of(Sound.KICK).size)
        mate.hasBall = false
        sink.run(scape, w, 0.02)
        assertEquals(1, sink.of(Sound.FREE_BALL).size, "his pass is still heard to leave")
    }
}
