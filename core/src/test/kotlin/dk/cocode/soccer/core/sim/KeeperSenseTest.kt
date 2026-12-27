package dk.cocode.soccer.core.sim

import dk.cocode.soccer.core.game.fullSetup
import dk.cocode.soccer.core.game.toWorld
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The keeper of the full match (#162): he takes the best place in his goal, and comes out when nobody else can stop the attacker.
class KeeperSenseTest {
    private val line = KEEPER_X

    @Test
    fun heHalvesTheAngleOfTheShot() {
        close(GOAL.y, bestPlace(Vec(40.0, GOAL.y), line))
        val side = bestPlace(Vec(50.0, 5.0), line)
        assertTrue(side < GOAL.y - 0.1 && side > POST_LEFT, "toward the ball, but not all the way to the post: $side")
        close(GOAL.y - side, bestPlace(Vec(50.0, PITCH_W - 5.0), line) - GOAL.y)
        assertTrue(bestPlace(Vec(line, 2.0), line) in POST_LEFT..GOAL.y, "between the posts, also for a ball on his line")
    }

    @Test
    fun atAShotFromTheSideHeStaysInFrontOfHisGoal() {
        val w = attack(others = Vec(30.0, 5.0))
        w.rivals[0].hasBall = false
        w.ball = Vec(8.0, 3.0)
        w.ballVel = Vec(-9.0, 12.0)
        w.shot = true
        repeat(20) { moveKeeper(w, 0.1, mutableListOf()) }
        assertTrue(checkNotNull(w.ownKeeper).pos.y in POST_LEFT..GOAL.y, "between the posts, not beside them")
    }

    // An opponent with the ball 10 m from the player's goal; the player and every teammate at one place.
    private fun attack(others: Vec) = fullSetup(Team.of(5), rivalStarts = false, Always(0.9)).toWorld().also { w ->
        w.hasBall = false
        w.player = others
        w.mates.forEach { it.pos = others }
        w.rivals.forEach { it.pos = Vec(40.0, 15.0) }
        w.rivals[0].pos = Vec(10.5, 15.0)
        w.rivals[0].hasBall = true
        w.ball = Vec(10.0, 15.0)
    }

    private fun out(w: World): Boolean {
        moveKeeper(w, 0.1, mutableListOf())
        return checkNotNull(w.ownKeeper).isOut
    }

    @Test
    fun heComesOutToAnAttackerWhoIsAloneAndStaysWhenSomebodyDefends() {
        assertTrue(out(attack(others = Vec(30.0, 5.0))))
        assertFalse(out(attack(others = Vec(12.0, 15.5))), "one is on the attacker")
        assertFalse(out(attack(others = Vec(5.0, 16.0))), "one is on the way to the goal")
    }

    @Test
    fun aFreeBallIsHisOnlyWhenHeIsTheFirstAtIt() {
        val free = attack(others = Vec(30.0, 5.0)).also { it.rivals[0].hasBall = false }
        assertFalse(out(free), "the opponent is nearer")
        free.rivals[0].pos = Vec(40.0, 15.0)
        assertTrue(out(free))
    }
}
