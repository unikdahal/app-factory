# Cricket Career: decisions, numbers, what is not tested

Status: **milestone 1 built, waiting at gate 1.** People with real phones decide now. Nobody has played it on a phone yet.

- Store title: My Cricket Career: Story Game. Name under the icon: Cricket Career.
- Package: `com.inkfernstudio.cricketcareer`. The owner confirms the studio name before the first upload. It can't change after that.
- Shop: off.
- Brief: chapters 1 to 17 of the owner's page. This file only holds what was decided on top of it, and why.

## What exists
One street in evening light, one batter (right or left handed), one bowler with four kinds of ball, five fielders, eight friends who watch, three ways to bat, sound, vibration, settings, a hidden page for testers. No menu, no career.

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
| Letters: Baloo 2, weights 600 and 800 (SIL licence in `look/font/OFL.txt`) | Latin and Devanagari, friendly, readable at small sizes |

## The sign of each ball
| Ball | What to see |
|---|---|
| Straight | Arm next to the ear, front arm up |
| Moving in | The arm swings wide, away from the head |
| Moving away | The body bends, the arm comes over the head |
| Slower | The arm is up too early and waits, the ball flies higher |

## Batting table with the real rule
2,500 balls for each kind of player, `godot --headless --path . -s tests/table.gd`. The last column is the first simulation in the brief. The computer thumbs are a guess: a spread in ms and an error of the eye in degrees, in `tests/hands.gd`.

| Player | Runs per 100 balls | Balls until out | Fours | Sixes | Runs a wicket | Perfect | Missed | Plan: runs, balls, fours, sixes |
|---|---|---|---|---|---|---|---|---|
| First over ever, in the street | 251 | 10.5 | 37% | 16% | 26 | 20% | 11% | 208, 9, 26%, 15% |
| Regular player, club | 134 | 13.8 | 17% | 3% | 18 | 26% | 5% | 163, 14, 14%, 5% |
| Regular player, league | 160 | 12.1 | 21% | 6% | 19 | 26% | 4% | 186, 14, 16%, 7% |
| Regular player, World Cup, trained | 173 | 10.9 | 22% | 8% | 19 | 24% | 5% | 198, 14, 19%, 9% |
| The same without any training | 95 | 7.9 | 11% | 2% | 8 | 19% | 11% | 147, 11, 12%, 3% |
| Strong player, World Cup | 248 | 17.5 | 29% | 17% | 43 | 36% | 1% | 244, 22, 23%, 14% |
| Only big hits | 293 | 3.9 | 21% | 31% | 11 | 19% | 10% | 269, 6, 20%, 22% |
| Never a big hit | 136 | 26.9 | 23% | 0% | 37 | 26% | 3% | 149, 38, 17%, 0% |
| Random taps | 10 | 2.9 | 1% | 0% | 0 | 2% | 88% | 36, 4, 2%, 1% |
| Poor reader of the ball | 128 | 8.0 | 14% | 3% | 10 | 20% | 11% |  |
| Good reader of the ball | 194 | 11.8 | 25% | 10% | 23 | 26% | 4% |  |

- A good reader of the ball makes more than twice the runs a wicket of a poor one. Training doubles them too.
- **Off the plan:** the street gives more fours than planned, and only big hits end after 4 balls instead of 6. Both are left like this until real thumbs have played.

## 10,000 overs in the street
`godot --headless --path . -s tests/overs.gd`

| Hands | Runs an over | Overs with a four or six | Four in the first six balls, new game | Wickets an over | Best over |
|---|---|---|---|---|---|
| New player | 15.5 | 99% | 99% | 0.49 | 34 |
| Weak hands | 10.8 | 94% | 93% | 0.83 | 30 |
| Regular | 20.1 | 100% | 100% | 0.24 | 36 |
| Strong | 23.6 | 100% | 100% | 0.06 | 36 |
| Random | 2.7 | 44% | 43% | 1.53 | 18 |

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
python3 look/make/figure.py && (cd look/make && python3 street.py) && python3 look/make/small.py && python3 sound/make.py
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
- The batter doesn't run between the wickets. The runs are only counted.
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

Known weak spots: hems of the long shirts bunch up; the far houses are plain; cloth doesn't move by itself; moving in the crease, a second batter, more kinds of shots and the school are not built.
