package dk.cocode.soccer.core.audio

import dk.cocode.soccer.core.sim.Event
import dk.cocode.soccer.core.sim.World

private enum class Owner(val ding: Sound?) { PLAYER(Sound.GOT_BALL), MATE(null), RIVALS(Sound.LOST_BALL), NOBODY(Sound.FREE_BALL) }

// A small ding each time the ball changes hands, one for each who can have it, nobody too (the tester, #114, #121). The teammate
// has none, and no tap: it was taken for the opponent's (the tester, #148). The voice says that he has it.
internal class Possession(private val sink: SoundSink) {
    private var owner: Owner? = null // of the ball, a frame ago; null before the round's first
    private var kickedIn: World? = null // the round whose ball is free since a kick; a pause does not end that

    fun reset() {
        owner = null
    }

    // Whether the player got the ball just now.
    fun update(w: World, events: List<Event>): Boolean {
        val now = when {
            w.hasBall -> Owner.PLAYER
            w.mateHasBall -> Owner.MATE
            w.rivalsHaveBall -> Owner.RIVALS
            else -> Owner.NOBODY
        }
        val changed = owner != null && now != owner
        if (changed) now.ding?.let { sink.play(it) }
        owner = now
        if (now != Owner.NOBODY) kickedIn = null
        else if (events.any { it is Event.Kick || it is Event.MateKick || it is Event.RivalKick || it is Event.Clear }) kickedIn = w
        return changed && now == Owner.PLAYER
    }

    // The ball was kicked, and nobody has had it since.
    fun kicked(w: World) = kickedIn === w
}
