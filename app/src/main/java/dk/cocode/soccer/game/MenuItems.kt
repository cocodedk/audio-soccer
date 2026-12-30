package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.RUNS
import dk.cocode.soccer.core.game.DRILL_STAGES
import dk.cocode.soccer.core.game.DUEL_LEVEL
import dk.cocode.soccer.core.game.FULL_LEVEL
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.MATCH_LEVEL
import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.game.TEAM_LEVEL
import dk.cocode.soccer.core.game.drillLevel
import dk.cocode.soccer.core.game.practiceLevel
import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.speech.Line
import dk.cocode.soccer.core.speech.Priority
import dk.cocode.soccer.core.text.UiStrings
import kotlin.random.Random

// How long a line of a menu may wait behind the one before it: a menu line is never dropped for being late.
internal const val MENU_WAIT_MS = 20000L

// How long one of the how-to-play lines may wait: all of them are queued at once and spoken in turn.
private const val HELP_WAIT_MS = 120000L

// The key of the how-to-play lines in the speech queue: while one is there, they are being read.
internal const val HELP_KEY = "help"

// The key of the option being said.
internal const val OPTION_KEY = "menu"

internal class Option(val text: String, val choose: () -> Unit)

// What choosing an option does: the session's side of the menus.
internal interface Choices {
    fun startLevel(n: Int, from: KeptMatch? = null) // from: the full match to go on with (#280)
    fun open(screen: Screen)
    fun home()
    fun nextLanguage()
    fun nextEngine()
    val voice: VoiceChoices // the speech's speed and volume
    val pad: PadChoices // the arrow buttons
    val rival: RivalChoice // the opponents' strength, how many there are, and how the player's team stands
    fun resume()
    fun giveUp()
    fun hearAgain()
    fun send(round: Int) // a round of the level just finished, by email to us (#79)
    fun copy(round: Int) // or on the clipboard (#237)
}

// The options of a screen, in order. engineLabel is asked for the name of the speech engine in use, by the Settings screen only;
// levelLabel for a level's option on Home or a stage's in the drill, given the level and its name; keptLabel for the match the player left.
internal fun optionsFor(
    screen: Screen,
    ui: UiStrings,
    engineLabel: () -> String,
    levelLabel: (Int, String) -> String,
    keptLabel: (KeptMatch) -> String,
    c: Choices,
): List<Option> {
    val back = Option(ui.backToMenu, c::home)
    val toDrill = Option(ui.speedDrill) { c.open(Screen.Drill) }
    val toPractice = Option(ui.practice) { c.open(Screen.Practices) }
    val toSettings = Option(ui.settings) { c.open(Screen.Settings) }
    val resume = Option(ui.resume, c::resume)
    return when (screen) {
        Screen.Home -> listOfNotNull(c.rival.kept?.let { match ->
            Option(keptLabel(match)) {
                c.rival.goOn(match)
                c.startLevel(FULL_LEVEL, match)
            }
        }) + ui.levelNames.mapIndexed { i, name -> Option(levelLabel(i + 1, name)) { c.startLevel(i + 1) } } + listOf(
            Option(levelLabel(MATCH_LEVEL, ui.match)) { c.startLevel(MATCH_LEVEL) }, // open from the start (#40)
            Option(ui.duel) { c.startLevel(DUEL_LEVEL) }, // and so is this (#111)
            Option(ui.team) { c.startLevel(TEAM_LEVEL) }, // and this (#129)
            Option(ui.full(c.rival.size, c.rival.minutes)) { c.startLevel(FULL_LEVEL) }, // and this (#152)
            toPractice,
            toDrill,
            Option(ui.learnSounds) { c.open(Screen.Learn) },
            Option(ui.howToPlay) { c.open(Screen.Help) },
            toSettings,
        )
        Screen.Settings -> listOf(Option(ui.language, c::nextLanguage), Option(ui.voiceEngine(engineLabel()), c::nextEngine)) +
            sound(ui, c) + headphoneCheck(ui, c) + arrows(ui, c) + Option(ui.opponent(c.rival.strength), c.rival::next) +
            Option(ui.teamSize(c.rival.size), c.rival::nextSize) + Option(ui.matchLength(c.rival.minutes), c.rival::nextLength) +
            Option(ui.yourTeam) { c.open(Screen.Tactics(paused = false)) } + back
        // A round holds the strings of its language, so mid-round only the speech's speed and volume change.
        Screen.PausedSettings -> sound(ui, c) + resume
        is Screen.Paused -> listOfNotNull(
            resume,
            Option(ui.settings) { c.open(Screen.PausedSettings) },
            Option(ui.yourTeam) { c.open(Screen.Tactics(paused = true)) }.takeIf { screen.level == FULL_LEVEL },
            Option(ui.giveUp, c::giveUp),
            if (screen.level == FULL_LEVEL) Option(ui.leaveMatch, c::home) else back,
        )
        // The summary of a drill stage or a practice goes back to their list, so the next try is a swipe or two away. The player chooses which
        // rounds to send us (the tester, #79), so each has an item of its own, after the ones used every time.
        is Screen.Summary -> listOf(Option(ui.hearAgain, c::hearAgain), when (listFor(screen.result.level)) { Screen.Drill -> toDrill; Screen.Practices -> toPractice; else -> back }) +
            screen.logs.indices.map { i -> Option(ui.sendRound(i + 1)) { c.send(i + 1) } } +
            screen.logs.indices.map { i -> Option(ui.copyRound(i + 1)) { c.copy(i + 1) } }
        // Every stage is open from the start, each one round, played as often as the player likes (#66).
        Screen.Drill -> (1..DRILL_STAGES).map { n -> Option(levelLabel(drillLevel(n), ui.stage(n))) { c.startLevel(drillLevel(n)) } } + back
        Screen.Practices -> Practice.entries.map { Option(ui.practiceName(it)) { c.startLevel(practiceLevel(it)) } } + back
        is Screen.Tactics -> tactics(ui, c, screen.paused) + if (screen.paused) resume else toSettings
        Screen.ButtonSounds -> swaps(ui, c.pad) + toSettings
        Screen.Help, Screen.Learn, Screen.HeadphoneCheck, is Screen.HandOver -> listOf(back)
        Screen.NoEngine, is Screen.Play, Screen.Arrange, is Screen.Place -> emptyList()
    }
}

private fun sound(ui: UiStrings, c: Choices) = listOf(
    Option(ui.speechSpeed(c.voice.dial.rate), c.voice::nextRate),
    Option(ui.speechVolume(c.voice.dial.volume), c.voice::nextVolume),
    Option(ui.sound(c.voice.headphones), c.voice::nextSound),
    Option(ui.rollingBall(c.voice.ball.rolling), c.voice::nextBall),
    Option(ui.looseBall(c.voice.ball.loose), c.voice::nextLoose),
)

// The left and right test, offered only while Sound is for headphones: on the speaker both ears hear the same.
private fun headphoneCheck(ui: UiStrings, c: Choices) =
    if (c.voice.headphones) listOf(Option(ui.headphoneCheck) { c.open(Screen.HeadphoneCheck) }) else emptyList()

// The arrow buttons (#62): on or off, and while on their size (#106), a shot button beside them (#135), a button to call the team
// back (#201) and the screens to arrange them and to swap their sounds (#166).
private fun arrows(ui: UiStrings, c: Choices) = listOf(Option(ui.arrows(c.pad.on), c.pad::toggle)) +
    if (!c.pad.on) emptyList() else listOf(
        Option(ui.arrowSize(c.pad.pad.small, c.pad.otherSizeFits), c.pad::nextSize),
        extra(c.pad, Arrow.SHOT, ui::shotButton),
        extra(c.pad, Arrow.DEFEND, ui::defendButton),
        Option(ui.arrange) { c.open(Screen.Arrange) },
        Option(ui.buttonSounds) {
            c.pad.unpick()
            c.open(Screen.ButtonSounds)
        },
    )

private fun extra(pad: PadChoices, a: Arrow, text: (Boolean) -> String) = Option(text(a in pad.pad.extras)) { pad.toggle(a) }

// How the player's team stands in the full match (#198), each in a place of their own if the player likes (#199), and who stays in a
// third (#200).
private fun tactics(ui: UiStrings, c: Choices, paused: Boolean) = with(c.rival.team) {
    listOf(
        Option(ui.system(lines, own != null)) { c.rival.choose(nextSystem()) },
        Option(ui.placeTeam) { c.open(Screen.Place(paused)) },
        Option(ui.scatter) { c.rival.choose(scattered(Random), ui.scattered) },
        Option(ui.stayBack(back)) { c.rival.choose(nextBack()) },
        Option(ui.stayForward(forward)) { c.rival.choose(nextForward()) },
        Option(ui.tackles(c.rival.tackles), c.rival::nextTackles),
    )
}

// Each arrow button with its sound; the one picked asks for the second (#177).
private fun swaps(ui: UiStrings, pad: PadChoices) = RUNS.map { a ->
    val text = ui.buttonSound(a, pad.soundOf(a))
    Option(if (a == pad.picked) ui.swapWith(text) else text) { pad.swapSound(a) }
}

// The text a screen shows above its options.
internal fun bodyFor(screen: Screen, ui: UiStrings): List<String> = when (screen) {
    Screen.Help -> ui.howToPlayLines
    is Screen.HandOver -> listOf(ui.handOver)
    Screen.NoEngine -> listOf(ui.noEngine)
    is Screen.Summary -> listOf(screen.result.summary)
    else -> emptyList()
}

// What the game says on entering a screen, or when the screen reader goes off on it. (The summary was spoken by the game.)
internal fun entryLines(screen: Screen, ui: UiStrings): List<Line> = when (screen) {
    Screen.Home -> listOf(menuLine(ui.greeting))
    Screen.Arrange -> listOf(menuLine(ui.arrangeIntro))
    is Screen.Place -> listOf(menuLine(ui.placeTeamIntro))
    Screen.ButtonSounds -> listOf(menuLine(ui.buttonSoundsIntro)) // and the first button (Stage.announce)
    is Screen.Paused -> listOf(menuLine(ui.paused)) // and the option the cursor is on (Stage.announce)
    Screen.Help -> ui.howToPlayLines.map { Line(it, Priority.HIGH, key = HELP_KEY, many = true, waitMs = HELP_WAIT_MS) }
    else -> emptyList()
}

internal fun menuLine(text: String) = Line(text, Priority.HIGH, waitMs = MENU_WAIT_MS)

// An option the player's finger came to: it cuts off what was being said, as TalkBack does.
internal fun optionLine(text: String) = Line(text, Priority.HIGH, cut = true, key = OPTION_KEY, waitMs = MENU_WAIT_MS)
