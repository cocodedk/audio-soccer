package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The spoken guidance gives way to the player (#55): a finger on the drag intro begins the level at once, and a tap or a run
// while the round's start line is said cuts it off, the tap without kicking.
class SessionGuideTest {
    private fun Rig.acted() = logged("event Kick") + logged("event NoKick")

    // Level 2 begun after the drag intro, its start line being said (the speech engine holds each line until released).
    private fun sayingStartLine() = Rig().holding().apply {
        choose(en.levelNames[1])
        repeat(2) {
            speech.release()
            frames(0.1)
        }
    }

    @Test
    fun aFingerOnTheDragIntroBeginsTheLevelAtOnceWithoutKicking() {
        val r = Rig().holding()
        r.choose(r.en.levelNames[0])
        r.tap(1, 200f, 300f)
        r.frames(0.1)
        assertEquals(listOf("round 1 level=1"), r.logged("round"))
        assertTrue(r.speech.stops > 0)
        assertTrue(r.acted().isEmpty())
    }

    @Test
    fun aTapWhileTheStartLineIsSaidOnlyCutsItOffAndTheNextTapKicks() {
        val r = sayingStartLine()
        val stops = r.speech.stops
        r.tap(1, 200f, 300f)
        r.frames(0.1)
        assertTrue(r.speech.stops > stops)
        assertTrue(r.acted().isEmpty())
        r.tap(2, 200f, 300f)
        r.frames(0.1)
        assertEquals(1, r.acted().size)
    }

    @Test
    fun aRunWhileTheStartLineIsSaidCutsItOff() {
        val r = sayingStartLine()
        val stops = r.speech.stops
        val start = r.player
        r.touch(Phase.DOWN, 1, 200f, 400f)
        r.touch(Phase.MOVE, 1, 200f, 300f)
        assertTrue(r.speech.stops > stops)
        r.frames(0.5)
        assertNotEquals(start, r.player)
    }
}
