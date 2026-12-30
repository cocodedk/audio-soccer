package dk.cocode.soccer.platform

import dk.cocode.soccer.core.audio.ArrowSounds
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.core.cues.Buzz
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.speech.Voice
import dk.cocode.soccer.core.text.Lang
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// The phone's side of the game as the game session sees it: one small interface per adapter, so the session can be
// driven with fakes in tests. The adapters hold no game logic.

// A speech engine installed on the phone: its package name and the name the player knows it by.
data class Engine(val pkg: String, val label: String)

// LOADING: the engine is starting, or is up but has not yet been heard to work. READY: it has started a line. NO_ENGINE: there
// is none, it failed to start, it will not speak English, or it was shut down.
enum class TtsState { LOADING, READY, NO_ENGINE }

// The phone's text-to-speech. A line is spoken in the language chosen by useLanguage, once the state is READY.
interface Speech : Voice {
    val state: StateFlow<TtsState>
    fun engines(): List<Engine>

    // The package of the engine that speaks: the one asked for if it is installed, or else the system's default. Null if the phone
    // does not say.
    fun currentEngine(): String?

    // Chooses the language to speak and returns the one the engine will really speak: Persian only if the engine has it,
    // English otherwise. Call it once the state is READY, and with the engine stopped (Talk does): see Talk.speakLanguage.
    fun useLanguage(lang: Lang): Lang
    fun shutdown()
}

// Whether the player has a screen reader on (touch exploration), kept current.
interface Reader {
    val on: StateFlow<Boolean>

    // What on the phone may hold the touches back, for a round the player sends us (#197): the services that are on, and the screen's size.
    fun phone(): String
}

interface Haptics {
    fun buzz(b: Buzz)
}

// The player's own email app. compose() opens it with an email to us, already written, for the player to read and send or not,
// and returns true; with no such app it shows noApp, which a screen reader reads, and returns false.
// copy() puts the same on the clipboard, for an email the player writes, and shows done, which a screen reader reads.
interface Mail {
    fun compose(title: String, text: String, noApp: String): Boolean
    fun copy(title: String, text: String, done: String)
}

// The game's sounds playing: start() opens the output and keeps the mixer rendering into it, stop() closes it.
interface Audio {
    fun start()
    fun stop()
}

// What the player chose, and the records they set. A language not chosen yet follows the phone's; no engine chosen means the
// system's default.
interface Prefs {
    val lang: Flow<Lang>
    val enginePkg: Flow<String?>
    val records: Flow<Records>
    val speechRate: Flow<Float?> // null: the phone's own
    val speechVolume: Flow<Float> // a share of full volume, full if none was chosen
    val headphones: Flow<Boolean> // the Sound setting: false (the phone's speaker) if none was chosen
    val strength: Flow<Strength> // the opponents', in the matches: medium if none was chosen
    val tackles: Flow<Tackles> // the full match's: medium if none was chosen
    val teamSize: Flow<Int> // how many are on each side in the full match: TEAM_SIZE if none was chosen
    val matchMinutes: Flow<Int> // how long that match is: MATCH_LENGTH if none was chosen
    val keptMatch: Flow<KeptMatch?> // the full match the player left, to go on with
    val teams: Flow<Map<Int, Team>> // how the player's team stands there, for each size: the first system if none was chosen
    val ballSound: Flow<BallSound> // a rolling ball's: the rattle if none was chosen
    val looseBall: Flow<LooseBall> // one no opponent has, in the full match: on tiles if none was chosen
    val arrows: Flow<Boolean> // the arrow buttons: off if none was chosen
    val pad: Flow<Pad> // where the arrow buttons are: Pad.DEFAULT if none was kept
    val arrowSounds: Flow<ArrowSounds> // which sound each arrow button makes
    suspend fun setLang(lang: Lang)
    suspend fun setEngine(pkg: String)
    suspend fun setRecords(records: Records)
    suspend fun setSpeechRate(rate: Float?)
    suspend fun setSpeechVolume(volume: Float)
    suspend fun setHeadphones(on: Boolean)
    suspend fun setStrength(strength: Strength)
    suspend fun setTackles(tackles: Tackles)
    suspend fun setTeamSize(size: Int)
    suspend fun setMatchMinutes(minutes: Int)
    suspend fun setKeptMatch(match: KeptMatch?)
    suspend fun setTeam(team: Team)
    suspend fun setBallSound(sound: BallSound)
    suspend fun setLooseBall(sound: LooseBall)
    suspend fun setArrows(on: Boolean)
    suspend fun setPad(pad: Pad)
    suspend fun setArrowSounds(sounds: ArrowSounds)
}
