package dk.cocode.soccer.game

import dk.cocode.soccer.core.game.LevelResult

// Where the player is. Play, Paused and HandOver name the level; Summary holds what the level came to,
// and the log of each of its rounds, which the player may send us (#79).
sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object Help : Screen
    data object Learn : Screen
    data object HeadphoneCheck : Screen // the left and right test, opened from Settings
    data object Drill : Screen // the speed drill's stages, opened from Home
    data object Arrange : Screen // where the arrow buttons go, opened from Settings (#62)
    data object ButtonSounds : Screen // which sound each arrow button makes, opened from Settings (#166)
    data object NoEngine : Screen // no speech engine, or it will not start: nothing the game says can be heard
    data class HandOver(val level: Int) : Screen // waiting for the screen reader to go off
    data class Play(val level: Int) : Screen
    data class Paused(val level: Int) : Screen
    data object PausedSettings : Screen // Settings, opened from the pause menu
    data class Tactics(val paused: Boolean) : Screen // how the player's team stands in the full match, from Settings or its pause menu (#198)
    data class Place(val paused: Boolean) : Screen // to place them with a finger, opened from there (#199)
    data class Summary(val result: LevelResult, val logs: List<String>) : Screen
}

// The form a screen change takes in the SoccerEvent log, which the end-to-end script reads: "Play(level=2)".
internal val Screen.logName: String
    get() = if (this is Screen.Summary) "Summary(level=${result.level})" else toString()

// The sound tour and the headphone check: both run a Learn.
internal val Screen.isTour: Boolean get() = this === Screen.Learn || this === Screen.HeadphoneCheck

// Play and the tours make sound: the audio output runs on them and on nothing else.
internal val Screen.makesSound: Boolean get() = this is Screen.Play || isTour

// The menus that say the option the cursor is on as they open.
internal val Screen.saysOption: Boolean
    get() = this is Screen.Paused || this is Screen.Tactics || this in listOf(Screen.Settings, Screen.PausedSettings, Screen.Drill, Screen.ButtonSounds)
