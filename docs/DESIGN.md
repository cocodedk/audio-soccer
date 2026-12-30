# Audio Soccer: design

Status: fourth draft, 2026-11-12: the match is played with the screen reader off and the game speaks for itself
(the tester's idea). Third draft, 2026-11-09: speakers first, and Persian next to English. Working name, easy to change.

## Why this exists

A blind tester of our chess-puzzles app (an Android TalkBack user) asked for a soccer game. Players like
them, they told us, "don't have any decent soccer games to play". They want rich audio
effects and a commentator.

Every decision below comes back to one fact: **the player cannot see the screen.** Sound is the
whole game, not a layer on top of a visual one. The tester is the expert on what works for them,
so every slice goes to them early and their feedback outranks this document.

## What success looks like

- A blind player listening on the phone's own speaker can install the game, start a match and play
  it to the final whistle without sighted help. They turn TalkBack off for the match themselves, and
  from that moment the game speaks everything. No headphones: the tester
  plays on the phone's speaker.
- During play they can tell by ear where the ball is, who has it, and where the goal is, without
  stopping to ask.
- It feels like a real match: crowd, whistle, the ball on the boards, a commentator who reacts.
- The tester plays a second match because they want to, not because we asked.

## Goals, non-goals, anti-goals

**Goals (v1)**
- Single-player matches against computer opponents, with three difficulty levels.
- Audio that carries all game information: positions, possession, the goal, time and score.
- A live commentator who makes it exciting and fills in what the sound effects can't say.
- A training mode and a sound gallery, so players learn every sound before a real match.

**Non-goals (v1)**
- Online or local multiplayer.
- Real clubs, players, leagues or tournaments (licensing). Teams and names are made up.
- Career or manager mode, transfers, stats screens.
- 11-a-side matches.
- iOS.
- Rich graphics. There is a simple high-contrast picture for low-vision players and sighted
  friends watching, nothing more.

**Anti-goals: things that make it a failure even if it "works"**
- **Any step needs sight**: first launch, permissions, setup, menus, results, anything.
- **The game leaves the player without speech.** A blind player with a silent device and no sighted
  help nearby is stuck. Turning the screen reader off for a match is the player's own choice (the
  tester proposed it on 2026-11-12), and it puts the duty on the game: while the screen reader is
  off, the game speaks every menu, option, result and error itself. It never mutes the device, never
  blocks the shortcut that turns the screen reader back on, and if its own voice can't work it says
  so while the screen reader is still on.
- **Needing headphones.** Anything the player must know has to come through a phone or laptop
  speaker.
- **Sound that hurts.** No sudden loud peaks: the goal roar, the whistle and hard kicks are capped
  near the level of the ball, and a limiter guards the whole mix.
- **So much sound that the ball gets lost.** The ball is the one sound that is always clear.
- **A commentator who lags, rambles or talks over the cues** the player needs to act on.
- Needing an internet connection, an account, ads or tracking.
- A match that starts while TalkBack is still on, so its gestures fight the controls. The game
  notices, says how to turn it off, and waits.

## The game: 5-a-side, borrowed from blind football

The rules are inspired by **blind football**, the real 5-a-side Paralympic sport, which was designed
around sound from the start. In outline (the builder should check the IBSA rules for detail, though
we don't need to follow them exactly):

- Four outfield players and a goalkeeper per side. The pitch is small, about 40 × 20 m, with boards
  along both sidelines, so the ball rarely goes out. The game's pitch is 1.5 times that, 60 × 30 m with
  a 4.5 m goal: the tester found the first 40 × 20 m pitch and 3 m goal too small (#52).
- The ball rattles when it moves.
- A player going for the ball calls out "voy!" ("I'm going"), so others hear the challenge coming.
- Three voices guide each team: the goalkeeper in the defending third, the coach in the middle
  third, and a guide standing behind the opponent's goal in the attacking third.
- Two halves. Match length is a setting: 3, 5 or 10 minutes per half, with 5 as the default.

This is my call, for three reasons. Ten players are far easier to follow by ear than 22. The boards
keep play flowing and give a satisfying bounce sound. The three guiding voices hand us a ready-made,
realistic way to tell the player where things are. It still presents as a full soccer match, with
stadium, crowd, commentator and a league of made-up teams. **The tester should confirm this**,
because they might want the feel of regular 11-a-side.

### What the player controls

The player controls one footballer at a time, to start with whoever on their team is nearest the
ball. Control moves to another player in two cases only: when the ball is dead, or when the player
asks for it. It never moves in the middle of a run, because a sudden jump of the listener is the most
disorienting thing that can happen in an audio game. When control moves, the listener glides to the
new player over about 300 ms. A switch sound plays and the new player's name follows, with the
side call for the ball ("Holm, ball ahead"). With headphones the switch sound also pans from the
old player to the new one. The action set is deliberately tiny, six actions:

| Action | With the ball | Without the ball |
|---|---|---|
| Steer | dribble | run toward a spot. The player keeps control while running there |
| Kick | straight up the pitch, never backward. Left or Right angle it by 15°. A small aim help only nudges a shot that is already nearly on target into the goal, so lining up with the goal stays the player's job | — |
| Pass | to the teammate who last called "here!" | — |
| Challenge | — | tackle when the ball carrier is in reach (moving into the carrier also tackles, with an automatic "voy!"). Otherwise it asks to switch to the teammate nearest the ball |
| Ask | spoken status: score, time, where you are, where the ball is | same |
| Pause | pause menu | same |

Teammates the player isn't controlling run on their own. The difficulty setting changes only how
good the opponents are. Game speed is its own setting, slow, normal or fast, so beginners can learn.

## How it sounds

The listener stands on the player's own footballer, always facing the opponent's goal.

**Speakers are the default.** The tester plays on the phone's speaker, and a phone's two speakers sit a few
centimetres apart, so left and right mostly blur and 3D placement is lost. Nothing the player needs
may depend on which ear a sound reaches. Each piece of information has a cue that survives one
small speaker:

- **Distance**: the sound of the target speeds up as the player closes in, like a parking sensor.
  A still ball ticks faster as you near it. While you have the ball, the goal's beacon speeds up as
  you near the goal. It has three sounds (#206): the usual chime in line with the goal, a low one to the left of it
  and a high one to the right, the new one at once as you cross. It comes at once when you get the ball, is as loud from anywhere on the pitch,
  and also sounds while play waits for your kick-off, throw-in or corner (the tester, 2026-12-27, #216). For the other
  sounds volume and a little reverb for far ones add to it.
- **Direction**: spoken. When the target moves to another side, one word says where it is now:
  "ahead", "left", "right" or "behind". The target is the ball, or the goal while you have the
  ball. For the ball, "ahead" means it is in front and nearly on your line; once you have heard it,
  it holds within a band of up to 1.5 m, narrowing to 0.5 m close by, so the word does not flap while
  you run. For the goal, judged from the ball where a kick leaves, "ahead" means a straight kick
  lines up with the goal, at any distance, so it is always the word that stops a sideways run
  (whether a kick reaches is Ask's answer, "far out for a shot"). The words are recorded clips that
  play at once and cut each other off, so a call is never late. A word never repeats back to back,
  and only "ahead" skips the 1.5 s gap between calls.
  In the app, while Sound is set to the phone's speaker, the words toward the ball lead more closely (#100, asked for by the
  tester): "left" or "right" repeats without a gap until the player is lined up with the ball, and is then cut off by one
  "ahead" or "behind". The speed drill does the same. With headphones, the drill says a word only when the player runs away
  from the ball.
- **Ahead or behind**: sounds behind the player are duller, which a single speaker carries. When
  the ball passes behind the player, the coach calls "behind you!".
- **Boards**: on one speaker the board's brush can't say which side, so a short spoken line does:
  "left board" or "right board" when the player comes within 1.5 m of a board or bumps it. It is
  low priority, said at most every 3 s, and dropped if it cannot start within 0.6 s, because a late
  "left board" would describe where the player was. In screen reader mode it goes to the player's
  own reader.
- **Exact position, on demand**: Ask gives clock positions and metres (see Finding your way).
- **Touch, on the phone**: vibration that costs the ears nothing. A short buzz when the ball is in
  reach, a different one when you are lined up with the goal. Whether the buzzes help is for the
  tester to say from playing the app (0c), which replaced the phone controls test (0b).

**Headphones are an optional extra** for players who like them. A sound setting switches on stereo
placement, and true 3D placement (HRTF) where it is available. They never add information the
speaker player lacks. They only make it easier to hear. The browser has 3D placement built in.
On Android it would need a library (see the last section), so it comes after v1, if players ask. Until then the
app's **Sound** setting has a headphones choice (#38, asked for by a tester): every speaker cue stays, each sound is
panned left or right by its side of the player, and the game's sounds are twice as loud (+6 dB; speech is not changed).
While it is on, Settings also offers a **Headphone check** (#49, the prototype's headphoneCheck): "Left" and three
kicks in the left ear, then "Right" and three in the right, so a player can tell if the headphones are on the wrong way round.

**Volume.** A limiter sits on the whole mix (the browser trial uses a hard limiter at -7.5 dB, ratio 20:1, followed by
a fixed master gain), and the loudest one-shots (goal roar, whistle, net, post, hard kicks) are capped close to
the ball's level. A "quiet mix" setting lowers the crowd and
the commentator further. The game never asks the player to turn the volume up.

**Sound layers, most important first.** When too much is playing, the lower layers duck, never the
upper ones:

1. **Ball**: a continuous rattle while it moves, faster when the ball is faster. Kicks, boards,
   posts and net. Never ducked. While the player has the ball it rolls
   silently, so that the arrow buttons are heard; small dings say who has it now: the player, the
   opponent (lower) or nobody (two quick ones). A kicked ball fades as it goes away from the player (the tester, #114, #121), and
   until somebody has it, it rolls on glass, or on wood for a player who chose glass, so a shot is not taken for an opponent who
   runs with the ball (#142); the full match has its own sounds for this (#257, below). In Settings the player can choose a steady sound without gaps in place of the
   rattle: a ball with small bumps rolling on wood, on tiles or on glass (#75, #87, #90, asked for by a tester). They are
   made in code to resemble two sounds the tester sent (about 20 knocks a second over a trace of noise, #93), are as loud at any
   speed, and are at least 50% louder than the sounds around them. Each is heard for a moment when chosen. The arrow
   buttons each have a sound of their own kind while held: a breeze, a hum, waves and a chirr, all quieter than the ball
   at any distance.
2. **Immediate threats and calls**: "voy!", opponent footsteps close by, teammates calling for the
   ball.
3. **Guide voices**: keeper, coach and goal guide calling short directions ("goal ahead, left!").
   These are pre-rendered clips (see the commentator's voice below). They say the direction in
   words, so they work on a speaker. With headphones, the goal guide's voice also comes from the goal.
4. **Commentator**.
5. **Crowd**. The crowd carries information too: it rises as an attack nears either goal, groans at
   a miss and erupts at a goal.

### Finding your way

A review found five gaps in how the player finds their way by ear. Each one has a fix.

- **A stopped ball is silent.** This is a real problem in blind football. Here a still ball gives a
  soft tick every second or so.
- **The player doesn't know where they are on the pitch.** While the player has the ball, the goal
  they attack sends a short beacon, every couple of seconds from far away and faster up close.
  Without the ball, the ball is the target and the beacon stays quiet, but in the matches it also sounds for a still ball and
  one rolling from the player's own side, until an opponent has it (#206). The voice does not say the way to the goal by itself, nor
  that an opponent has the ball: the chimes and the dings do (#211). When the player runs close to
  a side board, it brushes softly, and it knocks when they hit it. On a speaker the brush can't say
  which side, so the side call says it ("left board"). Crossing into a new third plays a short cue
  and speaks the third's name.
- **Passing needs teammates' positions.** Open teammates call "here!", and the pass goes to
  whoever called last.
- **Distance is ambiguous.** A quiet sound can mean far away or just soft. The player's own
  footsteps give a sense of speed, and the way to the goal, when asked for, gives the distance.
- **Ask needs answers the player can use at once.** It answers in clock positions, the convention
  blind people already use. 12 o'clock is toward the goal you attack. For example: "Ball at
  2 o'clock, 3 metres. Goal at 1 o'clock, 22 metres."

**Avoiding too much sound.** These cues add up, so the game keeps the mix thin. Only players within
about 10 metres are audible, plus anyone calling. The game starts slow. The layer rules above decide
what gets quieter.

### The commentator

The commentator is part of the interface, not decoration. They say what the effects can't: who has
the ball, fouls, the score, the time, and the drama.

- Short lines during play ("Holm, down the left…"). Longer colour commentary only when play stops.
- A priority queue: goal > shot > foul > pass. A line that is out of date by the time it would play
  is dropped, never played late.
- Ducks under layers 1–3 and never covers them.
- Verbosity setting: full, key moments only, or off.
- Voice: every in-match voice is a pre-rendered clip from an offline neural text-to-speech engine:
  the commentator, keeper, coach, goal guide, "voy!" and "here!". Clips sound the same on every
  phone, need no voice installed, and can be mixed and ducked like any other sound. Live
  text-to-speech can't be mixed that way, and it depends on which voices the phone has. The
  commentator's lines are stitched together at run time (a name clip plus a phrase clip). That
  means a fixed, made-up roster whose names are all rendered in advance. Any engine and voice must
  have a licence that allows redistribution in an open-source app. Human-recorded lines can replace
  these later.
- **Languages: English and Persian (فارسی) for v1**, chosen by the owner on 2026-11-09. The tester
  is Iranian and lives in Iran. Online voices from Microsoft or Google may be blocked there by
  sanctions or filtering, so the voices must ship inside the app and work offline. Each
  language is its own phrase library and its own set of clips, so the clip pipeline renders every
  line twice from one table. For Persian the candidates are Piper's offline `fa_IR` voices. Each
  voice's licence must be checked before use. If none allows redistribution, the owner can record
  the Persian lines. Persian sentences stitch cleanly ("توپ، ساعت ۲، ۳ متر"), so the name and
  number clips work the same way as in English. Menus and settings are ordinary Android strings, so
  TalkBack reads them in Persian with the player's own voice, and with TalkBack off the game speaks
  the same strings itself (see the next section).

## Menus, the screen reader and the match screen

The tester's idea (2026-11-12): turning the screen reader off is easy for them, so they turn it off
for a match, the game reads its own options aloud, and they turn it back on afterwards. That
replaces the earlier rule that TalkBack always stays on.

- **With TalkBack on**, menus, settings, results and the sound gallery are ordinary Android
  screens, built the same way as in the chess app. This is how the player finds and opens the game.
- **With TalkBack off**, the game speaks for itself. It notices the change, reads the current
  screen, and from then on speaks the item under focus. The options are equal bands down the
  screen, and the gestures are close to the ones a TalkBack user already knows: hold a finger on an
  option to hear it, swipe to move through the options (quickly with one finger, or at any speed with
  two), tap once anywhere to hear the current option again, double-tap anywhere to choose. When TalkBack comes back on,
  the game stops speaking the menus.
- **The match is played with TalkBack off**, with plain touch controls. If TalkBack is on when a
  match is about to start, the game says how to turn it off and waits. A Bluetooth keyboard or
  gamepad works either way.
- **The game's menu voice** is the phone's own speech engine through Android's text-to-speech, the
  same voice the player already hears from TalkBack, with no network. The tester's answer (2026-11-15)
  is that their engine is eSpeak NG, so the menus need no recorded clips. Settings lists the speech
  engines installed on the phone, and the player chooses one of them. When Android has no default
  engine, the app opens the first installed one itself. If the phone has no engine at all, the game
  says so on the screen.
- Pause is always one action away, and the pause menu speaks like every other menu.
- **A won round gets a fanfare** (owner, 2026-11-16): a short rising run that ends on a chord, about 1.2 s, played when
  the ball is found in level 1 and on every goal, over the goal's own sound. It sounds under the line the game says ("Got
  it. 7.4 seconds.", "Goal!"); nothing makes the voice wait for it.
- **Records** (owner, 2026-11-16): each level keeps its fastest won round, to the tenth of a second that is spoken, and
  whether every round was once won in one go. The level's option on the menu reads them ("Score a goal. Best 7.4
  seconds. Every round won."), and the summary adds "New record: 7.4 seconds." when the best falls (a level's first
  win counts) and "Every round won." when they were. They are kept on the phone with the settings, nowhere else.
  A stage of the speed drill keeps its best time the same way, and its result says how far from the player's goal the ball
  was stopped (the tester, #74): "Stage 2: stopped in 4.2 seconds, 12 metres from your goal."
- **A shot button** (the tester, 2026-12-23, #135): a fifth button beside the arrow buttons, when the player turns it on. A finger that
  lands on it kicks as it lifts, also while another holds an arrow; one that slides onto it does not. A tap elsewhere then does not kick, while
  taps with two and three fingers work as before. Three fingers down at the same moment pause wherever they land, also on buttons, and do nothing
  else (the tester, 2026-12-27, #220, #223). It first appears at the clear place nearest to the middle, and is arranged and
  sized with the others.
- **How long the shot button is held is how strong the shot is** (the tester, 2026-12-27, #214): from 10 m/s for a short press, which from
  the middle of the pitch stops in front of the goal for a teammate, to 22 m/s after 0.6 seconds, which rolls from one goal to the other. A tap
  without the button stays at 14 m/s. The button's note rises an octave on the way. Held longer the note trembles and the shot goes off its line, up to 15° to
  either side after 0.6 seconds more, so it often goes out. A short press that cuts off the start line does nothing else; one that is held on kicks. In the full match a press of up to a quarter of a second with an arrow is a
  pass, as hard as it needs to be; held longer it is a shot.
  At a corner a short press goes to the teammate in front of the goal and a longer one is a shot at the goal, with Left or Right held at that side of it (the tester, 2026-12-27, #224). It is hard to aim from there: in simulated matches about one in five goes in.
- **Arrow button sizes, and one finger on two** (the tester, 2026-12-23, #106): the buttons are 96 dp, or 64 dp when the player
  chooses small. A finger within 20 dp of a second button holds that one too, unless it runs the opposite way, so where up and
  left are side by side one finger runs diagonally. When two fingers hold opposite buttons, the one pressed
  last counts, and the other again when it is lifted (the tester, 2026-12-27, #192). A press counts for a tenth of a second at least, or until
  the next one, since a phone may hand over a quick press and its release at once (the tester, 2026-12-27, #197). While arranging, two taps on a button give it a second
  one, so that up can have a left on one side and a right on the other; two taps on the second one remove it (the tester, 2026-12-25, #151). The buttons do not grow back to normal while they would cover each other;
  the option says so.
- **The phone's own buttons at the bottom edge** (the tester, 2026-12-28, #249): while the arrow buttons are on, the navigation bar is
  hidden on the screens that show them. A slide up of 24 dp from the lowest 24 dp of the screen brings it back, and the next press
  used to hit Back, which paused the game, or Home, which left it without a word. On a phone whose bar holds buttons the game now hides
  it again at once, so leaving goes through the pause menu, where the bar is there. Whenever the game hides the bar it goes at once, as when a match starts: while it slid out of sight, its buttons took presses for more than 1.5 s,
  under the arrow buttons, and a press there left the game (the tester, 2026-12-29, #259). The game's area then reaches
  the bottom of the screen, so the buttons are where the bar was. In 0.1.43 it stopped above the bar on Android 13, and all the buttons moved up (the tester, 2026-12-29, #267). On a phone with gestures, or older than Android 11, nothing changed. A round's report says when
  it was paused and by what: three fingers, Back, the game gone from the front, or a screen reader that came on.
- **Swapping the arrow buttons' sounds** (the tester, 2026-12-25, #166): on a screen of its own in Settings, the player chooses one
  button and then another, and the two swap sounds; the others keep theirs (#177: stepping one button through the sounds changed another
  one each time, and mixed them up for him). The game says both, and the sound of the button chosen is heard for a moment. With headphones it comes from the button's side, not the sound's. The shot button keeps its note.
- **The match** (the tester, 2026-12-17, #40; the first part of the full match, #103): five minutes against the automatic
  keeper, to score as many goals as you can. It is on the main menu, open from the start. After a goal the game says "Goal!",
  and after a short pause the player has the ball in their own half again. The clock stands still from a goal to the
  first move after it, and each new start says the goals so far and the time left (the tester, 2026-12-26, #184). The menu option and the summary tell the most goals so far.
- **One against one** (the tester, 2026-12-23, #111; the second part of #103): five minutes, the player and an opponent, with an
  automatic keeper in each goal. The opponent runs to the ball, takes it, runs at the player's goal and shoots; he is slower than
  the player, and slower still with the ball. The player takes the ball by coming within 1.2 m of it; the opponent gets it from a
  player who has it about four times in ten. Whoever loses it stands off for 1.5 seconds. Each keeper dives at a shot at a speed
  drawn anew, so a corner shot is saved some of the time. A keeper also comes out when the ball is within 14 m of his goal and
  his own side does not have it, takes it and kicks it to the middle (the tester, 2026-12-23, #122). From the one who has it he
  gets it three times in ten; when he misses he stands for 2.5 seconds, and his goal is open. At a shot he dives to where it will pass him, wherever he
  stands: away from his line his dive can stop it 45 times in a hundred, and he lies there after a miss (#132). The opponent's footsteps are
  heard, and those of a keeper who has come out: the player's keeper steps like the player, the other like the opponent. After a goal
  the one who conceded starts with the ball, and nothing moves before the player does. Settings has an easy, a medium and a hard
  opponent (#127): they differ in how fast he runs and how often he gets the ball, and none is as fast as the player. It can be won, drawn or lost.
- **Two against two** (#129; part 3 of #103): one against one with a teammate on each side. The player's teammate runs ahead of the
  ball, to where a kick with Left or Right held reaches him, and calls "Here, left!" or "Here, right!" when it would. With the
  ball he runs at the goal and shoots, or passes to the player when he is pressed and the player is free. He goes for a free ball
  when he is nearer to it than the player. The nearer opponent goes for the ball while the other waits for a pass, which the one
  with the ball gives half the time when he is pressed. The teammate steps like the player. When he gets the ball only the voice
  says so: any sound there was taken for the opponent's (the tester, 2026-12-25, #148).
- **The full match** (#152; the last part of #103): 3, 5, 7, 9 or 11 players on each side, the goalkeeper counted, as many as the
  player chooses in Settings; it starts at five. Everybody has a place in the team, in lines from the back to the front, and the whole
  team moves along with the ball, so they are spread over the pitch. The player is always the one of their side who plays the ball: when
  a teammate gets it, or is at least 2 m nearer to it, the player becomes that teammate and a short sound of two rising notes says so.
  The voice stops at once then, and gives the directions for the new player (the tester, 2026-12-26, #182).
  Nobody changes while a kick is on its way or a keeper has the ball, and not twice within a second. A kick with Left or Right held
  goes to the freest teammate on that side within 25 m, with Up held to one ahead and with Down held to one behind, unless it is a shot at
  the goal. A free teammate calls for the ball with one word, "ahead", "left" or "right", or "back" when nobody else is free, and does not
  say the same word again before the player has lost the ball and got it back (the tester, 2026-12-27, #194). Of the opponents the nearest who is not yet passed goes for the ball. The one with the ball passes when he is pressed, seven times
  in ten, to the one with the most room, or shoots when he is within 16 m of the goal. The steps of all
  opponents are heard, near or far (the tester, 2026-12-27, #193); so that it does not sound crowded (#167), a teammate's are heard only
  when they are among the nearest three players, within 10 m; only the opponent nearest to the ball dings in passing; and
  "where am I" names the two nearest opponents and the nearest teammate. In simulated matches at five a side both sides score about
  the same, and the player becomes another one 11 times a minute.
- **Two halves** (the tester, 2026-12-29, #272), in the full match. The player's side kicks off the first half, the opponents the second; nobody
  changes ends, so ahead stays ahead. When a half's own time is over the game says how much is added, drawn at random between 2 and 16
  percent of the half: 3 to 24 seconds in a match of five minutes, 1 to 7 minutes in a half of 45. When that is over too there is a whistle, and
  at half-time the game says the score and who starts. The second half begins with a tap or the shot button, as the game says
  there, and not with an arrow or a drag, so that no finger on the screen starts it by accident (the tester, 2026-12-29, #277). The break is as long as they like.
  The time left is always that of the half, or of its added time.
- **A full match that goes on later** (the tester, 2026-12-29, #280). Every pause of the full match keeps it on the phone, so it is there also when the phone closes
  the app during a call: how many are on each side, the length, the score, the time played, the half, and who had the ball. While there is one, the main menu begins
  with "Go on with your match", its score and the time left, and it goes on with a kick-off for the side that had the ball. When it is over, or given up, it is gone. One
  match is kept: another full match takes its place when it is paused.
- **Practising free kicks, corners and penalties** (the tester, 2026-12-29, #281): "Practise free kicks, corners and penalties" on the main menu opens a list of
  the three. Each is ten kicks, the player's and an opponent's in turn, with three on each side and the sounds of the full match. A free kick is from a spot
  drawn 16 to 28 m from the goal line, a corner from a side that is drawn, both as in the full match; a penalty from 11 m, where everybody but the kicker and
  the goalkeepers is at the middle of the pitch. At an opponent's kick the player is the goalkeeper, in front of the middle of their goal, with the automatic
  keeper still behind them: they tap when they are ready, the opponent kicks half a second to two seconds later, so that nobody can count on it, and a ball the player reaches
  is stopped however fast it is. At a free kick or a penalty the opponent always shoots. A kick is over with a goal, a save, the ball out, the other
  side getting it, or after 12 seconds; the game says how it ended, the score, and whose kick is next. How to aim is said only at the first.
  In simulated kicks an aimed penalty of the player's scores six times in ten, an aimed free kick three to four, a corner one to two; an opponent's penalty
  goes in five times in ten when the player does not move, a free kick two and a corner one.
- **How long the full match is** (the tester, 2026-12-29, #273): in Settings, 5, 10, 20, 30, 60 or 90 minutes, both halves together. It starts at five. The other
  matches keep their five minutes: the most goals on record belong to them.
- **How the player's team stands** (the tester, 2026-12-27, #198, #200): "Your team in the full match", in Settings and on that match's
  pause menu, has three items. The system steps through those for the size of the team, at eleven 4 4 2, 4 3 3, 4 3 2 1, 3 5 2 and
  5 3 2; the opponents keep the first. Of the team's places, as many as the player likes from the back keep to the defending third, and as
  many from the front to the attacking third, wherever the ball is. The choice is kept for each size until the next one, and one made in a
  pause counts at once. At a throw-in, a corner and a goal kick both teams stand in their places,
  so the player's defenders are in front of their goal at a corner. The player is then the one at the ball, at the opponents' ball the
  one nearest to where the opponent will run, and at a goal kick of theirs the one nearest to the middle, where it goes.
- **Placing the players with a finger** (the tester, 2026-12-27, #199): "Place your players with your finger", on the screen of the team, opens
  the pitch as large as the screen, the player's goal at the bottom. A finger names the player nearest to it, and says how many metres from
  the goal line and from the nearer side they stand; a drag takes that player along, and lifting the finger says where they stand now. One let
  go within 2 m of another goes back. "Scatter your players over the pitch" puts them anywhere. These places are used in place of the
  system, moving along with the ball as its places do, and are kept for each size until a system is chosen or somebody is moved again.
  Changed in a pause while the match waits for the player's move, that kick-off,
  throw-in or corner is set up again with the new places; otherwise everybody runs there.
- **Calling everybody back** (the tester, 2026-12-27, #201): the defend button, in Settings, off until the player turns it on, stands with the
  arrow buttons and has a sound of its own, a low pulsing note. Pressed in the full match without the ball, everybody of the player's side
  runs at 4 m/s, as fast as the player, to a place between the ball and their own goal, also those who stay forward otherwise; the
  nearest teammate runs at the ball, and there becomes the player, who still wins it. It ends when their side or their keeper has the ball,
  or when the button is pressed again, and goes on over a throw-in, a corner or a goal kick of the opponents'.
- **A long pass** (the tester, 2026-12-18 and 2026-12-27, #54), in the full match: a short press of the defend button while the player has
  the ball. It goes to the teammate with the most room of those 12 m or more further up the pitch, on the side of the Left or Right arrow
  held if there is one. With nobody that far ahead it is an ordinary kick: the strong shots stay with the shot button. In simulated matches nearly all of them arrive, and
  the score against the hard opponents stays about the same.
- **Tackles, fouls and free kicks** (the tester, 2026-12-27, #225), in the full match. The defend button held for more than 0.4 seconds starts
  the tackles, and held as long again it ends them (#245), while a short press does what it always does; they go on over goals and restarts, until the match is over. Meanwhile the player throws themselves at
  the ball of an opponent within 2.2 m, where they otherwise take it from 1.2 m. Of a hundred, 65 win it, 12 are fouls and the others miss,
  after which the player cannot take the ball for 1.2 seconds. A ball won this way is told with "Good tackle!" (#238). From behind it is 45 and 35. In simulated matches against the hard opponents
  that is worth about one goal fewer against the player, for two fouls. One in ten of the opponents'
  tries at the player's ball that fail is a foul too. After a foul a whistle is heard, and the other side has a free kick there, no
  nearer to an end line than 11 m.
- **Free kicks** (the tester, 2026-12-28, #252). After a foul nothing starts play for 1.5 seconds, while the game says whose free kick it is. At the player's own the arrows
  then only aim and the kick starts play, as at a throw-in: a short press passes to the nearest teammate on the side of the arrow held, one with room first, and
  a longer one is a shot at the middle of the goal, or with Left or Right held at that side of it. The opponent who takes theirs
  shoots at once half the time, however far away (the tester, 2026-12-29, #278), as hard as the shot button can, at one side of the goal; otherwise he runs on with the ball and shoots from the front. Both sides' shots go up to 3 degrees
  off their aim. In simulated matches a shot at a side of the goal scores about 45 times in a hundred from 11 m, 35 from 18 m and 20 from 28 m.
- **Offside** (the tester, 2026-12-27 and 2026-12-28, #226), in the full match, for both sides. As somebody kicks, those of their side who are in the other half and nearer
  to the end line than the ball and the last opponent but one, the goalkeeper counted, are offside. If one of them is the first to touch the ball, a whistle is
  heard, the game says "Offside" and whose free kick it is, and the free kick is taken there as after a foul. From a throw-in, a corner and a goal kick nobody
  is offside. The players do not keep themselves onside, and nothing tells the player beforehand: it happens by itself as the game goes. For that the front line of the side
  that had the ball last runs up to 8 m further than its place, to the last defender, and sways 3 m to either side of that line. In simulated matches
  against the hard opponents that gives about two offsides a match with 5 a side and about one with 7 or 11, and the goals come out more even.
- **How strong the tackles are** (the tester, 2026-12-28, #239): an item of "Your team in the full match", in Settings and on that match's
  pause menu, where it counts from the moment play goes on. Medium is the tackles above. A gentle one reaches 1.8 m, wins half the balls and is seldom a foul. A very strong one reaches
  2.4 m, wins 72 of a hundred and is a foul in 20, from behind as often a foul as a ball won. The opponents go along: with gentle tackles
  they take the ball from the player's side 15% less often than their strength says, with very strong ones 30% more often, and more of their tries are
  fouls. In simulated matches against the hard opponents very strong tackles leave the score about as even, with about twice the fouls.
- **Sounds instead of words in the full match** (the tester, 2026-12-27, #193). No voice says where the ball is or how to line up
  with it, and nobody shouts "voy"; the thirds and the boards are still said. The player's own steps are silent, and
  their own rolling ball rattles softly under the arrow buttons. An opponent's ball is heard on a hollow, slow floor to the
  player's left, on a bright, quick one to the right, and in the ball sound the player chose when in line (1 m to the side, and until
  1.6 m once there). A ball that rolls and that neither the player nor an opponent has, a kicked one and a teammate's too, is heard on tiles: lower and slower ones to the left,
  higher and quicker ones to the right, and the tiles of the Settings when in line (the tester, 2026-12-29, #257; with #252 it had the
  opponent's sounds, and could not be told from their ball). In Settings the player can choose glass for it in place of tiles, with
  the same three sounds (the tester, who likes glass better, 2026-12-29, #268), and Learn the sounds plays the one chosen. An opponent's ball in line is on wood
  for a player whose rolling ball is on tiles, or on glass while this one is too. While the player has the ball, a soft tone swells as an opponent comes near and into line from the front
  (nothing at 8 m, full at 1.5 m), and fades as the player gets out of the way; a lower one does so for an opponent behind, and with one on each side both
  are heard (the tester, who took the one tone, only duller behind, for an opponent in front, 2026-12-30, #276). At their loudest they are softer than every arrow button.
  They are the two tones the teammates had in #161. An opponent's steps and ball behind the player are much duller here than in the other matches.
- **The keeper of the full match** (the tester, 2026-12-25, #162) stands on his line where he halves the angle the ball has to the
  goal, instead of straight in front of the ball. When the ball is within 14 m of his goal he comes out only when that is better than
  staying: to an attacker when no defender is within 2.5 m of the attacker's way to the goal, and to a free ball when he is nearer to it
  than any attacker. He still misses as in the smaller matches, where he comes out whenever the ball is near.
- **The ball's size** (the tester, 2026-12-25, #163): in the matches with an opponent the ball is 22 cm across, as a real football. It is
  out, or a goal, only when all of it is over the line, and it touches a post, 12 cm thick, when its middle passes within 17 cm of it.
  How near a ball hits a player or is saved by a keeper already counted the ball in. The levels are as before.
- **The edge and the opponents near by** (the tester, 2026-12-25, #159, #160), in the same two matches: while the ball
  is within 5 m of going out, whoever has it, and also when it lies there (the tester, 2026-12-26, #183), a soft sinking note repeats from that side, quicker the nearer: twice a second at first, ten
  times a second on the line, with hardly a gap (the tester, 2026-12-25, #172). In front of the goal it is quiet: that is a chance. A small rising ding says that the player and an opponent within
  4 m to the side passed each other, whoever passed; in simulated matches that is about 15 times in five minutes.
- **Throw-ins, corners and goal kicks** (the tester, 2026-12-22, #138), in the two matches with an opponent; everywhere else the boards
  bounce the ball back. The side that did not touch it last has the ball next. The game says what it is, whose and on which side,
  one of that side has the ball there (at a goal kick of the opponents' their keeper), nobody else is within 6 m, and nothing moves before the player does. Until then, as at a
  kick-off, no call and no ticking ball is heard, and the game says the score and the time left (the tester, 2026-12-25, #149). For
  a corner the player shoots from it then also says the way to the goal, so they are ready for that side (the tester, 2026-12-25, #165). For
  a corner of the opponent's it says how to get into the way of the shot: how far back or forward, and left or right, to
  the opponent's run from the ball to where he shoots (#173). About one save in
  three goes behind the goal: without that there would be no corners. A goal kick of the opponents' is their keeper's: he has the ball for 1.5 seconds and
  kicks it to the middle. The player takes their own, 6 m from the goal line, and can try a strong shot there (the tester, 2026-12-27, #215). With a teammate they aim it first, as a free kick (the tester, 2026-12-29, #279); straight at the goal
  the strongest shot scores fewer than one time in ten. So their keeper does after a save, unless it was with his foot (three saves in ten): then the ball flies on at once,
  16 to 30 m from his goal (the tester, 2026-12-23, #143). While he has it the others run to the middle, and nobody can take it. With a teammate, a kick from the player's corner goes to him in
  front of the goal. A throw-in is thrown by hand, with a soft sound instead of a kick's (the tester, 2026-12-27, #230): with a
  teammate, a short press throws to the nearest one and a longer press to the furthest within 30 m, on the side of the arrow held, one with
  room first. At both, the arrows only aim and only the kick starts play again, so it does not matter whether the arrow or the shot
  button is pressed first. The opponents throw to one of theirs too, as soon as play goes on. When the player's own keeper pushed a ball behind the goal, the corner line begins with that (#229). Simulated matches have three to seven stops.
- **A bit of chance** (the tester, 2026-12-25, #150), in the matches with an opponent and the same for both sides. A shot that passes
  within 0.8 m of a player of the other side hits him three times in ten: half of those come back, the others are turned a little
  and fly on. One shot in twenty that a keeper could save slips off his hands, into the goal or onto a post. A shot on the post goes in once in ten,
  goes out three times in ten, and otherwise comes back into play. The game says whom the ball hits. One against one a player
  is seldom hit, since the opponent mostly runs behind the one who shoots. In 200 simulated matches a setting the player won 1 to 9
  points more often than before.
- **A shot at a rolling ball** (the tester, 2026-12-26, #185), in the matches with an opponent: a kick also works on a ball that rolls
  past within 1.2 m, too fast to take, that nobody has. No warning tells of it. It does not work within half a second of the player's own kick.
- **Sending a round** (the tester, 2026-12-20, #79): a level's summary has an item for each of its rounds, which opens the
  player's own email app with that round's log in an email to the developer. The player picks the rounds worth sending and
  sends the email themselves; the game has no internet permission, and a log lives in memory only until its summary is left.
  Another item for each round copies the same text, to paste into an email (2026-12-28, #237). A log keeps
  its last 100,000 characters: Android does not hand much more than twice that from one app to another (#236).

## Controls: plain touch, screen reader off

This used to be the hardest unknown. With TalkBack on, Android turns single-finger touches into
exploration and eats swipes, so the earlier drafts planned workarounds. With TalkBack off during a
match the game gets ordinary touches, and the question shrinks to which scheme feels best by ear.
The candidates were weighed in the phone controls test (0b), which the app itself (0c) has replaced:
the tester plays the real game on their phone. What shipped in 0.1.0 is drag; tilt is deferred.

1. **Drag to steer** (in 0.1.0). Touch anywhere and drag: the direction of the drag from where the
   finger landed is the steering direction, and lifting the finger stops. Any finger taps to kick,
   even while another steers, so no spot on the screen has to be found. Two fingers tapping say
   where you are, and three pause.
2. **Tilt to steer** (accelerometer), with a tap to kick. Deferred: it is not in 0.1.0.
3. **A Bluetooth keyboard or gamepad.** Wanted regardless, as the most reliable option.

## After v1: 3D audio for headphone players

This used to be the second hardest unknown. Since the game is built for speakers, it no longer
blocks anything. Browsers have per-source HRTF built in, which is why the browser trial can place
a sound ahead of or behind a player with headphones. Android has no per-source HRTF for game audio.
Its Spatializer (Android 13 and later) is for multichannel media on supported devices, and
AudioTrack and Oboe don't do per-source HRTF either. If headphone players ask for it after v1,
the candidates are, in my order of preference: **Steam Audio** (has an Android build), **OpenAL
Soft with HRTF** through the NDK, and **Resonance Audio** (archived, a last resort). Until then,
headphones on Android get plain stereo pan.

## How it gets made

My calls:

- **Platform: mobile, decided by the owner on 2026-11-08.** Android, Kotlin and Jetpack Compose, with
  a pure-Kotlin `:core` module and an `:app` module, the same structure and conventions as
  chess-puzzles (200-line files, the test and coverage gates, the review rules in its `CLAUDE.md`).
  A browser version follows only if it comes cheaply. To keep that door open, `:core` uses no
  Android or JVM-only APIs, so Kotlin Multiplatform can compile it to JavaScript later and a browser
  shell only adds sound, keys and drawing around it. Nothing for the browser is set up until it is
  wanted.
- **`:core` is the match**: a deterministic simulation on a fixed tick with a seeded random number
  generator, so a match can be replayed exactly in tests. It emits game events (kick, pass, board
  bounce, tackle, "voy", foul, goal, whistle) plus positions each tick. Commentary selection (event
  → phrase) also lives in `:core`, so it can be tested.
- **`:app` turns state into sound**: an audio engine that places and mixes the layers above, plus
  input and the menus. The engine needs low latency, many simultaneous sounds and per-sound live
  volume and filter, with a limiter on the mix. Android's built-in audio APIs or Oboe (the
  builder's choice) cover that. Stereo pan for headphone players is a small extra on top.
- **Fully offline**: no network permission, no ads, no tracking. It ships like our other apps, with a
  GitHub release APK that actually downloads, a privacy policy page and an F-Droid-friendly build.
  Every sound effect must be original, synthesized or CC0.
- **Low vision**: a simple top-down pitch in high contrast, with big dots for players and ball. It is
  optional, and it is never the only place any information appears.

## Building it in slices

Each slice goes to the tester and waits for their feedback before the next one starts.

0a. **Navigation prototype** (built, in `prototype/`, live at
    https://soccer.cocode.dk/): a browser page for a computer with a keyboard,
    played on speakers by default. A clear "computer only" notice sits at the top, with a link to the phone test. A sound setting
    switches between speakers (no panning, side calls as short recorded clips, beacons that speed
    up as you near them, and a gentle distance fade with a floor, so a far ball stays audible) and
    headphones (3D placement). The side calls are clips, not speech, because a screen reader can't
    drop a line once it is late: a word queued behind a long line came out seconds after the ball
    had moved. Peaks are capped in both. A language setting switches the
    page and the voice between English and Persian. It uses the browser's Persian voice if there is
    one. Otherwise it switches to "My screen reader speaks", so the player's own screen reader
    reads the game in its Persian voice. It has three levels: find a still
    ball, take the ball to the goal and score, then beat a keeper. A "Learn the sounds" step plays
    the main sounds, named by the voice, before the first round. Each round has a give-up key and a
    2-minute cap. The results record start distance, time, path efficiency, how often the player
    asked where they are, board bumps, kicks, wide shots, saves and give-ups, so the tester can send
    them back. The results panel has a **Clear results** button: the first press says, through the
    status line a screen reader announces, that a second press within 15 seconds deletes all stored
    results; a held Enter does nothing; the level in progress is kept. The player can set the
    speech rate and choose the voice. It answers whether the
    sounds are enough to play by ear on speakers before any Android work.

0b. **Phone controls test** (built, throwaway, in `prototype/phone/`, live at
    https://soccer.cocode.dk/phone/): a page in the phone's browser, played on the
    phone's speaker, that reuses the trial's game, sounds, clips, speech and two languages: nothing
    to install. With TalkBack on, the start screen is an ordinary page with a Start button. Start
    tries up to three voices in turn until one really starts speaking: the chosen language first (a
    voice flagged as on the phone, then one flagged online), then English the same way. The flag only
    sets the order, because Android browsers are known to set it wrongly. Every try is
    recorded, which also answers which Persian voice the phone has. When only an English voice speaks
    it speaks English and says so; when none speaks it says so on the page, keeps TalkBack on and
    stops. Then the game's voice asks for TalkBack to be turned
    off and a swipe up: a one-finger swipe reaching the page proves TalkBack is off. One self-spoken
    menu follows (swipe right or left to move, double-tap to choose): **Drag to steer**, **Tilt to
    steer** and **Finish**. Each scheme plays level 2 of the trial, three rounds, after a short
    spoken explanation. Drag steers from where the finger landed, snapped to the 8 keyboard
    directions; tilt steers from how the phone is held as each round starts. A tap kicks, two
    fingers tapping say where you are, three go back to the menu. The phone buzzes once when the
    ball comes into reach and twice on lining up with the goal. Finish asks for TalkBack to be
    turned back on and shows the results as text to copy: the rounds per scheme, the voices found
    and which one spoke, and whether vibration, tilt, fullscreen, the portrait lock and the wake lock
    worked. For a sighted person watching, the touch surface shows the phase and the gestures that
    work now, the menu, the pitch turned so up the screen is toward the goal, and the last few lines
    as they are spoken; it takes no touches and never holds up a sound. If the browser still gets in
    the way on the tester's phone, it becomes a small throwaway
    APK instead. Output: the chosen control scheme, whether the buzzes help, and whether the game's
    own voice is enough to get around without the screen reader.

0c. **The app's first release, 0.1.0** (built, in `core/` and `app/`): the trial's three levels as an
    Android app, with drag steering. It replaces the phone controls test: the tester plays the real
    game on the phone's speaker with the screen reader off, in English and Persian, instead of a
    throwaway page. Its menus and speech engines are as described under "Menus, the screen reader
    and the match screen". Tilt, results sharing and a speech-speed setting were left out of 0.1.0.
    All sound is synthesized in code and all speech comes from the phone's engine, so the app ships
    no audio files.

(An earlier plan had a slice 0c here, a 3D audio library test on Android. It is dropped: the game no
longer depends on 3D audio. See "After v1".)

1. **Penalty shootout**: five penalties each, taking and saving. As the taker, pick a direction and
   time the shot. As the keeper, listen to the run-up and dive. This proves the audio engine,
   commentator, crowd and controls in a small, fun package, and it ships to the tester fast.
2. **Training pitch**: the player alone with the ball, the goal and the goal guide. Learn to find
   the ball, dribble and shoot. Includes the sound gallery, where every sound can be played with a
   spoken explanation.
3. **Full match**: 5-a-side against computer opponents, with guiding voices, full commentary,
   difficulty and speed settings, and a made-up league of teams to play.

## Questions for the tester

These go in a later email, most important first:

1. Phone or computer? (Already asked. The owner chose mobile; a strong wish for computer would bring the
   browser version forward.)
2. Is blind-football-style 5-a-side OK, or do they want the feel of regular 11-a-side?
3. Have they played audio games they loved or hated, especially sports ones, and why?
4. ~~Do they play with headphones?~~ Answered 2026-11-09: no, they play on the phone's speaker.
   The game is built for speakers.
5. ~~Which language should the commentator speak?~~ The owner chose English and Persian on
   2026-11-09. Ask whether the Persian voice sounds right.
6. Are loud sounds a problem on speakers too? Which ones, and is the capped mix comfortable?
7. ~~Is turning TalkBack off and back on as easy on the phone as on the computer?~~ Answered
   2026-11-15: yes, for most players it is easy. (Asked 2026-11-12.)
8. ~~Which Persian voice or speech engine does their phone use?~~ Answered 2026-11-15: eSpeak NG.
   (Asked 2026-11-12.) The game uses the phone's own engine, so the menus speak offline in the
   voice they know.

## Left to the builder

- Survey existing audio sports games (for example on audiogames.net) before slice 1. Note what
  players praise and complain about.
- The exact sound designs, phrase library, AI behaviour, physics tuning and visual style.
- The audio API choice, within the constraints above.
- The detailed rules, within "inspired by blind football".
