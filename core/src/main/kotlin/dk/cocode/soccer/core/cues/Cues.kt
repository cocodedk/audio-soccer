package dk.cocode.soccer.core.cues

import dk.cocode.soccer.core.sim.Side
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.GameStrings
import dk.cocode.soccer.core.text.guideText
import dk.cocode.soccer.core.text.thirdIndex
import dk.cocode.soccer.core.text.thirdName

private const val THIRD_HYSTERESIS = 0.5 // metres
private const val WRONG_WAY_GAP_MS = 2000L // the drill's wrong-way word comes at most this often

// Spoken cues that come from watching the world: thirds, the ball passing behind, the goal guide, and the side calls and board
// calls. From prototype/js/cues.js. The words come from strings; every line goes to say, and the speech queue applies the
// gaps and waits the lines carry. isSaying asks that queue whether a line with a key is speaking or waiting; nowMs is the
// clock the side calls are spaced by, in milliseconds. A side call counts as heard only once the queue starts speaking it
// (Line.onSpoken). headphones is the player's Sound setting: without them, and without the
// ball, lineUpCall leads to it. In the full match no word says where the ball is (the tester, #193). (The trial played a recorded clip for each word; the app speaks it.)
class Cues(
    private val strings: GameStrings,
    private val say: (Line) -> Unit,
    private val isSaying: (String) -> Boolean,
    private val headphones: () -> Boolean,
    private val nowMs: () -> Long,
) {
    // The board the player is near, and whether he is pressed against it (a bump).
    private data class AtBoard(val side: Side, val bumped: Boolean)

    private var third = 0
    private var ballWasAhead = true
    private var board: AtBoard? = null
    private var offered: SideWord? = null // the side call last handed to say
    private val caller = SideCaller()
    private var lastPlayer = Vec.ZERO // where the player was a frame ago (the drill's wrong-way word)

    fun reset(w: World) {
        board = nearBoard(w.player)?.let { AtBoard(it, false) }
        third = thirdIndex(w.player.x)
        ballWasAhead = w.ball.x >= w.player.x
        caller.reset()
        offered = null
        lastPlayer = w.player
    }

    fun update(w: World) {
        if (w.rolls) return drill(w)
        val p = w.player
        val up = thirdIndex(p.x - THIRD_HYSTERESIS)
        val down = thirdIndex(p.x + THIRD_HYSTERESIS)
        if (up > third || down < third) {
            third = if (up > third) up else down
            say(Line(thirdName(third, strings)))
        }
        val ahead = w.ball.x - p.x
        if (ballWasAhead && ahead < -BEHIND && !w.hasBall && !w.crowded) {
            // Once it is said, the side call behind would only repeat it. (Not if the queue drops it or holds it back for its gap.)
            // On the speaker it stands in for that call only if the player is lined up: else the side comes first (#100).
            say(Line(strings.behind, key = "behind", gapMs = 4000, onSpoken = {
                val standsIn = headphones() || lineUpWord(p, w.ball, caller.heard) == SideWord.BEHIND
                if (standsIn) caller.spoke(SideWord.BEHIND, nowMs())
            }))
        }
        if (ahead > 0) ballWasAhead = true else if (ahead < -BEHIND) ballWasAhead = false
        if (w.hasBall && thirdIndex(p.x) == 2) say(Line(guideText(p, strings, w.ball), key = "guide", gapMs = 6000))
        boardCall(w)
        if (w.crowded) return
        if (leadsToBall(w)) lineUpCall(w) else sideCall(w)
    }

    // One short word when the target's side changes. The target is the ball, or the goal once you have it.
    private fun sideCall(w: World) {
        val word = caller.next(sideWord(w.player, w.ball, w.hasBall, caller.heard), nowMs()) ?: return
        offer(word)
    }

    // On the phone's speaker, toward the ball (the tester, #100): left or right over and over, with no gap, until the player is
    // lined up with it, then at once ahead or behind, one time. A repeat waits for the line being spoken; a new word cuts it off.
    private fun lineUpCall(w: World) {
        val word = lineUpWord(w.player, w.ball, caller.heard)
        val staleWaits = word != offered && isSaying("side") // a side not yet said, from before the player was lined up again
        if (!word.linedUp || word != caller.heard || staleWaits) offer(word)
    }

    // A call that is not started within its short wait is dropped: a late word would describe where you were, and it is offered
    // again. The last offer of this word may still be waiting, and a new line with the key replaces it and renews its wait, so
    // it is not handed over again every frame.
    private fun offer(word: SideWord) {
        if (word == offered && isSaying("side")) return
        offered = word
        val cut = word != caller.heard
        say(Line(text(word), Priority.LOW, cut = cut, key = "side", waitMs = 800, onSpoken = { caller.spoke(word, nowMs()) }))
    }

    private fun text(word: SideWord) = when (word) {
        SideWord.AHEAD -> strings.callAhead
        SideWord.LEFT -> strings.callLeft
        SideWord.RIGHT -> strings.callRight
        SideWord.BEHIND -> strings.callBehind
    }

    // With headphones the speed drill (#66) speaks only when needed, as the tester asked: the board calls, and
    // one word toward the ball when the player runs away from it, at most every WRONG_WAY_GAP_MS. (The ball passing is a beep,
    // not a line.)
    private fun drill(w: World) {
        boardCall(w)
        val p = w.player
        val away = (p.x - lastPlayer.x) * (w.ball.x - p.x) + (p.y - lastPlayer.y) * (w.ball.y - p.y) < 0
        lastPlayer = p
        if (!headphones()) return lineUpCall(w)
        if (!away) return
        val word = text(sideWord(p, w.ball, hasBall = false))
        say(Line(word, Priority.LOW, cut = true, key = "side", waitMs = 800, gapMs = WRONG_WAY_GAP_MS))
    }

    // The board brush and knock can't say which side on one speaker, so a short line names the board when you come within
    // BOARD_NEAR of it or bump it. Gap-limited, and a line not started within the short wait is dropped: a late "left board"
    // would describe where you were. It cuts off a side that repeats (lineUpCall), which comes again: behind it, it could expire.
    private fun boardCall(w: World) {
        val now = nearBoard(w.player)?.let { AtBoard(it, w.playerTouching == it) }
        // Stepping off a bump while still near the board is not news.
        if (now != null && now != board && board != now.copy(bumped = true)) {
            val text = if (now.side == Side.LEFT) strings.boardCallLeft else strings.boardCallRight
            val repeating = leadsToBall(w) && !caller.heard.linedUp
            say(Line(text, Priority.LOW, cut = repeating, key = "board", gapMs = 3000, waitMs = 600))
        }
        board = now
    }

    // On the speaker, words lead the player who does not have the ball to it, but not in the full match.
    private fun leadsToBall(w: World) = !w.crowded && !w.hasBall && !headphones()
}
