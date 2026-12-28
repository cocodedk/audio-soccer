package dk.cocode.soccer.core.sim

// How strong the tackles of the full match are, chosen with the player's team (the tester, #239): a stronger one reaches further and wins
// the ball more often, and is more often a foul. reach: m from the ball. won and foul: the shares of the player's tackles that win the ball and that
// are fouls, and the same from behind; the others miss. The opponents go along, a little less: theirs is how many times as often they get the ball from
// the player's side as their strength says, and theirFoul how many of their tries at the player's ball that fail are fouls.
enum class Tackles(
    internal val reach: Double,
    internal val won: Double,
    internal val foul: Double,
    internal val wonBehind: Double,
    internal val foulBehind: Double,
    internal val theirs: Double,
    internal val theirFoul: Double,
) {
    GENTLE(1.8, 0.5, 0.04, 0.35, 0.12, 0.85, 0.04),
    MEDIUM(2.2, 0.65, 0.12, 0.45, 0.35, 1.0, 0.1),
    VERY_STRONG(2.4, 0.72, 0.2, 0.48, 0.48, 1.3, 0.2),
}
