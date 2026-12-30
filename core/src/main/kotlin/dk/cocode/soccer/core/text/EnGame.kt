package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.game.Part
import dk.cocode.soccer.core.sim.Body

// English: what the game says. From prototype/js/i18n/en.js, word for word, but for the records lines, which are new.
internal object EnGame : GameStrings {
    // describe.js: clock positions, thirds, where am I, the goal guide
    override fun metres(n: Int) = plural(n, "metre")
    override val clockFeet = "at your feet"
    override fun clockAt(hour: Int, metres: String) = "$hour o'clock, $metres"
    override val thirds = listOf(
        "Defending third",
        "Middle third",
        "Attacking third",
    )
    override val sideLeft = "by the left board"
    override val sideRight = "by the right board"
    override val sideCentre = "centre"
    override val dirLeft = "left"
    override val dirRight = "right"
    override fun wherePlace(third: String, side: String) = "$third, $side."
    override fun whereBall(pos: String) = "Ball $pos."
    override fun whereGuide(text: String) = "$text."
    override fun whereKeeper(pos: String) = "Keeper $pos."
    override fun whereRound(round: Int, total: Int, text: String) = "Round $round of $total. $text"
    override fun guideHead(m: String) = "Goal, $m"
    override fun guideFar(head: String) = "$head, far out for a shot"
    override fun guideAhead(head: String) = "$head, straight ahead"
    override fun guideSlightly(head: String, side: String) = "$head, slightly $side"
    override fun guideMove(head: String, m: String, side: String) = "$head, move $m $side"

    // spoken side calls (speakers mode) and ambient cues
    override val callAhead = "ahead"
    override val callLeft = "left"
    override val callRight = "right"
    override val callBehind = "behind"
    override val callBack = "back"
    override val boardCallLeft = "left board"
    override val boardCallRight = "right board"
    override val behind = "Ball behind you"

    // game events
    override fun gotIt(time: String) = "Got it. $time seconds."
    override val gotBall = "Got the ball"
    override val goodTackle = "Good tackle!"
    override val goal = "Goal!"
    override val saved = "Saved!"
    override val post = "Post!"
    override fun wide(side: String) = "Wide $side"
    override fun wideGoal(side: String) = "Wide $side of the goal"
    override val voy = "Voy!"
    override val noKick = "You need the ball to kick"
    override val timeUp = "Time is up."
    override val drillTask = "Stop the ball before it reaches your goal."
    override fun stageIntro(stage: Int, task: String) = "Stage $stage. $task"
    override fun stageStopped(stage: Int, time: String, metres: String) = "Stage $stage: stopped in $time seconds, $metres from your goal."
    override fun stageMissed(stage: Int) = "Stage $stage: not stopped."
    override val ballPast = "The ball reached your goal."
    override val gaveUp = "Round given up."
    override val nextRound = "Next round in a moment."

    // levels.js: the levels are numbered from 1 (the drill's stages have their own lines)
    override fun levelTask(level: Int) = listOf("Find the ball.", "Score a goal.", "Beat the keeper.")[level - 1]
    override fun levelMiss(level: Int) = listOf("not found", "not scored", "not scored")[level - 1]
    override fun roundIntro(round: Int, task: String) = "Round $round. $task"
    override fun summaryDone(level: Int) = "Level $level done."
    override fun summaryTimes(head: String, list: String) = "$head Times: $list."
    override val summarySep = ", "

    // records: new, not from the trial
    override fun bestTime(time: String) = "Best $time seconds."
    override fun newRecord(time: String) = "New record: $time seconds."
    override val allWon = "Every round won."

    // the match: new, not from the trial
    override val matchIntro = "Match. You have five minutes. Score as many goals as you can."
    override fun goals(n: Int) = if (n == 0) "no goals" else plural(n, "goal")
    override fun soFar(goals: String) = "So far $goals."
    override fun timeLeft(minutes: Int, seconds: Int, part: Part): String {
        val m = plural(minutes, "minute").takeIf { minutes > 0 }
        val s = plural(seconds, "second").takeIf { seconds > 0 || minutes == 0 }
        val left = listOfNotNull(m, s).joinToString(" ") + " left"
        return when (part) { Part.WHOLE -> "$left."; Part.FIRST -> "$left in the first half."; Part.SECOND -> "$left in the second half."; Part.ADDED -> "Added time: $left." }
    }
    override fun turn(n: Int, of: Int, kind: Practice, ours: Boolean) = "Kick $n of $of. ${if (ours) "Your" else "Your opponent's"} ${when (kind) { Practice.FREE_KICKS -> "free kick"; Practice.CORNERS -> "corner"; Practice.PENALTIES -> "penalty" }}."
    override fun aimHint(kind: Practice) = "Hold left or right to aim. " + when (kind) {
        Practice.FREE_KICKS -> "A short press of the shot button passes, and a longer one shoots."
        Practice.CORNERS -> "A long press of the shot button shoots at the goal."
        Practice.PENALTIES -> "Hold the shot button longer for a stronger shot."
    }
    override val guardHint = "You are the goalkeeper. Tap the middle of the screen when you are ready, and then move left or right to the ball."
    override val noGoal = "No goal."
    override val youSaved = "You stopped the ball!"
    override fun practiceOver(score: String) = "The practice is over. $score"
    override val startHalf = "Tap the middle of the screen to start the second half."
    override fun goesOn(ours: Boolean) = "The match goes on. ${if (ours) "You have" else "Your opponent has"} the ball."
    override fun halfTime(score: String) = "Half-time. $score Your opponent starts the second half."
    override fun matchOver(goals: String) = "Match over: $goals."
    override fun mostGoals(goals: String) = "Best $goals."
    override fun newGoalRecord(goals: String) = "New record: $goals."

    // the one-against-one match
    override val duelIntro = "One against one. You have five minutes. Score more goals than your opponent."
    override val allBack = "Everybody back"
    override val toPlaces = "Back to your places"
    override val haveBall = "Your team has the ball"
    override val onlyInFull = "This button is for the full match"
    override val rivalShoots = "Shot!"
    override val ownClears = "Your keeper kicks it away"
    override val keeperClears = "The other keeper kicks it away"
    override val ownSaved = "Your keeper saved it!"
    override val conceded = "Goal for your opponent!"
    override fun hit(on: Body) = "It hits " + when (on) { Body.RIVAL -> "your opponent!"; Body.PLAYER -> "you!"; Body.MATE -> "your teammate!"; Body.KEEPER -> "the keeper!" }
    override fun score(you: Int, rival: Int) = "You $you, opponent $rival."
    override fun whereRival(pos: String) = "Opponent $pos."
    override fun duelOver(you: Int, rival: Int) = "Match over. " + when {
        you > rival -> "You won $you to $rival."
        you == rival -> "A draw, $you to $rival."
        else -> "You lost $you to $rival."
    }

    // the two-against-two match
    override val teamIntro = "Two against two. You have five minutes. Hold left or right and kick to pass to your teammate."
    override fun fullIntro(size: Int, minutes: Int) =
        "$size against $size. You have $minutes minutes, in two halves. You are always the player nearest to the ball, and a short sound tells you when you become another one. Teammates call with one word where they are. To pass, hold that direction and kick."
    override fun here(side: String) = "Here, $side!"
    override val mateBall = "Your teammate has the ball"
    override val matePasses = "Pass to you!"
    override val mateShoots = "Your teammate shoots!"
    override fun whereMate(pos: String) = "Teammate $pos."

    private fun whose(ours: Boolean) = if (ours) "for you" else "for your opponent"
    override fun throwIn(ours: Boolean, side: String) = "Throw-in ${whose(ours)}, on the $side."
    override fun corner(ours: Boolean, side: String) = "Corner ${whose(ours)}, on the $side."
    override val ownKeeperOut = "Your keeper pushed it behind the goal."
    override fun goalKick(ours: Boolean) = "Goal kick ${whose(ours)}."
    override fun freeKick(ours: Boolean) = "Foul. Free kick ${whose(ours)}."
    override fun offside(ours: Boolean) = "Offside. Free kick ${whose(ours)}."
    override val tacklesOn = "Tackles on"
    override val tacklesOff = "Tackles off"
    override val crossHint = "Kick to send the ball to your teammate, in front of the goal."
    override val dirForward = "forward"
    override val dirBack = "back"
    override fun moveBy(m: String, way: String) = "$m $way"
    override fun moveBoth(a: String, b: String) = "$a and $b"
    override fun blockMove(move: String) = "To be in the way of the shot, move $move."

    // the sound tour
    override val learnEnd = "That is all the sounds."
    override val learnCalls = "A voice calls where the target is."
    override val learnTarget = "The target is the ball, or the goal when you have the ball."
    override val learnAhead = "Ball ticking, ahead of you."
    override val learnBehind = "The same ball, behind you. It sounds duller."
    override val learnChimeNear = "The goal chime, when you are in line with the goal. It beeps faster the closer you get."
    override val learnChimeLeft = "You are to the left of the goal. It is on your right."
    override val learnChimeRight = "You are to the right of the goal. It is on your left."
    override val learnBoard = "A knock on a board."
    override val learnFeet = "Your footsteps."
    override val learnVoy = "The keeper shouts voy."
    override val learnGot = "You get the ball."
    override val learnLost = "Your opponent gets the ball."
    override val learnFree = "Nobody has the ball."
    override val learnPassed = "You pass an opponent, or an opponent passes you."
    override val learnChange = "In the full match: you are now another player of your team."
    override fun learnRival(side: String) = "In the full match: an opponent runs with the ball on your $side."
    override fun learnLoose(side: String) = "In the full match: the ball rolls on your $side, and no opponent has it."
    override val learnPressing = "In the full match: you have the ball, and an opponent comes near, straight ahead of you."
    override val learnPressingBehind = "The same, but the opponent is behind you. This sound is lower."
    override val learnEdge = "The ball is near the edge of the pitch."
}

private fun plural(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"
