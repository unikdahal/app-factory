# Cricket Career: decisions, numbers, what is not tested

Status: **the street chapter and chapter 2, "Pencil and ink", are built: two stories in twelve parts each.** The owner has played earlier versions of the street on his phone. Nobody has played chapter 2 on a phone yet.

- Store title: My Cricket Career: Story Game. Name under the icon: Cricket Career.
- Package: `com.inkfernstudio.cricketcareer`. The owner confirms the studio name before the first upload. It can't change after that.
- Shop: off.
- Brief: chapters 1 to 17 of the owner's page. This file only holds what was decided on top of it, and why.

## What exists
One street at six hours of the day, a story in twelve parts with thirteen people, 25 named shots, a second batter to run with, three ways to bat, coins, skills, bats, a diary, sound, vibration, settings, a hidden page for testers. Chapter 2: seven grounds, five rooms, 57 scenes, 12 matches with new questions (last section).

## Decisions
| What | Why |
|---|---|
| Godot 4.8 stays | Proved in the pipeline on 23 Dec 2026: Google's test ad was loaded and shown, the shop library loaded, the export worked. No need for 4.7.2 |
| A small Java class of our own, `addons/phone_bridge` | The engine gives touches without a time, so a touch would only be as exact as a frame (16 ms). A Perfect is 20 ms wide. The class passes on the phone's own touch times, also those between two frames. It also gives short clean vibrations, and asks whether other music plays and whether the person has turned animations off |
| Own sine, cosine and e-power | The library versions differ between processors. With ours, the same touch gives the same ball, bit for bit. A test on x86 and on ARM compares a fingerprint of 600 balls |
| Stumps are three sticks, not a wall | The eye stands behind the batter. A wall there would hide the feet and the ball |
| The ball is drawn larger than it is, and larger still when far away | At true size it is 4 pixels wide at the rope |
| After the ideal moment the ball is drawn a little slower until the flick is read | A late flick is read 70 ms after its start. The bat must still meet the ball. The rules don't use the drawn ball |
| Fielders need 0.7 s to half of full speed, and a dive at a fast ball fails 42 times in 100 | With the first numbers nothing got past them on a large ground: 2% fours instead of 14 to 19% |
| The bowler gets a little faster from over 3 to over 14 (1,050 to 890 ms) | One over has no career around it. Without this a strong thumb has seen everything after five overs. The test text says the speed of each ball |
| The chalk wall on top is the score board | It is the first of the five boards of chapter 11, and it hides nothing that matters |
| Team colour is teal `#0FA3A3` | It is the strongest contrast to the orange street. Nothing else in the picture uses it |
| Letters: Khand 700 for headings and numbers, Mukta 600 for text (both SIL, licence in `look/font/OFL.txt`) | Latin and Devanagari. The round letters before looked like a game for small children; the owner asked for a grown-up look |

## The sign of each ball
| Ball | What to see |
|---|---|
| Straight | Arm next to the ear, front arm up |
| Moving in | The arm swings wide, away from the head |
| Moving away | The body bends, the arm comes over the head |
| Slower | The arm is up too early and waits, the ball flies higher |

## Batting table with the real rule
2,500 balls for each kind of player, `godot --headless --path . -s tests/table.gd`. The computer thumbs are a guess: a spread in ms and an error of the eye in degrees, in `tests/hands.gd`.

| Player | Runs per 100 balls | Balls until out | Fours | Sixes | Runs a wicket | Perfect | Missed |
|---|---|---|---|---|---|---|---|
| First over ever, in the street | 148 | 8.9 | 18% | 5% | 13 | 20% | 11% |
| Regular player, club | 130 | 13.7 | 16% | 3% | 18 | 26% | 5% |
| Regular player, league | 159 | 12.9 | 20% | 6% | 20 | 26% | 4% |
| Regular player, World Cup, trained | 171 | 11.2 | 22% | 8% | 19 | 24% | 5% |
| The same without any training | 97 | 8.8 | 11% | 2% | 9 | 19% | 11% |
| Strong player, World Cup | 248 | 17.9 | 29% | 17% | 44 | 36% | 1% |
| Only big hits | 290 | 4.1 | 20% | 31% | 12 | 19% | 10% |
| Never a big hit | 135 | 26.6 | 23% | 0% | 36 | 26% | 3% |
| Random taps | 8 | 2.9 | 1% | 0% | 0 | 2% | 88% |
| Poor reader of the ball | 111 | 7.6 | 12% | 3% | 8 | 20% | 11% |
| Good reader of the ball | 194 | 11.3 | 25% | 10% | 22 | 26% | 4% |

- A good reader of the ball makes more than twice the runs a wicket of a poor one. Training doubles them too.
- **Off the plan:** only big hits end after 4 balls instead of 6. The street was too kind at first (37% fours); see the last chapter.

## 10,000 overs in the street
`godot --headless --path . -s tests/overs.gd`

| Hands | Runs an over | Overs with a four or six | Four in the first six balls, new game | Wickets an over | Best over |
|---|---|---|---|---|---|
| New player | 9.1 | 80% | 79% | 0.60 | 28 |
| Weak hands | 5.7 | 56% | 54% | 0.90 | 23 |
| Regular | 13.0 | 95% | 94% | 0.43 | 32 |
| Strong | 19.0 | 100% | 100% | 0.22 | 34 |
| Random | 1.2 | 9% | 9% | 1.53 | 13 |

## Sound: can five contacts be told apart?
Measured by `python3 sound/check.py`. This shows that they are different. Whether they feel right, only ears can say.

| Sound | Loudness | Brightness, Hz | Below 150 Hz | Length, ms |
|---|---|---|---|---|
| Perfect | -10 dB | 1574 | 14% | 89 |
| Good | -14 dB | 1285 | 1% | 37 |
| Edge | -25 dB | 4734 | 0% | 9 |
| Block | -17 dB | 447 | 1% | 32 |
| Missed: air | -25 dB | 1775 | 0% | 119 |
| Missed: gloves | -14 dB | 323 | 12% | 37 |
| Out: stumps | -9 dB | 1250 | 0% | 221 |

## Size and speed
| What | Limit | Now | Where |
|---|---|---|---|
| Download for a 64-bit phone | 45 MB | 28 MB | release file for one processor, GitHub |
| Permissions | internet, vibration, shop | vibration only | read from the finished file |
| 16 KB pages | needed | ok | zipalign on GitHub |
| Game logic in a frame | | 0.1 to 0.2 ms, at most 1 ms | cloud machine, **not a phone** |
| Start on two emulators | | 4.5 and 7.6 s | GitHub, drawn without a graphics chip, **not a phone** |
| Triangles, batter | 3,500 | 3,500 | |
| Triangles, street | | 22,000 | |
| Start on a phone with 3 GB | 4 s | **not measured** | the hidden page writes it into the copied text |
| Frames on a cheap phone | 60 a second | **not measured** | same |

If a phone can't hold 50 pictures a second for two seconds, the game draws at 80%, then without small shadows, then at 66%. The ball never gets slower.

## A black picture, and what it taught
The first emulator run was green, and the 3D picture was black. Two reasons. The engine reserves room for 96 lights and 64 decals, which is too much for some graphics drivers: `project.godot` now asks for two of each. And the emulator's old mode `swiftshader_indirect` gets even the simplest 3D colour of this engine wrong. So the walk now runs in two other modes, the game measures its own picture, and a dark one fails. `services/diag.gd` tests a driver with nine small squares.

## With ads and shop inside (for milestone 7)
The plugins bring these permissions: internet, network state, advertising ID, billing, wake lock, foreground service, and **READ_BASIC_PHONE_STATE**. The last one has to be explained or removed before a store version.

## How to work on it
```
python3 look/make/figure.py && (cd look/make && python3 street.py) && python3 look/make/small.py && python3 sound/make.py && python3 sound/stadium.py
godot --headless --path . -s look/make/bake.gd     # shapes to engine files
godot --headless --path . --import
godot --headless --path . -s tests/run.gd
tools/pic.sh out=out/a what=ball angle=30 size=80 err=12 kind=1 length=0     # 24 pictures of one ball
```
The pipeline is `.github/workflows/cricket.yml`. Write `[plugins]` in a commit message to test the ads and shop plugins again. Pictures: branch `shots/cricket-career`. Test build: release `cricket-test`.

## What nobody has tested
- Fun. Sound, vibration, smoothness and start time on a real phone.
- Whether "Hold and let go" and "Easy" are good. They work in the tests, but no person has used them.
- Old graphics chips (Adreno 3xx to 5xx, Mali-T, PowerVR). If someone sees a black or broken picture, that is the first thing to report.
- TalkBack, text at 200%, tablets, phones with a hole in the glass.
- What the wrong signs of the bowler do to people who have never seen cricket.

## What is weak
- The low triangle count shows on the leaves and on the friends' faces from near.
- When the ball rolls to the rope, the lower half of the picture is empty ground.
- The game names its texts in one file, but the test page uses the names of the numbers as they are.


## 23 December 2026: after the owner played the first build

He asked for a story, coins, richer pages, more realistic people, harder wrong shots and applause.

| Decision | Why |
|---|---|
| People are built in Blender from the free MakeHuman body, then made light (see `look/make/people/README.md`) | Faces and hands of real anatomy. The old figures were made of tubes |
| Clear afternoon light instead of an orange evening | Skin looks like skin |
| `strict` per ground: the wrong side costs up to 58% of the speed, a thick edge 34%, and big swings go up instead of far | Wrong shots brought fours. Now 19% of them reach the rope in the street and 8% at a club, against 90% and 42% of the right ones |
| The street slows the ball more (`rough` 3.9) | A weak hit stops |
| Story, eight matches with a target, three stars, coins, three skills, four bats, three goals a day | Nobody is thrown into the game any more. A missed day costs nothing |

`tests/matches.gd` prints how often computer players win each match.

Known weak spots: hems of the long shirts bunch up; the far houses are plain; cloth doesn't move by itself.

## 23 December 2026: one story, told deeply

He asked for more story, and for this one story to stay and grow. **"One bat, two names"** is the standard: these people, this street, this secret. New chapters continue it. No second story next to it.

- Source of truth: `content/street.json`, edited by hand (or with `lines.py` and `shown.py`). `content/make/street.py` wrote its first version and is kept for reading only: it stops when it is run, because it would throw away what was changed since.
- A part is: a scene, a match, a scene after winning or losing. Three matches have a break in the middle. Fifteen talks open one after the other; nobody has to hear them.
- Choices leave marks (`Career.leave_marks`). A line with `"if"` is only said if the mark is there. No choice is the right one. The diary remembers what was chosen.
- Every part ends with an open question. It stands on the home page until the next part answers it.
- An older saved game starts the new story. Coins, skills and bats stay (`Career.STORY`).
- After three defeats a friend can finish the match. The story never stops at a match that is too hard.
- `tests/story.gd` plays everything from the first ball to the last page without a picture, about half a minute on the cloud machine. The build does it with both kinds of answers.

| Decision | Why |
|---|---|
| Fours have to be earned: `rough` 6.2, `soft` 0.90 and 0.72, `fade` 0.50, `strict` 0.85 in the street | Two of three balls of a regular player went to the rope. Now 29 of 100 are fours and 10 sixes. A wrong shot that is timed well reaches the rope in 3 of 100 cases, a right one in 43 |
| Runs are run. The button "One more!" shows how likely it is | With fewer fours the game between them has to be interesting |
| The thumb moves the batter before the ball is bowled | Makes room for another shot, but shows the stumps and costs 12% of the timing at the end of the step |
| Six hours of the day from one set of worked-out light (`look/hours.gd`) | A night on the roof costs no second street |
| A soft light next to the eye in scenes (`film_light`) | Faces were black against the evening sky |
| The eye: near, nearer, over the shoulder, and never through somebody (`life/stage.gd`) | A long talk must not look at one picture |

The table of wins is in the next chapter, because the street became easier there.

Not built: the school. Not tested by a person: the balance, the pace of the story, the sound of the music.

## 23 December 2026: the base first

He played it and said: running and run-outs are broken, the street is too hard, it doesn't flow, the story sounds written. Nothing new was built. What was there was made again.

| Decision | Why |
|---|---|
| One list of times for a run (`_result.legs`, `_leg()`, `_arrive`). Rules, runners, throw, stumps and camera all read it | Before, the rules took 2.0 s for a run and the picture 1.12 s. "Run out" was shown while the ball was still in somebody's hand |
| Every body has weight (`Rig.soften`), the camera is a spring, a short dark moment lies between two balls and between two places | Poses and pictures changed within one frame |
| `tests/flow.gd` plays balls and looks for jumps and for people inside each other | An eye on films finds one in ten. At most one ball in 150 may twitch |
| `ease`, `hands`, `nasty` for each match (`Career.ground_of`), and more help after each defeat | A slow climb over twelve parts instead of a wall at the start. The third star is the challenge for those who are good |
| Matches got more balls instead of tiny targets | Four from six is over after one hit |
| A ring closes on the ball, an arrow lies at the thumb. Both can be switched off | Nobody could know when and where |
| The first ball of the game waits in the air until you flick, the next three slow down | One learns it by doing it, and the story begins with a hit |
| The street comes with you: good balls fill a bar, people clap to the run-up, a full bar gives wider timing for four balls | Something grows from ball to ball |
| The story has the same plot, but people interrupt, tease, get embarrassed and talk about food. The new boy is called Tuesday | "Doesn't have that human touch" |

How often computer players win (`tests/matches.gd`; they only call runs that are safe):

| Match | Target | First time ever | The same after two defeats | New player | Regular | Strong |
|---|---|---|---|---|---|---|
| The new kid | 8 from 9 | 92% | 97% | 100% | 100% | 100% |
| Tea with a lot of sugar | 11 from 12 | 93% | 98% | 99% | 100% | 100% |
| Under Uncle's window | 13 from 15 | 98% | 98% | 99% | 100% | 99% |
| A piece of a door | 15 from 15 | 89% | 96% | 99% | 100% | 100% |
| The man at the wall | 17 from 18 | 92% | 97% | 99% | 100% | 100% |
| White shoes | 18 from 18 | 84% | 95% | 99% | 100% | 100% |
| Onions | 20 from 18 | 70% | 88% | 98% | 100% | 100% |
| After the rain | 19 from 18 | 68% | 84% | 99% | 100% | 100% |
| Don't talk to me | 21 from 18 | 54% | 75% | 97% | 100% | 100% |
| Like a sparrow | 24 from 21 | 50% | 73% | 97% | 100% | 100% |
| Eleven letters | 26 from 21 | 29% | 52% | 89% | 99% | 100% |
| One of us | 30 from 24 | 26% | 44% | 89% | 100% | 100% |

The computer players were too good before: "New player" won 69% of the first match, and a real person still found it too hard. "First time ever" is a much worse hand. Whether it is bad enough, only people can tell. The table doesn't know the ring, the arrow and the clapping, which all help.

## 23 December 2026: how he stands and holds the bat

The owner: "the stance doesn't look professional". `tools/pic.sh what=stance` (and `kind=1` for the hands) shows it from all sides.

| What was wrong | What it is now |
|---|---|
| A gap between the hands, thumbs in the air | Each finger closes joint by joint until it touches a handle of 37 mm (`look/make/grip.gd`), the thumb comes over them, the hands touch |
| The head tipped over with the back | Level eyes (`Pose.level`), and a head that turns fast but never at once. It stays down for a moment after the hit |
| Knees together, the bat far in front | Feet as wide as the shoulders, knees over the toes, the back straight from the hips, the bat next to the back foot |
| The bat came up only when a thumb was down | Two taps while the bowler comes, then it goes up over the slips when he jumps |
| A hollow bat with corners | Rubber grip, round shoulders, bowed face, spine, closed toe |
| The leg glance was played behind the body | An upright bat in front of the pads, only the wrists turn |

## 23 December 2026: the parts that every later chapter uses

The owner asked for a professional body and stance without equipment, a home for the app, a goal that says "this is a career", and work on the parts that stay for the whole journey. No new chapter was added. These are the parts, and what changed in each:

| Part | Where | What it can do now |
|---|---|---|
| People | `look/make/people/`, `look/rig.gd` | Athletic build, fitted sport shirts with panels and number, trousers narrow at the ankle, long shirts sewn as one round piece. 13 people, all dressed when they are modelled |
| Moving | `look/moves.gd` | A running round with contact, push off, heel to the seat and knee drive. It is made from two foot paths (jog, sprint) that are mixed by speed, so a new speed needs no new animation |
| Bowling | `Moves.bowl` | Take off from the front foot, long straight arm over the top, follow through across the body. The signs of each ball are the same as before |
| Fielding | `Moves.catch_ball`, `Moves.dive` | High and low catches look different. If a fielder must run faster than 3.6 m/s to a ball below 1.45 m, he dives, slides and holds the ball up. The rules still decide who catches; `_let_it_fall` only lets the ball come down to a natural height |
| Camera | `match/over.gd` | It follows the ball, comes down for a run-out, and now runs along to the fielder for a catch |
| Batting | `Moves.stance`, `Moves.shot` | Stance, backlift and all 25 shots were looked at again with the new body |
| Light | `look/hours.gd`, `look/shaders/` | One colour grade for all pictures, dark spots under shoes, a real pitch with worn places |
| Career | `Career.add_match`, `Career.step`, `life/road.gd` | Totals that every chapter adds to. Seven steps: street, school, district, state, big league, country, world final |
| Milestones | `Career.MILES` | Runs, fours, sixes, perfect hits and wins of the whole career, each paid once. They have no date and can't be lost |
| Blending | `Rig.soften` | A jump is a sudden change of speed, not speed. Fast movements stay fast, sudden new poses melt in. Before this, movements from a strip were never softened, because the strip gives the same pose object again and again |
| The hero's moment | `OverPlay._show_him`, `Moves.salute` | After a six or a perfect four the eye goes to him for a second and a half. Off with calm pictures, ends with a tap |
| Texts | `Ui.fit`, `Ui.lines` | No text on the board or in a bubble is cut any more. Two of them were: the third line of a bubble and the rule "over a roof is out" |
| Screens | `life/title.gd`, `life/ui.gd`, `life/home.gd` | Splash and title are the same picture. New people see the road and the cup, then dream of the world final and wake up in the street. Whoever comes back is home after a moment |
| Sound | `sound/stadium.py` | Music of a full stadium for title and dream |

To add a chapter: set `Road.BUILT`, let `Career.step()` return the new step, write its content file. Nothing in the table needs a second version.

Only the first step can be played. The road says so ("The school team is being built").

Pictures of one movement: `tools/pic.sh out=out/x what=action line=bowl|run|jog|throw|catch|low|dive|cheer angle=90 times=from,to,step`. Portraits: `what=faces`. Title picture: `look/make/stadium.py` (Blender), `what=poster`, `tools/poster.py`.

Not tested by anybody: how the music and the crowd sound on a phone, and how fast the new bodies run on a cheap phone.

## 24 December 2026, later: "who hits shots like this"

The owner said that the bat was still held wrong, that no human moves his arms like that, and that everything looked immature. He was right on all three.

| What was wrong | Why | What it is now |
|---|---|---|
| Both hands held the bat upside down | The thumb side pointed to the top of the handle. We had looked at small pictures and called it right twice | Thumbs are nearer to the blade, the hands touch, both Vs lie in one line. `look/make/grip.gd`, `StreetView._hold`. It is checked by the places of the bones, not by eye |
| The front elbow stood beside his face, the forearm hung down | The front arm had half its length after the hit, so the elbow had to go somewhere | `Pose.open`: through the ball the front arm is nearly straight, it folds only when the hands have come up. `_arm_cost` knows what an arm can't do. All 25 shots are written anew in `look/batting.gd` |
| The elbow popped out before the chest | `Rig.past_body` turned an arm round the whole chest because of three millimetres | A batter's elbows are worked out once, with the ribs in mind |
| **His step to the ball never happened, the front foot was under the ground** | In play he was posed twice in every picture, first waiting, then stepping. The soft change between the two never came to rest | He is posed once. `_batter_waits(dt, show)`. The films of the shots alone could not show this: always film real play too |
| Dolls: small head, long neck, balloon shoulders, tight shirts | The plain figure of the body maker is eight heads tall | Seven and a half heads, a short neck, a loose cricket shirt that falls from the shoulders, one closed hem (`cast.py` `HEAD`, `SPORT`) |
| Everybody stood in the same way, arms hanging | One pose | Weight on one leg, four ways of standing (`Moves.stand`) |
| A thin, empty street | Boxes with flat windows, hills behind | Windows with depth, shutters, curtains, ledges, painted lower walls, flowers, flags, bicycles, a rickshaw, the houses of the next streets, grass and stones (`street.py`). The picture has 16 % more triangles than before |
| Toy buttons, round letters | | `Ui.plate`: plates with light on them, new letters, darker blue |
| Dials instead of shots in the book | | A picture of you in every shot (`tools/pic.sh what=book`, `tools/book.py`) |
| The title and the dream | Everything equally sharp, an empty ground | A ground as a fast lens sees it: only he is sharp, sixty thousand people are light (`stadium.py`, `tools/poster.py`). The second picture of the dream shows him at the bat |
| The replay | One flat side view | `match/replay.gd`: the whole movement, very slow at the hit, then from the other side, then the ball's way |

The icon on the phone was still the first cartoon. It is now the same boy in the same night as the title (`tools/icon.py`).

A script of the game may never use a class from `tools/`, `tests/` or `look/make/`: those folders don't go to the phone. The hands did, and the app had no match on it. `test_the_game_needs_no_tools` watches it now.

A late swing leaves the feet where they are, and the trunk has a highest speed (`StreetView.pose_batter`): in three times 150 balls his head never moved faster than 14.3 m/s, without one jump.

How to look: `tools/pic.sh what=film line=all angle=90 times=-0.1,0.6,0.06` draws every shot as a row, `what=play kind=play` a real ball.

## 24 December 2026: his four screenshots

The owner sent four pictures from his phone: a wrong left hand, one dark finger, a torn shoulder, a hole and a frayed hem in the shirt, a white spotted face at the bowler's end, hatched leaves, a cornered flame, and words over the player's face. He asked to learn how the best hold a bat, from all sides. We took the technique only. The player stays our own invented boy.

| What was wrong | Why | What it is now |
|---|---|---|
| Hands beside the bat, wrists bent by more than a right angle | Hands were set once for the stance. In the shots an arm was often too short, up to 30 cm | `StreetView.pose_batter`: the body turns and leans until both hands reach. `_take` looks for the grip and the elbow where the wrist is straightest. Both hands hold the handle in every shot |
| An arm went through the chest | Nothing knew where the chest is | `Rig.past_body`, `_face_hands`: the chest turns with the hands, elbows go round the ribs |
| The grip itself | Fingers had fixed angles | The V grip that coaches teach: both Vs in one line down the back of the bat. Fingers are closed joint by joint for each hand, for five ways the handle can lie across it (`look/make/grip.gd`) |
| Torn shoulders, a thin arm at the joint | One bone ended where the next began | Eight more bones that stand half way (shoulders, elbows, knees, hips), and a collar bone that moves with the arm |
| Hole, frayed hem, dirty panels | The simulated folds were in the shape itself, and the shirt was cut into many crumbs for its picture | A smooth, even net. Folds only in the normal picture. Pieces as a tailor cuts them. Panels and lines are drawn by measure, not by triangle |
| One dark finger | Two pieces of the skin picture lay over each other | They lie apart |
| White spots in the bowler's face | The lighter version of a near face pushed the eyes through the lids | Near people keep one whole face, far people have a body of their own |
| Hatched leaves, cornered flame, hard gold edge | Drawn by formula with sharp steps | A leaf picture with soft edges (since 26 December real leaves, `look/make/treework`), a round flame, a soft glow |
| Words over his face and his raised arm | They stood at one place | In his moment all words stand below his chest |

How to look: `tools/pic.sh what=close line=stance,ready,cover_drive@0.0,salute1 angle=0,90,180,270 kind=hands|up|body`. After `@` stands the time in seconds after bat and ball meet, for any of the 25 shots. Small contact sheets hide these faults. Look at the size of a phone.

## 24 December 2026, evening: every shot and its replay, measured

- **Feet that stand.** `Rig.plant` keeps a foot that is on the ground in its place in the world. When the body has gone on too far, the foot takes a step, one after the other. It works for everybody on the street; `Rig.pace` slows the steps in a slow film. `Moves.stride(speed)` says how much ground one round of running covers, so whoever moves a runner turns his legs by the way he really makes.
- **Joints with a highest speed.** An elbow or a knee can't stand on the other side from one picture to the next (`Rig._round`).
- **The hands stay before the chest.** For a ball at the hip or higher he meets it higher up on the blade and the bat lies across. With cross-bat shots he steps away from a ball that is too near, and after the hit the hands go round him in a bow.
- **After the shot** one hand lets go, the bat comes down, he stands up and looks after the ball (`OverPlay._lets_go`, `Moves.at_ease`).
- **Running:** a start, full speed, braking, the bat over the line, a turn. "One more" in the middle of a run no longer moves the runners in one picture.
- **Replay:** the partner stands where he belongs, the whole body and the bat are in the picture, the second view shows his face, there is a reflector for the dark side, and it ends like live play.
- While it gets dark between two balls nobody freezes.
- **`tests/glitch.gd`** looks at the bones in every picture of a real match: feet that slide, feet or bat in the ground, hands off the bat, bat or arms in the body, wrists, joints that pop. `each=all` plays all 25 shots three times, with their replays. A bad finding, or more than 4.5 small ones in 100 pictures, breaks the build.
- To see it: `tools/pic.sh what=each line=pull times=... film=...` films a shot live and through the cameras of its replay, `what=hits` many random balls, `near=who,angle,distance` puts the eye next to a person in a real match.

## 24 December 2026, night: the player understands every ball

- **The ring round the thumb** (`Hud._draw_field`, `_draw_flick`): a red dot for each fielder as seen from the bat. Its size is `BIG_FROM_DP`, so a flick across the ring goes into the air and one inside stays on the ground. After the flick it shows the flick (teal, gold, orange for soft, along the ground, in the air) and, as a white dot, where the ball really went. The dots show only with the timing help on; the flick is always shown.
- **He reacts:** bowled, beaten or caught behind he looks round, then his shoulders fall and a hand goes to his head or hip (`Moves.let_down`).
- **High balls:** a ring on the ground where the ball will come down (`OverPlay._mark_landing`), and the eye goes close to the catch.
- **Shot map** on the result card (`life/shot_map.gd`): every ball of the match keeps its shot, angle and distance in `results`.
- `tools/pic.sh what=ends line=bowled,behind,caught,runout,roof,six,four,dropped times=from,to,step` plays until an ending comes and films it.

## 25 December 2026: 2002 issues, and every shot from film

A list of 2002 issues was made first (played, filmed, and measured with `tools/measure.gd`), then the work began at the top of it.

- **All 25 shots come from films of real batting.** The path of the body is read from film outside the repo; `look/make/filmed.gd` turns four measured movements and one recipe per shot into `look/library/shots.res` (204 clips: height and line of the ball). No footage is in the repo. Rebuild: `godot --headless --path . -s look/make/filmed.gd [-- only=pull,cut]`.
- **Each shot meets the ball at its own place** (`Swing.meets`): a drive in front of the body, a late cut behind it. `OverPlay._late` shifts the picture of the ball a little, the rule itself never.
- **The swing goes on from where he waits.** Before, a quick flick started the finished movement at its very beginning, so he fell back into the stance and stepped again within a tenth of a second. Now he steps for the shot the ball asks for (`OverPlay._asks_for`), waits there, and `Swing.lead` only decides how fast the bat comes down. The body may take longer than the bat (`Swing.come_from`). `tests/flow.gd` fails when his head is faster than 12 m/s in a swing.
- **Feet that have landed stay** (`filmed.gd`, `make`), jerks of the body are taken out (`_steady`), and a turn beyond half a circle goes on counting instead of spinning back.
- **People** are built by `look/make/people/` (a lean player with wide shoulders and a narrow waist, collars that lie on the neck, grey beards for grey men). Eyes lead the head, the upper lid follows the eye, the iris is brown and not black (`eye.gdshader`, `Rig._gaze_to`).
- **Talks:** `Moves.say` has eight gestures that fit the mood of a line, listeners nod and shift their weight, `Stage.wide` finds a place where every head can be seen, and `tests/sight.gd` checks that in 2060 pictures.
- **Nothing is lost:** the back key of the phone goes one step back and asks before a match is left (`life/ask.gd`); a match, a scene and a result are saved after every ball and every line. `tests/story.gd option="1 rough"` closes the game again and again while it plays the whole story.
- **Balance:** a flick beside the right side is no longer a four; a push is a single; a perfect big hit is a six in 88 of 100 balls in part 1 and in 54 in part 12. `tests/matches.gd` prints how often four kinds of players win each match. "On time, wrong side" says why a well timed ball went nowhere.
- **A keeper** stands behind the stumps, so a thin edge is caught by somebody one can see.
- **After a pause** three, two, one. The board gets thin when the ball flies behind it. Replays for sixes and every third of the perfect fours only, with "Tap to go on". The mark where the ball will land fades from part to part.
- **Reactions:** fielders and watchers start at their own time and not all in the same way (`OverPlay._dismay`).

## 25 December 2026, later: less than one glitch in 200 pictures

- **Glitches.** `tests/glitch.gd` breaks the build above 0.5 findings in 100 pictures. The checker was not made easier, the movements were made better: `Rig.ease_arms` chooses the elbow so that neither ribs nor wrist are asked too much and rolls the hand on the handle, `Rig.plant` lets a foot turn on its ball and lifts it before it goes, hands go round the front of a shoulder and not through it, and `look/make/filmed.gd` clears bat, arms and wrists over all moments of every shot (`_clear`, `_own_wrists`, `_lift_feet`). `Strip` never swings a foot past its place.
- **You catch:** when a ball goes up, tap when the ring closes on the hands. Too early or too late, and it falls out again (`OverPlay._drops`).
- **Rules that came in this round:** edges with their own ways, a scoop only for full balls, a bouncer from part 9, spin that really turns, wides from part 5, a leg that is out the second time, a captain who moves a man after a four, seven fielders from part 4, wind in part 10, two bowlers in each part.
- **A replay can be stopped:** "Look around" turns the eye with one finger, "Send picture" gives the picture to the phone (Android 10 and newer, no permission, only when the player taps).
- **Own look** in the settings: five skins, four colours of hair.
- **People** have teeth, a tongue, ten and more shapes of the face, two layers of hair and a soft hairline.
- **Checked in every build now:** whoever calls in a match is there and moves (`tests/beats.gd`), nobody speaks like a photo (`tests/acting.gd`), every sound is whole and in four versions (`sound/check.py`).

What is still weak: the app is large (the size was put aside for now), all texts are English only, and you don't throw the ball yourself after a catch.

## 25 December 2026, evening: batting only, and a bat that never goes through him

- **You only bat.** The part where you bowled yourself is gone: the over before the chase, the small game under Train, its buttons, rules, texts and tests. The owner asked for it. The bowlers of the other side are as they were.
- **A bat is wood** (`look/solid.gd`): the body as it is drawn is filled with 106 balls that go along with its bones, the blade is a box. In the finished movements the blade was in the head, a leg or the chest in 6.6 of 100 pictures, up to 12 cm. `look/make/filmed.gd` now looks for the nearest free way round him for every shot (`_round_him`), puts the front foot beside the line (`_beside_the_leg`), and there are 0 left. Between two movements `StreetView._keep_apart` does the same live, and `look/make/bow.gd` finds the way the bat comes down after each shot.
- `tests/glitch.gd` measures with the same balls: the old check knew only a thin line in the middle of the trunk and saw few of these.
- **Running** (`Moves.run_with_bat`, `reach_in`, `touch_in`, `ran_in`): he shoots out low and comes up, the knees high, the bat goes with the arm. Before the line he gets long and the toe of the bat runs along the ground, the legs never stop, and behind the line he needs three and a half metres to come to a stand. Between two runs he turns side on, low, on wide feet. Before, he stood still on one leg as soon as he was in. `tools/pic.sh what=runs line=2 times=0.2,4,0.1 near=you,90,4.6` films it.
- **Arms** (`look/make/people/wrists.gd`): where the lower arm turns with the hand the skin fell in to 1.7 cm in the middle. A third bone there, and one in the upper arm, keep it at 6.9 cm, and wrists are a fifth thicker.
- **Five scenes rewritten** by the owner (parts 1, 5, 8, 10, 11). `content/make/lines.py` reads scenes from plain text.

## 26 December 2026: real surfaces, real light

The game looked like a cartoon because every colour was made up. Now what one sees comes from photographs that anybody may use (CC0); `look/make/PHOTOS.md` says which and from where, `tools/versions.txt` pins them.

| Part | How it is made | Files |
|---|---|---|
| Walls, wood, iron, cloth, earth, bark | 16 photographs in one array; its alpha says where paint gives the colour. A second array holds the slopes | `look/make/photos.py`, `photos.webp`, `relief.webp`, `light.gdshaderinc` |
| Light of the street | Worked out with real rays into one picture (sky and bounce in rgb, sun in alpha). The sun stands behind the left shoulder of the batter | `street.py` `lightmap`, `street_light.webp` |
| Sky, trees | A photographed sky for day, evening and rain; a real tree with photographed bunches of leaves | `sky.py`, `look/make/treework` |
| Skin, hair, teeth, cloth | Photographed skin in the tone of each person, hair from real strands, teeth, threads in the cloth | `look/make/people/` |
| Goat, dogs, cow | One soft shape each, painted by points, with a coat of short hair. The goat has knees and looks round | `animals.py`, `animals.gd`, `fur.gdshader` |
| Tea glass, television, school gate | A glass one looks through; a match runs on the old television; the gate is a picture of a built place | `tumbler.gdshader`, `street.gdshader`, `school_gate.py`, `views/school.gd` |

After the hit the eye swings round the batter (`OverPlay._follow`): first he stays in the picture (`_keep_him`), then it goes after the ball and draws near, so that the man who runs after it is as large as a thumb. Words of people stand below after a ball, never over a face.

Order after a change of the street: `street.py`, `bake.gd`, import. `tests/sight.gd` finds a leaf before a face.

Shoes are painted by `shoepaint.py`, the hair of women and girls comes from the photographed shell too (`newhair.py`), portraits are lifted a little.

A run on the street takes 2.1 seconds now, not 1.6: nobody runs twelve metres in a second. The other side got slower by the same share (`slow`, `throw` in `BallRule.GROUNDS`), so each part is won as often as before (`tests/matches.gd`).

## 29 December 2026: chapter 2, "Pencil and ink"

The review of chapter 1 and the plan stand in `CHAPTER2.md`. The words are the owner's script (`content/school_script.txt`), nothing in it was rewritten.

| Part | How it is made | Files |
|---|---|---|
| Two books | A chapter is a book: scenes, matches, talks, diary, shelf, people. The second one opens when the last scene of the first one has been seen. What one said and did in the first one (`marks`) decides who sits on the bus: Bablu or Rafi | `life/career.gd` `BOOKS`, `content/make/school.py` (reads the script), `school_stage.py` (who stands where, what one sees, which numbers) |
| Grounds | Far hills in one wide picture, trees and pavilion in a second one nearer, so that they move against each other; then real ground with its own grass. Light followed with rays, once for each ground; the hour is laid on top | `look/make/world/`, `match/ground_set.gd`, `around.gdshader`, `turf.gdshader` |
| Rooms | A mesh and one picture: its colour with the light already in it, for each hour. The picture is kept in the range a phone can show, `look/baked/rooms.json` says how much the game gives back | `rooms.py`, `room.gd`, `match/room_set.gd`, `room.gdshader` |
| Whites, helmet, pads, gloves, caps | Made on each body from its own bones | `look/make/world/kit_on.gd`, `Rig.gear` |
| Letters and calls | The picture goes to whoever writes or answers, where he lives: `home` and `far` in a scene | `Stage.other_end` |

New rules, all in `rules/ball.gd`, the same on every processor:

| Rule | What it asks |
|---|---|
| `feet: go` | After the ball in the ribs the feet go back by themselves from a short ball, and the bat comes late |
| `feet: hold` | A thumb that lies on the glass before the ball lands keeps them where they are |
| `call: you` | Nobody runs until you say YES. A second tap calls him back |
| `call: yes` | You call and he comes faster, because he believes you |
| `tell: shoe` | Tej ties his shoe before the fast one, and only if you told him about it or gave him socks. Otherwise he has learned to hide it |
| `rule: dew`, `wind` | Wet grass holds the ball a moment. The crooked tree shows where the wind goes |
| `had: 26` | The final goes on where the innings stands: 26, then fifty |

The street plays exactly as before: 1,600 balls with the rules before and after, the same numbers.

| Match | Target | First time ever | New player | Regular | Strong | Regular, trained |
|---|---|---|---|---|---|---|
| Sixteen names | 10 from 12 | 36% | 81% | 99% | 99% | 99% |
| The hard ball | 14 from 15 | 14% | 52% | 93% | 99% | 96% |
| Zero | 14 from 15 | 8% | 40% | 91% | 99% | 93% |
| Nobody shouted | 16 from 18 | 10% | 46% | 91% | 98% | 94% |
| The last pair | 12 from 15, one out | 29% | 61% | 73% | 86% | 76% |
| It doesn't hurt | 18 from 18 | 7% | 31% | 90% | 99% | 93% |
| Behind the bakery | 18 from 18 | 11% | 52% | 91% | 99% | 97% |
| Sunday | 20 from 18 | 3% | 25% | 90% | 100% | 95% |
| One pencil | 22 from 18 | 0% | 6% | 67% | 95% | 76% |
| Yes | 24 from 21 | 0% | 8% | 72% | 95% | 79% |
| The machine says well done | 26 from 21 | 5% | 41% | 98% | 100% | 98% |
| Ink | 24 from 21 | 0% | 10% | 68% | 88% | 75% |

`godot --headless --path . -s tests/matches.gd -- chapter=2`. `story`, `sight`, `acting` and `beats` take `chapter=2`, too, and `rafi`.

For chapter 1 as well: the ball grows a little with the distance and never gets lost, close pictures keep the whole head, no skin looks through a collar (`look/make/people/tuck.py`), the speed next to the ball is that of a real pitch.

**A test app of its own.** The branch `game/cricket-career-chapter2` builds "Cricket Chapter 2" (release `cricket-chapter2-test`). It stands beside the other test app and touches nothing of it. At the first start it asks whether to go straight to chapter 2. The page for testers (five taps on the version) starts chapter 2 with either friend.

**What the emulator taught.** The build machine now goes through every ground and every room on Android (`services/tour.gd`, end of `tools/walk.sh`) and writes down how long each took to open and how bright it is. The first time, two grounds had a black sky: a picture 4096 wide in an array is too wide for that driver. The long pictures are cut into pieces of 2048 since then.

**Size.** The app for one 64-bit phone is 207 MB. The Play Store takes up to 500 MB in one piece (checked 30 December 2026); above 200 MB it warns people who are on mobile data. The grounds and rooms are photographs inside it (WebP), packed for the graphics chip they were 160 MB more. Smaller people would bring it below 200 MB again.

Not tested: a real phone (speed, heat, memory with the new pictures), whether YES and NO are easy to reach, whether the night ground is bright enough outdoors.
