package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// The defend button, around (200, 744) on a 400 by 800 screen, held for the tackles (#225), and pressed to call the team back (#201).
class SessionTackleTest {
    private fun Rig.press(ms: Long) {
        touch(Phase.DOWN, 1, 200f, 744f)
        now += ms
        touch(Phase.UP, 1, 200f, 744f)
    }

    @Test
    fun heldItStartsTheTacklesAndHeldAgainItEndsThem() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.choose(r.en.settings)
        r.choose(r.en.defendButton(false))
        r.session.back()
        r.choose(r.en.full(5, 5))
        r.beginRound()
        r.press(400)
        r.frames(0.05)
        assertFalse("Tackles on" in r.spoken) // a long pass: the match begins with the ball (#54)
        r.press(401)
        assertEquals("Tackles on", r.spoken.last())
        r.press(401)
        assertEquals("Tackles off", r.spoken.last())
    }

    @Test
    fun theDefendButtonCallsTheTeamBack() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.choose(r.en.settings)
        r.choose(r.en.defendButton(false))
        assertEquals(r.en.defendButton(true), r.spoken.last())
        r.session.back()
        r.choose(r.en.full(5, 5))
        r.beginRound()
        val said = r.spoken.size
        r.touch(Phase.DOWN, 1, 200f, 440f)
        r.touch(Phase.MOVE, 1, 200f, 744f)
        assertEquals(said, r.spoken.size)
        r.touch(Phase.DOWN, 2, 200f, 744f)
        assertEquals(setOf(Arrow.DEFEND), r.sink.holds.last())
        r.touch(Phase.UP, 2, 200f, 744f)
        r.frames(0.05) // the match begins with the ball, so that was a long pass (#54)
        r.touch(Phase.DOWN, 2, 200f, 744f)
        r.touch(Phase.UP, 2, 200f, 744f)
        assertEquals("Everybody back", r.spoken.last())
    }
}
