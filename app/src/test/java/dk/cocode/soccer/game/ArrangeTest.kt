package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.input.Spot
import org.junit.Assert.assertEquals
import org.junit.Test

// Placing the arrow buttons (#62), on a 400 x 800 dp screen: up is around (200, 120), left around (100, 600), right around
// (300, 600).
class ArrangeTest {
    private fun arrange(readerOn: Boolean = false) = Rig(arrows = true, readerOn = readerOn).apply {
        session.resize(400f, 800f)
        if (readerOn) session.choose(items.indexOf(en.settings)) else choose(en.settings)
        session.choose(items.indexOf(en.arrange))
    }

    @Test
    fun aButtonDraggedClearOfTheOthersIsNamedPlacedAndKeptAndBackGoesToSettings() {
        val r = arrange()
        assertEquals(Screen.Arrange, r.screen)
        assertEquals(r.en.arrangeIntro, r.spoken.last())
        r.touch(Phase.DOWN, 1, 210f, 130f) // 10 dp right of and below the up button's centre
        assertEquals("the up button", r.spoken.last())
        r.touch(Phase.MOVE, 1, 110f, 410f)
        assertEquals(Spot(0.25f, 0.5f), r.session.pad.pads.value.spots[Arrow.UP]) // the centre keeps its 10 dp
        assertEquals(Pad.DEFAULT, r.prefs.padNow()) // not kept until let go
        r.touch(Phase.UP, 1, 110f, 410f)
        assertEquals("The up button is placed.", r.spoken.last())
        assertEquals(Spot(0.25f, 0.5f), r.prefs.padNow().spots[Arrow.UP])
        assertEquals(true, r.session.back())
        assertEquals(Screen.Settings, r.screen)
    }

    @Test
    fun aButtonLetGoOnAnotherGoesBackAndTheGameSaysWhichIsInTheWay() {
        val r = arrange()
        r.touch(Phase.DOWN, 1, 300f, 600f)
        r.touch(Phase.DOWN, 2, 200f, 120f) // a second finger takes no button while one is dragged
        r.touch(Phase.MOVE, 2, 10f, 10f)
        r.touch(Phase.MOVE, 1, 150f, 600f)
        r.touch(Phase.UP, 1, 150f, 600f)
        assertEquals("You can't put it here: it would cover the left button.", r.spoken.last())
        assertEquals(Pad.DEFAULT, r.session.pad.pad)
        assertEquals(Pad.DEFAULT, r.prefs.padNow())
    }

    @Test
    fun aCancelledDragOrLeavingTheScreenPutsTheButtonBackAndAFingerOnNoButtonDoesNothing() {
        val r = arrange()
        val said = r.spoken.size
        r.touch(Phase.DOWN, 1, 20f, 400f)
        r.touch(Phase.UP, 1, 20f, 400f)
        assertEquals(said, r.spoken.size)
        r.touch(Phase.DOWN, 1, 300f, 600f)
        r.touch(Phase.MOVE, 1, 200f, 400f)
        r.touch(Phase.CANCEL, 1, 200f, 400f)
        assertEquals(Pad.DEFAULT, r.session.pad.pad)
        r.touch(Phase.DOWN, 1, 300f, 600f)
        r.touch(Phase.MOVE, 1, 200f, 400f)
        r.session.back()
        assertEquals(Pad.DEFAULT, r.session.pad.pad)
    }

    // The tester arranges with his screen reader on: its double-tap and hold hands the drag over, and the lines are kept as
    // the last line, which the arrange screen shows for the reader to announce.
    @Test
    fun withAScreenReaderTheDragStillWorksAndItsLinesAreTheLastLine() {
        val r = arrange(readerOn = true)
        assertEquals(Screen.Arrange, r.screen)
        r.touch(Phase.DOWN, 1, 200f, 120f)
        assertEquals("the up button", r.session.lastLine.value)
        r.touch(Phase.MOVE, 1, 100f, 400f)
        r.touch(Phase.UP, 1, 100f, 400f)
        assertEquals("The up button is placed.", r.session.lastLine.value)
    }

    private fun Rig.tap(x: Float, y: Float) {
        touch(Phase.DOWN, 1, x, y)
        touch(Phase.UP, 1, x + 5, y)
    }

    // The tester, #151: a second left button, so that one finger can hold up and left as well as up and right.
    @Test
    fun twoTapsOnAButtonGiveItASecondOneAndTwoOnThatRemoveIt() {
        val r = arrange()
        r.tap(100f, 600f)
        assertEquals("the left button", r.spoken.last())
        assertEquals(Pad.DEFAULT, r.prefs.padNow())
        r.tap(100f, 600f)
        assertEquals("You now have a second left button. Drag it to where you want it. To remove it, tap it twice.", r.spoken.last())
        val pad = r.prefs.padNow()
        assertEquals(true, pad.isClear(400f, 800f))
        val box = pad.box(Arrow.LEFT_COPY, 400f, 800f)
        r.tap(100f, 600f) // a third tap starts over
        r.now += 600
        r.tap(100f, 600f) // too late for a double tap
        r.tap(200f, 120f) // on another button
        assertEquals(pad, r.prefs.padNow())
        r.session.duplicate(Arrow.LEFT) // it has one
        assertEquals(pad, r.prefs.padNow())
        r.tap(box.left + 20, box.top + 20)
        assertEquals("the second left button", r.spoken.last())
        r.tap(box.left + 20, box.top + 20)
        assertEquals("The second left button is removed.", r.spoken.last())
        assertEquals(Pad.DEFAULT, r.prefs.padNow())
    }

    @Test
    fun aFlickWhoseOnlyMoveIsTheLiftIsADrag() {
        val r = arrange()
        r.touch(Phase.DOWN, 1, 100f, 600f)
        r.touch(Phase.UP, 1, 100f, 500f)
        assertEquals(0.625f, r.prefs.padNow().spots.getValue(Arrow.LEFT).y, 0.001f)
    }

    @Test
    fun onlyTwoTapsInARowOnTheButtonAreADoubleTap() {
        val r = arrange()
        r.tap(100f, 600f)
        r.tap(20f, 400f) // on no button
        r.tap(100f, 600f)
        r.touch(Phase.DOWN, 1, 100f, 600f) // a drag there and back is no tap
        r.touch(Phase.MOVE, 1, 100f, 700f)
        r.touch(Phase.MOVE, 1, 100f, 600f)
        r.touch(Phase.UP, 1, 100f, 600f)
        r.tap(100f, 600f)
        assertEquals(Pad.DEFAULT.spots.keys, r.prefs.padNow().spots.keys)
    }
}
