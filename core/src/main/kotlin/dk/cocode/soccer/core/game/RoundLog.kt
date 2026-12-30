package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.input.Touch
import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.Vec
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.name
import dk.cocode.soccer.core.sim.tenths
import dk.cocode.soccer.core.input.Phase as TouchPhase

// Android hands no more than about 250,000 characters from one app to another: with more the email app does not open, or the game closes (#236).
private const val LOG_MOST = 100_000 // of a longer round the start is dropped
private const val PLACES_EVERY = 0.5 // seconds between two lines that say where everyone is

// What happened in one round, a line for each thing, beginning with the round clock in seconds: fingers landing and lifting
// (their id and place in dp, the phone's time of the touch in ms, and how many ms later the game got it, #197), each change of the run, the world's events, each pause, and where the player, the ball and the keeper are.
// Its first line is what the phone has on as the round begins, which may hold the touches back (#197).
// It is kept in memory only, for a player who chooses to send us the round (#79), and is gone with the round's summary.
class RoundLog(private val phone: String) {
    private val lines = ArrayDeque<String>()
    private var size = 0
    private var dir = Vec.ZERO
    private var nextPlaces = 0.0

    val text: String get() = (listOf(phone) + lines).joinToString("\n")

    fun touch(time: Double, phase: TouchPhase, t: Touch, nowMs: Long) {
        if (phase == TouchPhase.MOVE) return
        add(time, "finger ${t.id} $phase ${tenth(t.x.toDouble())} ${tenth(t.y.toDouble())} at ${t.tMs} late ${nowMs - t.tMs}")
    }

    // One frame of the round: the run held in it, and the events it gave.
    fun frame(time: Double, w: World, dir: Vec, events: List<Event>) {
        if (dir != this.dir) add(time, "run ${place(dir)}")
        this.dir = dir
        for (e in events) add(time, e.name)
        if (time < nextPlaces) return
        nextPlaces += PLACES_EVERY
        add(time, "player ${place(w.player)} ball ${place(w.ball)}" + (w.keeper?.let { " keeper ${place(it.pos)}" } ?: "") +
            w.mates.joinToString("") { " teammate ${place(it.pos)}" } +
            w.rivals.joinToString("") { " opponent ${place(it.pos)}" })
    }

    // The round was paused, and by what: a player who never meant to can send us that (#249).
    fun paused(time: Double, by: String) = add(time, "paused by $by")

    private fun add(time: Double, what: String) {
        lines += "${tenth(time)} $what"
        size += lines.last().length + 1
        while (size > LOG_MOST) size -= lines.removeFirst().length + 1
    }

    private fun place(v: Vec) = "${tenth(v.x)} ${tenth(v.y)}"
    private fun tenth(v: Double) = if (v < 0) "-${tenths(-v)}" else tenths(v)
}

// What an email that sends us a round is called, "level 2, round 1", "stage 4" or "match" (or "one against one", "two against two", "full match"), in English whatever the game speaks.
fun roundTitle(level: Int, round: Int): String = when {
    isDrill(level) -> "stage ${stageOf(level)}"
    isPractice(level) -> "${checkNotNull(levelSpec(level).practice).name.lowercase().replace('_', ' ')}, kick $round"
    levelSpec(level).full -> "full match"
    levelSpec(level).team -> "two against two"
    levelSpec(level).duel -> "one against one"
    levelSpec(level).match -> "match"
    else -> "level $level, round $round"
}

// What that email says: two empty lines for a note of the player's own, what the round came to, and its log.
fun roundReport(stats: RoundStats, log: String): String = "\n\n$stats\n$log"
