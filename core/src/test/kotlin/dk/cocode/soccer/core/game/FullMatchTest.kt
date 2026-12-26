package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The teams of the full match and their places (#152).
class FullMatchTest {
    private fun world(size: Int, rivalStarts: Boolean = false, share: Double = 0.9) = fullSetup(size, rivalStarts, Always(share)).toWorld()

    @Test
    fun everySizeHasItsPlayersEachInTheirOwnHalfAndOffTheBall() {
        assertEquals(listOf(3, 5, 7, 9, 11), TEAM_SIZES)
        for (size in TEAM_SIZES) for (rivalStarts in listOf(false, true)) {
            val w = world(size, rivalStarts)
            assertEquals(size - 2 to size - 1, w.mates.size to w.rivals.size) // the player and the goalkeepers are the others
            val ours = w.mates.map { it.pos } + w.player
            val theirs = w.rivals.map { it.pos }
            assertTrue(ours.all { it.x < PITCH_L / 2 } && theirs.all { it.x > PITCH_L / 2 })
            val all = ours + theirs
            assertTrue(all.all { a -> all.all { it === a || dist(it, a) > 2 } }, "nobody starts where another one does")
            assertEquals(1, (ours + theirs).count { dist(it, w.ball) < 5 }, "one has the ball")
            assertEquals(rivalStarts, w.rivals.any { it.hasBall })
            assertEquals(!rivalStarts, w.hasBall)
        }
    }

    @Test
    fun aTeamMovesAlongWithTheBallAndStaysOnThePitch() {
        val (back, front) = homes(3)
        assertEquals(back, placeAt(back, Vec(PITCH_L / 2, PITCH_W / 2)))
        assertTrue(placeAt(back, Vec(50.0, 25.0)).let { it.x == back.x + 10 && it.y == back.y + 3 })
        assertEquals(3.0, placeAt(back, Vec(0.0, 15.0)).x)
        assertEquals(Vec(PITCH_L - front.x, PITCH_W - front.y), front.mirrored())
    }

    @Test
    fun oneOpponentGoesForTheBallAndEverybodyElseGoesToTheirPlace() {
        val w = world(7)
        w.hasBall = false
        w.ball = Vec(40.0, 5.0)
        repeat((8.0 * 120).toInt()) {
            w.rivals.forEach { it.hasBall = false }
            w.rivals.forEach { it.move(w, DT, mutableListOf()) }
            w.mates.forEach { it.move(w, DT, mutableListOf()) }
        }
        val (at, away) = w.rivals.partition { dist(it.pos, w.ball) < DRIBBLE_DIST }
        assertEquals(1, at.size)
        val off = away.map { dist(it.pos, placeAt(checkNotNull(it.home), w.ball)) } + w.mates.map { dist(it.pos, placeAt(checkNotNull(it.home), w.ball)) }
        assertTrue(off.all { it < 0.2 }, "$off")
    }

    @Test
    fun aPassGoesToTheOneWithTheMostRoomInFront() {
        val w = world(5, rivalStarts = true, share = 0.1)
        val (first, second, behind) = w.rivals.filter { !it.hasBall }
        first.pos = Vec(20.0, 5.0)
        second.pos = Vec(20.0, 25.0)
        behind.pos = Vec(55.0, 15.0)
        w.mates.forEach { it.pos = Vec(20.0, 8.0) }
        w.player = Vec(29.0, 15.0)
        w.rest = 5.0
        assertTrue(run(w, 0.1).ofType<Event.RivalKick>().single().pass)
        assertTrue(w.ballVel.x < 0 && w.ballVel.y > 0, "to the second, who is alone")
    }

    @Test
    fun everybodyKeepsTheirPlaceAfterTheBallWentOut() {
        val w = world(5)
        val after = restart(w, Event.Out(Restart.THROW_IN, false, 30.0, 0.0), seeded(1))
        assertEquals(w.rivals.map { it.home } to w.mates.map { it.home }, after.rivals.map { it.home } to after.mates.map { it.home })
    }
}
