package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.game.duelSetup
import dk.cocode.soccer.core.game.fullSetup
import dk.cocode.soccer.core.game.toWorld
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Mate
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.seeded
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.core.text.gameStrings
import dk.cocode.soccer.core.text.whereText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// With many players on the pitch, only those who matter are heard and named (#152, #167).
class HeardTest {
    private fun world(size: Int = 7) = fullSetup(Team.of(size), rivalStarts = false, seeded(1)).toWorld().also { w ->
        w.player = Vec(30.0, 15.0)
        w.rivals.forEachIndexed { i, it -> it.pos = Vec(32.0 + 2 * i, 15.0) } // 2, 4, 6 m and on
        w.mates.forEachIndexed { i, it -> it.pos = Vec(27.0 - 4 * i, 15.0) } // 3, 7, 11 m and on
    }

    @Test
    fun allOpponentsAreHeardAndOfTheTeammatesOnlyOneOfTheNearestThree() { // #193
        val w = world()
        w.rivals.last().pos = Vec(59.0, 29.0)
        assertEquals(w.rivals to w.mates.take(1), heard(w))
    }

    @Test
    fun noTeammateFurtherThanTenMetresIsHeard() {
        val w = world(size = 3)
        w.mates[0].pos = Vec(19.0, 15.0)
        assertEquals(emptyList<Mate>(), heard(w).second)
        w.mates[0].pos = Vec(21.0, 15.0)
        assertEquals(w.mates, heard(w).second)
    }

    @Test
    fun inTheSmallerMatchesEverybodyIsHeard() {
        val w = duelSetup(rivalStarts = false, seeded(1), team = true).toWorld()
        w.rivals.forEach { it.pos = Vec(59.0, 29.0) }
        assertEquals(w.rivals to w.mates, heard(w))
    }

    @Test
    fun theWhereLineNamesTheTwoNearestOpponentsAndTheNearestTeammate() {
        val text = whereText(world(), gameStrings(Lang.EN))
        val others = text.substring(text.indexOf("Teammate"))
        assertEquals("Teammate 6 o'clock, 3 metres. Opponent 12 o'clock, 2 metres. Opponent 12 o'clock, 4 metres.", others)
    }

    @Test
    fun aChangeOfPlayerHasASoundOfItsOwn() {
        val sink = RecordingSink()
        val scape = Soundscape(sink).also { it.reset(1) }
        sink.run(scape, world(), 0.01, events = listOf(Event.Change(30.0, 15.0)))
        assertEquals(1, sink.of(Sound.CHANGE).size)
    }
}
