package dk.cocode.soccer.game

import dk.cocode.soccer.core.after
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.MATCH_LENGTH
import dk.cocode.soccer.core.game.MATCH_LENGTHS
import dk.cocode.soccer.core.game.Sides
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.TEAM_SIZE
import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.platform.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// How strong the player wants the opponents of the matches (#127), how many on each side in the full match (#152), and how their own team
// stands there, kept for each size (#198), how strong the tackles are (#239), and how long that match is (#273), and the one they left (#280). As VoiceChoices, from prefs and to them.
internal class RivalChoice(
    private val prefs: Prefs,
    private val scope: CoroutineScope,
    private val save: suspend (suspend () -> Unit) -> Unit,
    private val changed: (String?) -> Unit,
) {
    var strength = Strength.MEDIUM
        private set
    var tackles = Tackles.MEDIUM
        private set
    var size = TEAM_SIZE
        private set
    var minutes = MATCH_LENGTH
        private set
    var kept: KeptMatch? = null
        private set
    private var teams = TEAM_SIZES.associateWith(Team::of)
    val team get() = teams.getValue(size)
    val sides get() = Sides(strength, team, tackles, minutes)

    // Reads them, then calls loaded, so the menu can show them.
    fun load(loaded: () -> Unit) {
        scope.launch {
            strength = prefs.strength.first()
            tackles = prefs.tackles.first()
            size = prefs.teamSize.first()
            minutes = prefs.matchMinutes.first()
            teams = prefs.teams.first()
            kept = prefs.keptMatch.first()
            loaded()
        }
    }

    fun nextSize() {
        resize(TEAM_SIZES.after(size))
        changed(null)
    }

    private fun resize(now: Int) {
        size = now
        scope.launch { save { prefs.setTeamSize(now) } }
    }

    fun nextLength() {
        last(MATCH_LENGTHS.after(minutes))
        changed(null)
    }

    private fun last(now: Int) {
        minutes = now
        scope.launch { save { prefs.setMatchMinutes(now) } }
    }

    fun keepMatch(now: KeptMatch?) {
        kept = now
        scope.launch { save { prefs.setKeptMatch(now) } }
    }

    // The match that goes on is as long, and has as many on each side, as when the player left it.
    fun goOn(match: KeptMatch) {
        resize(match.size)
        last(match.minutes)
    }

    fun nextTackles() {
        val now = Tackles.entries.after(tackles)
        tackles = now
        scope.launch { save { prefs.setTackles(now) } }
        changed(null)
    }

    fun keep(now: Team) {
        teams = teams + (now.size to now)
        scope.launch { save { prefs.setTeam(now) } }
    }

    // also: what is said after the item, when that does not tell of the change.
    fun choose(now: Team, also: String? = null) {
        keep(now)
        changed(also)
    }

    fun next() {
        val now = Strength.entries.after(strength)
        strength = now
        scope.launch { save { prefs.setStrength(now) } }
        changed(null)
    }
}
