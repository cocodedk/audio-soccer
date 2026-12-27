package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.GameHarness
import dk.cocode.soccer.core.game.FULL_LEVEL
import dk.cocode.soccer.core.game.UP
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// How the player's team stands: the system (#198) and who stays in a third (#200).
class TeamTest {
    private fun systems(size: Int) = generateSequence(Team.of(size)) { it.nextSystem() }.map { it.lines }.take(9).distinct().toList()

    @Test
    fun theSystemsHaveAsManyPlayersAsTheTeamAndComeInTurn() {
        for (size in TEAM_SIZES) {
            assertTrue(systems(size).size >= 2 && systems(size).all { it.sum() == size - 1 && Team(it).places().size == size - 1 }, "$size")
        }
        assertEquals(listOf("4 4 2", "4 3 3", "4 3 2 1", "3 5 2", "5 3 2"), systems(11).map { it.joinToString(" ") })
    }

    @Test
    fun theLinesStandFromTheBackToTheFrontAndOneLineHalfway() {
        val x = Team(listOf(4, 3, 3)).places().map { it.at.x }
        assertEquals(listOf(4, 3, 3), x.distinct().map { line -> x.count { it == line } })
        assertEquals(x.sorted(), x)
        assertEquals(setOf(27.0), Team(listOf(2)).places().map { it.at.x }.toSet())
    }

    @Test
    fun thoseWhoStayKeepToTheirThirdWhereverTheBallIs() {
        val places = Team(listOf(4, 4, 2), back = 3, forward = 1).places()
        for (ball in listOf(Vec(2.0, 5.0), MIDDLE, Vec(58.0, 25.0))) {
            val x = places.map { placeAt(it, ball).x }
            assertTrue(x.take(3).all { it <= THIRD } && x.last() >= 2 * THIRD, "$ball $x")
        }
        assertTrue(placeAt(places[3], Vec(58.0, 25.0)).x > THIRD, "the fourth defender goes along")
    }

    @Test
    fun wholeTeamsThatStayInOneThirdNeverStandOnOneSpot() {
        for (size in TEAM_SIZES) for (lines in systems(size)) for (ball in listOf(Vec(1.0, 1.0), MIDDLE, Vec(59.0, 29.0))) {
            for (team in listOf(Team(lines, back = size - 1), Team(lines, forward = size - 1))) {
                val at = team.places().map { placeAt(it, ball) }
                assertTrue(at.all { a -> at.count { dist(it, a) < 1.5 } == 1 }, "$team $ball $at")
            }
        }
    }

    @Test
    fun howManyStayStepsUpToAllOfThemAndThenNobody() {
        val team = Team(listOf(1, 1))
        assertEquals(listOf(1, 2, 0), generateSequence(team.nextBack()) { it.nextBack() }.map { it.back }.take(3).toList())
        assertEquals(listOf(1, 0), generateSequence(team.copy(back = 1).nextForward()) { it.nextForward() }.map { it.forward }.take(2).toList())
    }

    @Test
    fun itIsKeptAsOneLineAndABadOneIsTheFirstSystem() {
        val team = Team(listOf(3, 5, 2), back = 2, forward = 1)
        assertEquals("3 5 2;2;1", team.encode())
        assertEquals(team, Team.decode(team.encode(), 11))
        for (bad in listOf(null, "", "3 5 2", "3 5 2;2;1;0", "9 1;0;0", "3 5 2;-1;0", "3 5 2;0;-1", "3 5 2;6;5", "x;0;0")) assertEquals(Team.of(11), Team.decode(bad, 11), "$bad")
    }

    // Chosen in a pause, it counts at once: everybody goes to a new place, the first to the first.
    @Test
    fun aSystemChosenInAPauseIsTakenAsPlayGoesOn() {
        val h = GameHarness(team = Team.of(11))
        h.game.startLevel(FULL_LEVEL)
        h.tick(0.5, UP)
        h.game.pause()
        val rear = h.world.mates.filter { it.home!!.at.x == 14.0 }
        h.team = Team(listOf(5, 3, 2))
        h.game.resume()
        val homes = h.world.mates.map { it.home!! } + h.world.control!!.home
        assertEquals(homes.toSet().size, 10)
        assertEquals(listOf(5, 3, 2), homes.groupBy { it.at.x }.toSortedMap().values.map { it.size })
        assertTrue(rear.all { it.home!!.at.x == 14.0 })
    }
}
