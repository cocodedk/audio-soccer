package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The teams of the full match and their places (#152).
class FullMatchTest {
    private fun world(size: Int, rivalStarts: Boolean = false, share: Double = 0.9) = fullSetup(Team.of(size), rivalStarts, Always(share)).toWorld()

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
        val (back, front) = Team.of(3).places()
        assertEquals(back.at, placeAt(back, Vec(PITCH_L / 2, PITCH_W / 2)))
        assertTrue(placeAt(back, Vec(50.0, 25.0)).let { it.x == back.at.x + 10 && it.y == back.at.y + 3 })
        assertEquals(3.0, placeAt(back, Vec(0.0, 15.0)).x)
        assertEquals(Vec(PITCH_L - front.at.x, PITCH_W - front.at.y), front.mirrored().at)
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

    private fun out(w: World, r: Restart, ours: Boolean, x: Double, y: Double = 0.0) = restart(w, Event.Out(r, ours, x, y), seeded(1))

    private fun World.ourHomes() = mates.map { it.home }.toSet() + control?.home

    // The tester's team stands as he arranged it whenever play goes on (#198).
    @Test
    fun afterTheBallWentOutEverybodyStandsInTheirPlaceAndNoTwoOnOneSpot() {
        for (team in TEAM_SIZES.flatMap { size -> generateSequence(Team.of(size)) { it.nextSystem() }.take(5) }) for (r in Restart.entries) for (ours in listOf(true, false)) for (y in listOf(0.0, PITCH_W)) for (x in listOf(24.0, 37.0)) {
            val size = team.size
            val before = fullSetup(team, false, Always(0.9)).toWorld()
            val w = out(before, r, ours, if (r == Restart.THROW_IN) x else if ((r == Restart.GOAL_KICK) == ours) 0.0 else PITCH_L, y)
            assertEquals(before.rivals.map { it.home } to before.ourHomes(), w.rivals.map { it.home } to w.ourHomes())
            val all = w.mates.map { it.pos to it.home } + w.rivals.filter { !it.hasBall }.map { it.pos to it.home }
            val away = all.count { (at, home) -> dist(at, placeAt(checkNotNull(home), w.ball)) > STAND_BACK }
            assertTrue(away <= 1, "$size $r $ours: $away are not in their place") // one is in front of the goal for a corner
            val spots = all.map { it.first } + w.player
            assertTrue(spots.all { a -> spots.count { dist(it, a) < 0.5 } == 1 && a.x in 0.0..PITCH_L && a.y in 0.0..PITCH_W }, "$size $r $ours $spots")
        }
    }

    @Test
    fun atACornerOfTheOpponentsThePlayerIsTheOneNearestToTheShot() {
        val before = world(11)
        before.player = Vec(50.0, 15.0) // far from their own goal
        val w = out(before, Restart.CORNER, ours = false, x = 0.0)
        fun off(at: Vec) = dist(at, nearestOnRun(w.ball, at))
        assertTrue(w.player.x < 15 && w.mates.all { off(it.pos) >= off(w.player) - 0.01 }, "${w.player}")
        assertTrue(w.mates.count { it.pos.x < 20 } >= 4, "the defenders are in front of their goal")
    }
}
