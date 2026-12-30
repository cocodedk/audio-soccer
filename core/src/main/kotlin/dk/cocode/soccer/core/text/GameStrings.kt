package dk.cocode.soccer.core.text

import dk.cocode.soccer.core.game.Practice
import dk.cocode.soccer.core.game.Part
import dk.cocode.soccer.core.sim.Body

// What the game says, from prototype/js/i18n/en.js. (UiStrings has what the app takes of the page text in en-ui.js and the
// phone test in en-phone.js.) A {slot} of the JS text is a
// parameter: Int where the slot held a number, String where the caller has already formatted it. The Persian
// implementation turns every ASCII digit that reaches a result into a Persian one, as fa.js digits() does.
interface GameStrings {
    fun metres(n: Int): String // "1 metre", "3 metres"

    // describe.js: clock positions, thirds, where am I, the goal guide
    val clockFeet: String
    fun clockAt(hour: Int, metres: String): String
    val thirds: List<String>
    val sideLeft: String
    val sideRight: String
    val sideCentre: String
    val dirLeft: String
    val dirRight: String
    fun wherePlace(third: String, side: String): String
    fun whereBall(pos: String): String
    fun whereGuide(text: String): String
    fun whereKeeper(pos: String): String
    fun whereRound(round: Int, total: Int, text: String): String
    fun guideHead(m: String): String
    fun guideFar(head: String): String
    fun guideAhead(head: String): String
    fun guideSlightly(head: String, side: String): String
    fun guideMove(head: String, m: String, side: String): String

    // spoken side calls (speakers mode) and ambient cues
    val callAhead: String
    val callLeft: String
    val callRight: String
    val callBehind: String
    val callBack: String // a teammate behind the player calls for the ball, in the full match
    val boardCallLeft: String
    val boardCallRight: String
    val behind: String

    // game events
    fun gotIt(time: String): String
    val gotBall: String
    val goodTackle: String // in its place after a tackle (#238)
    val goal: String
    val saved: String
    val post: String
    fun wide(side: String): String
    fun wideGoal(side: String): String
    val voy: String
    val noKick: String
    val timeUp: String
    val ballPast: String // the drill's ball reached the player's goal
    val drillTask: String // the speed drill's task, after the stage
    fun stageIntro(stage: Int, task: String): String // "Stage 3. Stop the ball…"
    fun stageStopped(stage: Int, time: String, metres: String): String // the summary of a stage: its time and the metres left
    fun stageMissed(stage: Int): String
    val gaveUp: String
    val nextRound: String

    // levels.js: the levels are numbered from 1 (the drill's stages have their own lines)
    fun levelTask(level: Int): String
    fun levelMiss(level: Int): String
    fun roundIntro(round: Int, task: String): String
    fun summaryDone(level: Int): String
    fun summaryTimes(head: String, list: String): String
    val summarySep: String

    // records, which the trial does not have: a level's best time on its menu option, a new one and every round won in
    // the summary (and on the option)
    fun bestTime(time: String): String
    fun newRecord(time: String): String
    val allWon: String

    // the match (#40)
    val matchIntro: String
    fun goals(n: Int): String // "no goals", "1 goal", "3 goals"
    fun soFar(goals: String): String // after a goal, and in the where line
    fun timeLeft(minutes: Int, seconds: Int, part: Part): String
    fun halfTime(score: String): String // (#272)
    // The practice of kicks (#281).
    fun turn(n: Int, of: Int, kind: Practice, ours: Boolean): String
    fun aimHint(kind: Practice): String
    val guardHint: String
    val noGoal: String
    val youSaved: String
    fun practiceOver(score: String): String
    val startHalf: String // (#277)
    fun goesOn(ours: Boolean): String // a kept match goes on (#280)
    fun matchOver(goals: String): String // the summary
    fun mostGoals(goals: String): String // on the match's menu option
    fun newGoalRecord(goals: String): String

    // the one-against-one match (#111)
    val duelIntro: String
    val allBack: String // the defend button in the full match: everybody runs back (#201)
    val toPlaces: String // and pressed again
    val haveBall: String // pressed while their side or their keeper has it
    val onlyInFull: String // and in another match
    val rivalShoots: String
    val conceded: String
    val ownClears: String // the player's keeper came out and kicked the ball away
    val keeperClears: String // and the other one
    val ownSaved: String // the keeper of the player's own goal
    fun hit(on: Body): String // a shot hit somebody (#150)
    fun score(you: Int, rival: Int): String // after a goal, and in the where line
    fun whereRival(pos: String): String
    fun duelOver(you: Int, rival: Int): String // the summary: won, a draw or lost

    // the two-against-two match (#129)
    val teamIntro: String
    fun fullIntro(size: Int, minutes: Int): String // the full match (#152)
    fun here(side: String): String // the teammate calls: a kick to that side reaches him
    val mateBall: String // he has the ball
    val matePasses: String // to the player
    val mateShoots: String
    fun whereMate(pos: String): String

    // the ball went out, in both (#138). ours: the player's side has it next
    fun throwIn(ours: Boolean, side: String): String
    fun corner(ours: Boolean, side: String): String
    val ownKeeperOut: String // before a corner of the opponent's, when the player's own keeper put the ball behind (#229)
    fun goalKick(ours: Boolean): String
    fun freeKick(ours: Boolean): String // after a foul (#225)
    fun offside(ours: Boolean): String // and after an offside (#226)
    val tacklesOn: String // the defend button, held
    val tacklesOff: String
    val crossHint: String // after a corner of the player's, when there is a teammate
    val dirForward: String
    val dirBack: String
    fun moveBy(m: String, way: String): String
    fun moveBoth(a: String, b: String): String
    fun blockMove(move: String): String // after a corner of the opponent's (#173)

    // the sound tour
    val learnEnd: String
    val learnCalls: String
    val learnTarget: String
    val learnAhead: String
    val learnBehind: String
    val learnChimeNear: String
    val learnChimeLeft: String
    val learnChimeRight: String
    val learnBoard: String
    val learnFeet: String
    val learnVoy: String
    val learnGot: String
    val learnLost: String
    val learnFree: String
    val learnPassed: String
    val learnChange: String
    fun learnRival(side: String): String // sounds of the full match (#193, #257)
    fun learnLoose(side: String): String
    val learnPressing: String
    val learnPressingBehind: String
    val learnEdge: String
}
