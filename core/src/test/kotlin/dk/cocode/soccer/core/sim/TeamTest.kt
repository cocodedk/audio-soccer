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

    // The player puts them where they like (#199).
    @Test
    fun oneMovedGivesTheTeamItsOwnPlacesUntilASystemIsChosen() {
        val team = Team.of(11)
        assertEquals(0, team.nearest(Vec(10.0, 2.0)))
        val moved = team.moved(0, Vec(70.0, -4.0))
        assertEquals(listOf(Vec(57.0, 3.0)) + team.spots.drop(1), moved.spots)
        assertEquals(moved.spots, moved.places().map { it.at })
        assertEquals(moved, Team.decode(moved.encode(), 11))
        assertEquals(null, moved.clash(0))
        assertEquals(1, team.moved(0, team.spots[1]).clash(0))
        assertEquals(team, moved.nextSystem())
    }

    @Test
    fun thoseWhoStayAreTheRearmostAlsoInTheirOwnPlaces() {
        val team = Team.of(5).copy(back = 1, forward = 1).moved(3, Vec(5.0, 20.0)).moved(0, Vec(50.0, 10.0))
        val far = team.places().map { placeAt(it, Vec(57.0, 15.0)).x }
        val near = team.places().map { placeAt(it, Vec(3.0, 15.0)).x }
        assertTrue(far[3] <= THIRD && near[0] >= 2 * THIRD, "$far $near")
    }

    @Test
    fun scatteredTheyStandAnywhereButNotOnEachOther() {
        for (size in TEAM_SIZES) for (seed in 1..20) {
            val team = Team.of(size).scattered(seeded(seed))
            assertTrue(team.spots.size == size - 1 && team.spots.indices.all { team.clash(it) == null }, "$team")
            assertEquals(team, Team.decode(team.encode(), size))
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
        for (bad in listOf(null, "", "3 5 2", "3 5 2;2;1;0", "3 5 2;2;1;5.0 5.0", "3 5 2;2;1;0;0", "9 1;0;0", "3 5 2;-1;0", "3 5 2;0;-1", "3 5 2;6;5", "x;0;0")) assertEquals(Team.of(11), Team.decode(bad, 11), "$bad")
    }

    // Changed while the match waits for the player's first move, everybody stands at once as they do at that kick-off, pushed back into their half
    // (24 of 40 m), and nobody moves if nothing changed.
    @Test
    fun placedWhileTheMatchStandsStillTheyAreThereAtOnce() {
        val h = GameHarness(team = Team.of(7))
        h.game.startLevel(FULL_LEVEL)
        fun all() = h.world.mates.map { it.pos }
        val before = all()
        h.game.pause()
        h.game.resume()
        assertEquals(before, all())
        h.game.pause()
        h.team = h.team.moved(0, Vec(8.0, 26.0))
        h.game.resume()
        assertEquals(1, all().count { dist(it, Vec(8.0 * 24 / 40, 26.0)) < 0.01 })
        assertTrue(h.world.hasBall && h.world.player.x < 30)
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
