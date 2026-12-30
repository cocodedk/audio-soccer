package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.audio.ArrowTone
import dk.cocode.soccer.core.audio.BallSound
import dk.cocode.soccer.core.audio.LooseBall
import dk.cocode.soccer.core.sim.Strength
import dk.cocode.soccer.core.sim.Tackles
import dk.cocode.soccer.core.input.Arrow

// English: the lines of the menus, settings, hand-over and pause screens, and how to play. From prototype/js/i18n/
// en-phone.js where it has them, trimmed as the owner approved on 2026-11-13; the rest is new. The kicking tip is
// the last line of how to play, not part of the intro.
private fun String.capital() = replaceFirstChar { it.uppercase() }

internal object EnUi : UiStrings {
    override val greeting = "Audio Soccer. Hold a finger on the screen to hear the options, or swipe to move through them. Tap to hear the option again, double-tap to choose."
    override val levelNames = listOf(
        "Find the ball",
        "Score a goal",
        "Beat the keeper",
    )
    override val match = "Match: five minutes to score as many goals as you can"
    override val duel = "One against one: five minutes against an opponent"
    override val team = "Two against two: five minutes with a teammate"
    override fun keptMatch(size: Int, standing: String) = "Go on with your match: $size against $size. $standing"
    override fun full(size: Int, minutes: Int) = "Full match: $size against $size, $minutes minutes"
    override val practice = "Practise free kicks, corners and penalties"
    override fun practiceName(kind: Practice) = when (kind) { Practice.FREE_KICKS -> "Free kicks"; Practice.CORNERS -> "Corners"; Practice.PENALTIES -> "Penalties" }
    override val speedDrill = "Speed drill: stop the rolling ball"
    override fun stage(n: Int) = "Stage $n"
    override fun arrows(on: Boolean) = if (on) "Arrow buttons: on" else "Arrow buttons: off"
    override fun arrowSize(small: Boolean, fits: Boolean) =
        if (!small) "Arrow button size: normal" else "Arrow button size: small" + if (fits) "" else ". To make them normal, first move them apart."
    override fun shotButton(on: Boolean) = if (on) "Shot button: on. Press it to kick, and hold it for a stronger shot. A tap anywhere else does not kick." else "Shot button: off"
    override fun defendButton(on: Boolean) = if (on) "Defend button: on. In the full match, press it to call your whole team back to defend. Press it again to send them to their places. Hold it to start tackling by yourself, and hold it again to stop. While you have the ball, press it for a long pass." else "Defend button: off"
    override val arrange = "Arrange the buttons"
    override val arrangeIntro =
        "Drag each button to where you want it. To duplicate a button, tap it twice. With a screen reader, double-tap and hold a button, then drag it. When you are done, use the back gesture."
    override val buttonSounds = "Sounds of the arrow buttons"
    override val buttonSoundsIntro = "Choose a button, then choose another one. The two swap their sounds."
    override fun swapWith(button: String) = "$button. Now choose the button to swap it with, or this one again to change nothing."
    override fun buttonSound(a: Arrow, sound: ArrowTone) = "${arrowName(a).capital()}: " +
        when (sound) {
            ArrowTone.BREEZE -> "breeze"
            ArrowTone.HUM -> "low hum"
            ArrowTone.WAVES -> "waves"
            ArrowTone.CHIRR -> "cricket"
            ArrowTone.NOTE -> "note"
            ArrowTone.PULSE -> "pulse"
        }
    override fun arrowName(a: Arrow) = (if (a.isCopy) "the second " else "the ") +
        when (a.of) { Arrow.UP -> "up button"; Arrow.DOWN -> "down button"; Arrow.LEFT -> "left button"; Arrow.RIGHT -> "right button"; Arrow.DEFEND -> "defend button"; Arrow.SHOT -> "shot button"; else -> error("$a") }
    override fun placed(name: String) = "${name.capital()} is placed."
    override fun duplicate(a: Arrow) = if (a.isCopy) "remove this button" else "duplicate this button"
    override fun duplicated(copy: String) = "You now have ${copy.replaceFirst("the", "a")}. Drag it to where you want it. To remove it, tap it twice."
    override fun removed(copy: String) = "${copy.capital()} is removed."
    override fun cantPlace(name: String) = "You can't put it here: it would cover $name."
    override val learnSounds = "Learn the sounds"
    override val headphoneCheck = "Headphone check: left ear, then right ear"
    override val howToPlay = "How to play"
    override val howToPlayLines = listOf(
        "Put a finger anywhere on the screen and drag it the way you want to run.",
        "Up the screen is toward the goal. Keep your finger down to keep running, and lift it to stop.",
        "Tap to kick, with any finger, even while you steer.",
        "Tap with two fingers to hear where you are.",
        "Tap with three fingers to pause, and again to go on playing.",
        "A kick goes straight up the pitch. Line up with the goal, within about twenty metres, and kick.",
    )
    override val settings = "Settings"
    override val language = "Language: English"
    override fun voiceEngine(name: String) = "Voice: $name"
    override fun speechSpeed(rate: Float?) = "Speech speed: " + when (rate) {
        null -> "as set on the phone"
        NORMAL_RATE -> "normal"
        else -> "${percentOf(rate)} percent"
    }
    override fun speechVolume(volume: Float) = "Speech volume: " + if (volume == FULL_VOLUME) "full" else "${percentOf(volume)} percent"
    override fun sound(headphones: Boolean) =
        if (headphones) "Sound: for headphones, louder, from left and right" else "Sound: for the phone's speaker"
    override fun rollingBall(sound: BallSound) = "Rolling ball: " + when (sound) {
        BallSound.RATTLE -> "rattle"
        BallSound.WOOD -> "on wood"
        BallSound.TILE -> "on tiles"
        BallSound.GLASS -> "on glass"
    }
    override fun looseBall(sound: LooseBall) = "Rolling ball in the full match, when no opponent has it: " + when (sound) {
        LooseBall.TILES -> "on tiles"
        LooseBall.GLASS -> "on glass"
    }
    override fun matchLength(minutes: Int) = "Length of the full match, both halves together: $minutes minutes"
    override fun teamSize(size: Int) = "Players on each side in the full match, with the goalkeeper: $size"
    override val yourTeam = "Your team in the full match"
    override fun system(lines: List<Int>, own: Boolean) = lines.joinToString(" ").let { if (own) "System: your own places. Choose this to go back to $it." else "System, from defence to attack: $it" }
    override val placeTeam = "Place your players with your finger"
    override val placeTeamIntro =
        "The screen is the pitch, with your goal at the bottom. Touch it to hear the player nearest to your finger. Drag to take that player along, and lift your finger where you want them. With a screen reader, double-tap and hold, then drag. When you are done, use the back gesture."
    override fun playerAt(n: Int, fromGoal: Int, fromSide: Int, left: Boolean) = "Player $n, $fromGoal metres from your goal line, $fromSide metres from the ${if (left) "left" else "right"}"
    override fun tooNear(n: Int) = "Too close to player $n, so this player went back"
    override val scatter = "Scatter your players over the pitch"
    override val scattered = "They stand in new places now"
    override fun stayBack(n: Int) = "Players who stay in the defending third: ${count(n)}"
    override fun stayForward(n: Int) = "Players who stay in the attacking third: ${count(n)}"
    private fun count(n: Int) = if (n == 0) "none" else "$n"
    override fun tackles(how: Tackles) = "Tackles, yours and your opponents': " + when (how) {
        Tackles.GENTLE -> "gentle"
        Tackles.MEDIUM -> "medium"
        Tackles.VERY_STRONG -> "very strong"
    }
    override fun opponent(strength: Strength) = "Opponents: " + when (strength) {
        Strength.EASY -> "easy"
        Strength.MEDIUM -> "medium"
        Strength.HARD -> "hard"
    }
    override val resume = "Resume"
    override val paused = "Paused"
    override val giveUp = "Give up this round"
    override val backToMenu = "Back to menu"
    override val leaveMatch = "Back to menu. You can go on with this match later."
    override val hearAgain = "Hear again"
    override fun sendRound(round: Int) = "Send round $round to the developer. This opens your email app, so if you use a screen reader, turn it on first."
    override fun copyRound(round: Int) = "Copy round $round, to paste it into an email yourself."
    override val copied = "Copied. You can now paste it into an email."
    override val noMail = "This phone has no email app, so the round was not sent."
    override val handOver = "Turn your screen reader off now."
    override val dragIntro = listOf(
        "Put a finger anywhere on the screen and drag it the way you want to run. Up the screen is toward the goal. Keep your finger down to keep running, and lift it to stop.",
        "Tap to kick, with any finger, even while you steer.",
    )
    override val noEngine = "This phone has no speech engine, so the game cannot speak. Install one, for example eSpeak. After installing it, open the speech engine's own app once, so it can get its voices ready. Then open the game again."
    override val englishOnly = "This voice cannot speak Persian, so the game speaks English."
}
