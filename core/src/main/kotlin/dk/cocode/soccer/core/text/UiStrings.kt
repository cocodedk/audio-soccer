package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.input.Arrow
import dk.cocode.soccer.core.input.ArrowSize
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
    val speedDrill: String // the Home item that opens the drill's stages
    fun stage(n: Int): String // a stage of the drill on its menu
    val learnSounds: String
    fun arrows(on: Boolean): String // the Settings item that turns the arrow buttons on and off
    fun arrowSize(size: ArrowSize, crowded: Boolean): String // the Settings item that cycles their size, and says when they overlap
    val arrange: String // the Settings item that opens the screen to place them
    val arrangeIntro: String // said on that screen
    fun arrowName(a: Arrow): String // a button, "the up button"
    fun placed(name: String): String // a button let go where it may stay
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
    val resume: String
    val paused: String // said when the pause menu opens
    val giveUp: String
    val backToMenu: String
    val hearAgain: String
    val handOver: String // shown while the screen reader is still on: turn it off
    val dragIntro: List<String> // spoken before the first round: run, stop, kick
    val noEngine: String
    val englishOnly: String
}
