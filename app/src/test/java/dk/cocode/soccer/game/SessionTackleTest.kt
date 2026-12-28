package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import org.junit.Assert.assertEquals
import org.junit.Test

// The defend button, around (200, 744) on a 400 by 800 screen, held for the tackles (#225), and pressed to call the team back (#201).
class SessionTackleTest {
    private fun Rig.press(ms: Long) {
        touch(Phase.DOWN, 1, 200f, 744f)
        now += ms
        touch(Phase.UP, 1, 200f, 744f)
    }

    @Test
    fun heldItStartsTheTacklesAndAPressEndsThem() {
        val r = Rig(arrows = true)
        r.session.resize(400f, 800f)
        r.choose(r.en.settings)
        r.choose(r.en.defendButton(false))
        r.session.back()
        r.choose(r.en.full(5))
        r.beginRound()
        r.press(400)
        assertEquals("Your team has the ball", r.spoken.last())
        r.press(401)
        assertEquals("Tackles on", r.spoken.last())
        r.press(100)
        assertEquals("Tackles off", r.spoken.last())
    }
}
