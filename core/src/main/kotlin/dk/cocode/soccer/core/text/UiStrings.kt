package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.audio.ArrowTone
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.input.Arrow
import kotlin.math.roundToInt

private const val PERCENT = 100
internal const val NORMAL_RATE = 1f // the engine's normal speed, said as "normal"
internal const val FULL_VOLUME = 1f // said as "full"

// A speech rate or volume, a share of normal speed or full volume, as the percent the Settings item says.
internal fun percentOf(share: Float) = (share * PERCENT).roundToInt()

// The lines of the menus, settings, hand-over and pause screens, and how to play: what the app takes of the trial's
// en-phone.js (drag steering only), plus the lines only the app has. Tilt, the keyboard, the page's own chrome, the
// voice check and the results table have no strings here. The words of the game itself are in GameStrings.
interface UiStrings {
    val greeting: String // spoken on Home when the screen reader is off
    val levelNames: List<String> // the level items, in order
    val match: String // the Home item that starts the match
    val duel: String // the Home item that starts the one-against-one match
    val team: String // and the two-against-two (#129)
    fun keptMatch(size: Int, standing: String): String // the full match the player left (#280)
    fun full(size: Int, minutes: Int): String // and the full match, with so many on each side (#152)
    val practice: String // the list of the three (#281)
    fun practiceName(kind: Practice): String
    val speedDrill: String // the Home item that opens the drill's stages
    fun stage(n: Int): String // a stage of the drill on its menu
    val learnSounds: String
    fun arrows(on: Boolean): String // the Settings item that turns the arrow buttons on and off
    fun arrowSize(small: Boolean, fits: Boolean): String // the size of the arrow buttons; fits: the other size has room
    fun shotButton(on: Boolean): String // the shot button beside the arrows (#135): on, a tap no longer kicks
    fun defendButton(on: Boolean): String // the button that calls everybody back in the full match (#201)
    val arrange: String // the Settings item that opens the screen to place them
    val arrangeIntro: String // said on that screen
    val buttonSounds: String // the Settings item that opens the screen to swap their sounds (#166)
    val buttonSoundsIntro: String // said on that screen
    fun swapWith(button: String): String // the item of the button chosen first, given its text (#177)
    fun buttonSound(a: Arrow, sound: ArrowTone): String // its item for a button, with the sound it makes
    fun arrowName(a: Arrow): String // a button, "the up button"
    fun placed(name: String): String // a button let go where it may stay
    fun duplicate(a: Arrow): String // what a double tap on a button does there, for a screen reader to say: "duplicate this button"
    fun duplicated(copy: String): String // there is a copy of it, named (#151)
    fun removed(copy: String): String // and now there is not
    fun cantPlace(name: String): String // a button let go on top of the one named, so it went back
    val headphoneCheck: String // the Settings item, shown while Sound is for headphones: a kick in each ear
    val howToPlay: String // the menu item
    val howToPlayLines: List<String> // what it says: the phone gestures
    val settings: String
    val language: String // the Settings item, with the current language: "Language: English"
    fun voiceEngine(name: String): String // the Settings item, with the current speech engine
    fun speechSpeed(rate: Float?): String // the Settings item, with the speech rate chosen: null is the phone's own
    fun speechVolume(volume: Float): String // the Settings item, with the share of full volume chosen
    fun sound(headphones: Boolean): String // the Settings item: the game's sounds made for the speaker or for headphones
    fun rollingBall(sound: BallSound): String // the Settings item: what a rolling ball sounds like (#87)
    fun looseBall(sound: LooseBall): String // and one no opponent has, in the full match (#268)
    fun opponent(strength: Strength): String // the Settings item: how strong he is, one against one (#127)
    fun matchLength(minutes: Int): String // how long the full match is (#273)
    fun teamSize(size: Int): String // and the one for how many are on each side in the full match (#152)
    val yourTeam: String // the item that opens the screen for how the player's team stands there, and its three items (#198, #200)
    fun system(lines: List<Int>, own: Boolean): String // own: the player's own places are used in its place
    val placeTeam: String // opens the screen to place them with a finger (#199)
    val placeTeamIntro: String // said on that screen
    fun playerAt(n: Int, fromGoal: Int, fromSide: Int, left: Boolean): String // one of them and where they stand, in metres
    fun tooNear(n: Int): String // let go on another one, so back again
    val scatter: String // puts them anywhere
    val scattered: String
    fun stayBack(n: Int): String // how many keep to the defending third
    fun stayForward(n: Int): String // and to the attacking third
    fun tackles(how: Tackles): String
    val resume: String
    val paused: String // said when the pause menu opens
    val giveUp: String
    val backToMenu: String
    val leaveMatch: String // the same from the full match, which is kept (#280)
    val hearAgain: String
    fun sendRound(round: Int): String // on a level's summary: the round by email to us, one item for each (#79)
    fun copyRound(round: Int): String // the same, for a player who writes the email themselves (#237)
    val copied: String
    val noMail: String // the phone has no email app to send it with
    val handOver: String // shown while the screen reader is still on: turn it off
    val dragIntro: List<String> // spoken before the first round: run, stop, kick
    val noEngine: String
    val englishOnly: String
}
