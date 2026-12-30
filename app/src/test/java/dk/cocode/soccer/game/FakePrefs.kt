package dk.cocode.soccer.game

import dk.cocode.soccer.core.audio.ArrowSounds
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.game.KeptMatch
import dk.cocode.soccer.core.game.MATCH_LENGTH
import dk.cocode.soccer.core.game.Records
import dk.cocode.soccer.core.input.Pad
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.sim.TEAM_SIZE
import dk.cocode.soccer.core.sim.TEAM_SIZES
import dk.cocode.soccer.core.sim.Team
import dk.cocode.soccer.core.text.Lang
import dk.cocode.soccer.platform.Prefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException

// The player's settings and records, kept in memory.
class FakePrefs(
    lang: Lang = Lang.EN,
    engine: String? = null,
    var failWrites: Boolean = false,
    records: Records = Records(),
    speechRate: Float? = null,
    speechVolume: Float = 1f,
    headphones: Boolean = false,
    arrows: Boolean = false,
    ballSound: BallSound = BallSound.RATTLE,
    strength: Strength = Strength.MEDIUM,
    teamSize: Int = TEAM_SIZE,
    match: KeptMatch? = null,
) : Prefs {
    private val balls = MutableStateFlow(ballSound)
    override val ballSound: Flow<BallSound> = balls

    fun ballSoundNow() = balls.value

    override suspend fun setBallSound(sound: BallSound) {
        if (failWrites) throw IOException("disk full")
        balls.value = sound
    }

    override val looseBall = MutableStateFlow(LooseBall.TILES)

    override suspend fun setLooseBall(sound: LooseBall) {
        if (failWrites) throw IOException("disk full")
        looseBall.value = sound
    }

    private val strengths = MutableStateFlow(strength)
    override val strength: Flow<Strength> = strengths

    fun strengthNow() = strengths.value

    private val howStrong = MutableStateFlow(Tackles.MEDIUM)
    override val tackles: Flow<Tackles> = howStrong

    fun tacklesNow() = howStrong.value

    override suspend fun setTackles(tackles: Tackles) {
        if (failWrites) throw IOException("disk full")
        howStrong.value = tackles
    }

    private val sizes = MutableStateFlow(teamSize)
    override val teamSize: Flow<Int> = sizes

    fun teamSizeNow() = sizes.value

    override suspend fun setTeamSize(size: Int) {
        if (failWrites) throw IOException("disk full")
        sizes.value = size
    }

    override val matchMinutes = MutableStateFlow(MATCH_LENGTH)

    override suspend fun setMatchMinutes(minutes: Int) {
        if (failWrites) throw IOException("disk full")
        matchMinutes.value = minutes
    }

    override val keptMatch = MutableStateFlow(match)

    override suspend fun setKeptMatch(match: KeptMatch?) {
        if (failWrites) throw IOException("disk full")
        keptMatch.value = match
    }

    private val kinds = MutableStateFlow(TEAM_SIZES.associateWith(Team::of))
    override val teams: Flow<Map<Int, Team>> = kinds

    fun teamNow(size: Int) = kinds.value.getValue(size)

    override suspend fun setTeam(team: Team) {
        if (failWrites) throw IOException("disk full")
        kinds.value += team.size to team
    }

    override suspend fun setStrength(strength: Strength) {
        if (failWrites) throw IOException("disk full")
        strengths.value = strength
    }

    private val arrowsOn = MutableStateFlow(arrows)
    private val pads = MutableStateFlow(Pad.DEFAULT)
    override val arrows: Flow<Boolean> = arrowsOn
    override val pad: Flow<Pad> = pads

    fun arrowsNow() = arrowsOn.value

    fun padNow() = pads.value

    override suspend fun setArrows(on: Boolean) {
        if (failWrites) throw IOException("disk full")
        arrowsOn.value = on
    }

    override suspend fun setPad(pad: Pad) {
        if (failWrites) throw IOException("disk full")
        pads.value = pad
    }

    private val soundsOf = MutableStateFlow(ArrowSounds())
    override val arrowSounds: Flow<ArrowSounds> = soundsOf

    fun arrowSoundsNow() = soundsOf.value

    override suspend fun setArrowSounds(sounds: ArrowSounds) {
        if (failWrites) throw IOException("disk full")
        soundsOf.value = sounds
    }

    private val langs = MutableStateFlow(lang)
    private val engines = MutableStateFlow(engine)
    private val kept = MutableStateFlow(records)
    private val rates = MutableStateFlow(speechRate)
    private val volumes = MutableStateFlow(speechVolume)
    private val phones = MutableStateFlow(headphones)
    override val headphones: Flow<Boolean> = phones

    fun headphonesNow() = phones.value
    override val lang: Flow<Lang> = langs
    override val enginePkg: Flow<String?> = engines
    override val records: Flow<Records> = kept
    override val speechRate: Flow<Float?> = rates

    fun speechRateNow() = rates.value

    override val speechVolume: Flow<Float> = volumes

    fun speechVolumeNow() = volumes.value

    fun recordsNow() = kept.value

    fun langNow() = langs.value

    fun enginePkgNow() = engines.value

    // A write that fails changes nothing, as a DataStore whose file cannot be written.
    override suspend fun setLang(lang: Lang) {
        if (failWrites) throw IOException("disk full")
        langs.value = lang
    }

    override suspend fun setSpeechVolume(volume: Float) {
        if (failWrites) throw IOException("disk full")
        volumes.value = volume
    }

    override suspend fun setHeadphones(on: Boolean) {
        if (failWrites) throw IOException("disk full")
        phones.value = on
    }

    override suspend fun setSpeechRate(rate: Float?) {
        if (failWrites) throw IOException("disk full")
        rates.value = rate
    }

    override suspend fun setEngine(pkg: String) {
        if (failWrites) throw IOException("disk full")
        engines.value = pkg
    }

    override suspend fun setRecords(records: Records) {
        if (failWrites) throw IOException("disk full")
        kept.value = records
    }
}
