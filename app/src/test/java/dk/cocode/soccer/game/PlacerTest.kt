package dk.cocode.soccer.game

import dk.cocode.soccer.core.input.Phase
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.Vec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Placing the players of the full match with a finger (#199), on a 300 x 600 dp screen: 10 dp are a metre. At five a side the system is
// 1 2 1: player 1 is at (14, 15) on the pitch, so at (150, 460) on the screen, 2 and 3 at (27, 10) and (27, 20), 4 at (40, 15).
class PlacerTest {
    private fun place(readerOn: Boolean = false) = Rig(readerOn = readerOn).apply {
        session.resize(300f, 600f)
        session.choose(items.indexOf(en.settings))
        session.choose(items.indexOf(en.yourTeam))
        session.choose(items.indexOf(en.placeTeam))
    }

    @Test
    fun aTouchSaysTheNearestPlayerAndADragTakesThatOneAlong() {
        val r = place()
        assertEquals(Screen.Place(paused = false), r.screen)
        assertEquals(r.en.placeTeamIntro, r.spoken.last())
        r.tap(1, 20f, 500f)
        assertEquals("Player 1, 14 metres from your goal line, 15 metres from the right", r.spoken.last())
        assertEquals(Team.of(5), r.prefs.teamNow(5))
        r.touch(Phase.DOWN, 1, 140f, 450f)
        r.touch(Phase.DOWN, 2, 100f, 300f) // a second finger takes nobody
        r.touch(Phase.MOVE, 1, 100f, 520f)
        assertEquals(Vec(8.0, 10.0), rounded(r.session.placer.team.value.spots[0]))
        assertEquals(Team.of(5), r.prefs.teamNow(5)) // not kept until let go
        r.touch(Phase.UP, 1, 80f, 520f)
        assertEquals("Player 1, 8 metres from your goal line, 8 metres from the left", r.spoken.last())
        assertEquals(Vec(8.0, 8.0), rounded(r.prefs.teamNow(5).spots[0]))
        assertTrue(r.session.back())
        assertEquals(Screen.Tactics(paused = false), r.screen)
        assertEquals("System: your own places. Choose this to go back to 1 2 1.", r.items.first())
        r.choose(r.items.first())
        assertEquals(Team.of(5), r.prefs.teamNow(5))
    }

    private fun rounded(v: Vec) = Vec(Math.round(v.x).toDouble(), Math.round(v.y).toDouble())

    @Test
    fun oneLetGoOnAnotherOrCancelledGoesBack() {
        val r = place()
        r.touch(Phase.DOWN, 1, 150f, 460f)
        r.touch(Phase.UP, 1, 105f, 330f)
        assertEquals("Too close to player 2, so this player went back", r.spoken.last())
        r.touch(Phase.DOWN, 1, 150f, 460f)
        r.touch(Phase.MOVE, 1, 50f, 50f)
        r.touch(Phase.CANCEL, 1, 50f, 50f)
        r.touch(Phase.MOVE, 1, 60f, 60f)
        assertEquals(Team.of(5), r.session.placer.team.value)
        assertEquals(Team.of(5), r.prefs.teamNow(5))
    }

    @Test
    fun aFingerWithTheNumberOfOneWhoseLiftWasMissedTakesItsOwnPlayer() {
        val r = place()
        r.touch(Phase.DOWN, 1, 150f, 460f)
        r.touch(Phase.MOVE, 1, 50f, 550f)
        r.touch(Phase.DOWN, 1, 150f, 200f)
        r.touch(Phase.UP, 1, 180f, 150f)
        assertEquals("Player 4, 45 metres from your goal line, 12 metres from the right", r.spoken.last())
        assertEquals(Team.of(5).spots.take(3), r.prefs.teamNow(5).spots.take(3))
    }

    @Test
    fun withAScreenReaderTheLinesAreTheLastLine() {
        val r = place(readerOn = true)
        r.touch(Phase.DOWN, 1, 150f, 200f)
        assertEquals("Player 4, 40 metres from your goal line, 15 metres from the right", r.session.lastLine.value)
    }

    @Test
    fun scatteredInThePauseOfAMatchTheyStandThereAsPlayGoesOn() {
        val r = Rig()
        r.session.resize(300f, 600f)
        r.choose(r.en.full(5, 5))
        r.beginRound()
        r.pause()
        r.choose(r.en.yourTeam)
        r.choose(r.en.scatter)
        assertEquals("${r.en.scatter}. ${r.en.scattered}", r.spoken.last())
        r.choose(r.en.placeTeam)
        assertEquals(Screen.Place(paused = true), r.screen)
        assertTrue(r.session.back())
        assertEquals(Screen.Tactics(paused = true), r.screen)
        val y = r.prefs.teamNow(5).spots.map { it.y }
        r.choose(r.en.resume)
        r.beginRound()
        assertTrue(r.session.pitch.value!!.mates.all { it.y in y && it.x <= 24.01 }) // in their half for the kick-off
    }
}
