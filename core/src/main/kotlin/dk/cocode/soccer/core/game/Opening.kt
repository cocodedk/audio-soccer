package dk.cocode.soccer.core.game

import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.sim.World
import dk.cocode.soccer.core.sim.arrange

// How play started last, at a kick-off or after the ball went out, with the opponents and the team the player had chosen. The team may be
// changed in a pause (#198, #199).
internal class Opening(private val sides: () -> Sides) {
    private var team: Team? = null
    private lateinit var build: (Team) -> World

    // first: the world to start in, when there is one already.
    fun start(first: World? = null, build: (Team) -> World): World {
        this.build = build
        return opened(first)
    }

    // The world to go on in after a pause. While the match stands still a new team stands as it does at that start; later it runs there.
    fun goOn(w: World, still: Boolean): World = when {
        sides().team == team -> w
        still -> opened()
        else -> w.arrange(sides().team.also { team = it })
    }

    private fun opened(first: World? = null): World {
        val now = sides()
        team = now.team
        return (first ?: build(now.team)).also { w -> w.rivals.forEach { it.strength = now.strength } }
    }
}
