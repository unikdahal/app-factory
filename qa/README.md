# Street chapter QA

Round 1 is in progress. The starting point is `7e9cf79`. Each row in [round-1.csv](round-1.csv) describes one reproducible problem. Counts of bad frames are evidence, not separate issues.

## First checks

- The original game completed the scripted first-choice story path, all 12 matches in 287 balls. The test deliberately loses matches, retries them and collects the conversations.
- The original movement checks found 168 right-handed and 204 left-handed warnings in 64,027 frames per hand. Neither run had a severe finding. The low overall rate still hides visible problems in specific movements.
- The same 89,856 normal and big shots produced 839 boundaries in wrong directions before the change and zero after it. The sweep uses 23 named shots, including three timing offsets. It does not cover block and push. For the separate 600-ball processor comparison, 86 results changed. All 86 used the same input and contact grade as before, had suitability below 0.72 and left the bat more slowly. The new reference is 2137969684.
- The blade check measures the solved bat against the unscaled ball mesh. It samples the three lines, available heights and three contact depths for every shot on each hand. It does not prove contact in every rendered frame. Replay squash, camera scaling and the transition from the ready position require visual review.
- The stance check compares the bat and all 67 bone transforms. The before and after binary records were identical. Scenery can move between images.

## Repeat the measurements

Use Godot 4.8 and a clean game data directory for each run. The first three scripts below check rules, motion and replay audio respectively. The audio probe records the sound family requested by the game. It does not assess speakers or vibration.

```sh
godot --headless --path . --import
godot --headless --path . -s tools/qa_boundaries.gd
godot --headless --path . -s tools/qa_contact.gd
godot --headless --fixed-fps 60 --path . -s tools/qa_replay.gd -- what=each
godot --headless --fixed-fps 60 --path . -s tools/qa_pick_up.gd -- what=each hand=1
godot --headless --fixed-fps 60 --path . -s tools/qa_pick_up.gd -- what=each hand=-1
godot --headless --path . -s tools/qa_touch.gd
godot --headless --path . -s tests/run.gd
godot --headless --fixed-fps 60 --path . -s tests/glitch.gd -- each=all verbose
godot --headless --fixed-fps 60 --path . -s tests/glitch.gd -- each=all hand=-1 verbose
godot --headless --path . -s tools/qa_stance.gd -- what=stance out=out/reference
cmp qa/before/reference_pose.bin out/reference_pose.bin
```

On a graphical display, capture the stance from the bowler, keeper and both sides.

```sh
godot --path . --rendering-method gl_compatibility --audio-driver Dummy --resolution 960x1200 -s tools/qa_stance.gd -- what=stance out=out/stance
SCREEN=360x800 tools/pic.sh what=first out=out/first
SCREEN=360x800 tools/pic.sh what=first mode=2 out=out/easy
```

The test captures and measurements come from this project. No external art or recordings were added. The QA directory stays out of the game import.

## Follow-up checks

The late pick-up change in `b3a5fec` left 125 right-handed and 174 left-handed warnings in 62,583 frames per hand. Neither run had a severe finding. The separate late pick-up probe measures the first 150 ms after contact. It does not cover the transition into running.

The practice feedback fixture freezes play and supplies the same timing message at the same relative location on each display. It tests layout only. The Android emulator screenshots that prompted these checks came from [the QA run](https://github.com/unikdahal/app-factory/actions/runs/52107515636). Use a fresh game data directory for each capture.

```sh
godot --path . --fixed-fps 60 --audio-driver Dummy --resolution 360x800 -s tools/qa_feedback.gd -- what=each out=out/feedback
SCREEN=360x800 tools/pic.sh what=scene kind=0 line=intro,e2_won out=out/intro
```

## Live impact

The static contact probe misses gaps that open while moving into the shot. The live probe records the closest sample within 40 ms either side of the expected impact. It checks the rendered transforms, including squash, of the ball and blade in the first replay angle and live play. A positive distance above 1 mm shows a gap. Zero or negative distance alone cannot prove perfect contact. Misses and leaves do not count as hits. The baseline for this probe and the late back-foot punch pictures is `a149555`.

```sh
godot --headless --fixed-fps 60 --path . -s tools/qa_impact.gd -- what=each hand=1
godot --headless --fixed-fps 60 --path . -s tools/qa_impact.gd -- what=each hand=-1
```

The probe uses the same three variations per shot as the movement test. Each row gives the input offset and the scored timing separately. A new data directory per hand keeps prior saves out of the comparison.

## Follow-up on live contact

With the original timing driver the new pivot leaves zero measured gaps over 1 mm across 144 live hits and 144 first replays. There were six misses among the 150 deliveries. See [before](before/impact.csv) and [after](after/impact.csv). The tool now returns a failure for a missing sample, a different shot or a measured gap above the limit on a hit. The [late shots](after/late-shots.jpg) compare the square drive and upper cut in pairs, first at d7f27b7 and then with the new pivot. The elbow still cuts into the shirt on the square drive.

The original movement test still runs with its full set of inputs. Its synthetic finger starts on the wall clock. During the tutorial, time spent slowing the ball moves the scoring window later. A separate mode uses the ball clock, accounts for calibration, and compensates for the distance the thumb travels before a flick starts. It also accounts for the 2 ms between pressing and releasing a block. In a fresh start with the correction, the first push scored at 0 ms on both hands instead of 112 ms early. The [timing check](after/ball-clock.log) used the four stroke types on d7f27b7 with the updated driver.

```sh
godot --headless --fixed-fps 60 --path . -s tests/glitch.gd -- each=block,push,cover_drive,helicopter hand=1 ball_clock=1 verbose
godot --headless --fixed-fps 60 --path . -s tests/glitch.gd -- each=block,push,cover_drive,helicopter hand=-1 ball_clock=1 verbose
```

The regular full sweeps had 129 right-handed and 170 left-handed warnings in 62,583 pictures per hand, with zero severe findings. Both are below 0.5 in 100 pictures. The [right](after/right.log) and [left](after/left.log) summaries include the worst observation for each group of warnings.

The simulated win rates for match one and match two stayed at 89% and 88% for the first-time profile. See [before](before/matches.log) and [after](after/matches.log) for all 12 matches and six profiles, 600 attempts each. Match five fell from 72% to 64% for this profile. These are rule simulations and cannot measure enjoyment.

One possible spacing issue for the writer is “Yes. Well. ...Yes.” in e9, line 2369 of content/street.json. The story file is untouched.

## Practice a ball from the last over

Finish a regular six-ball practice over. Tap any delivery on the new scorecard to see the shot, outcome, direction and timing. The field diagram marks boundaries on the ring and scales the other shots relative to the longest hit in the over. A miss or leave has no line. The marker and coloured bands use the same timing window as the strike.

Choose **Try this ball 3 times**. The game reuses that delivery and its ground settings, calculates the result from each fresh input and then offers a new over. The three attempts do not award drill points or replace a best score. The snapshots stay in memory for practice only. See the [selection](after/practice-review.png) and [three tries](after/three-tries.png).

The end-to-end check plays six deliveries, selects the second and checks all three new trajectories against the saved delivery before each strike. It also checks the best score and return to a fresh over. Use a fresh game data folder.

```sh
godot --headless --fixed-fps 60 --path . -s tools/qa_review.gd -- what=each hand=-1
godot --headless --fixed-fps 60 --path . -s tools/qa_review.gd -- what=each hand=1 mode=2
```

The dropped-frame test on 0c21bbb found that a pivot could take the bat beyond the reach of the lower hand. Each proposed clearance angle now has to keep both wrists in reach. The 150-input local hitch run after this change measured a maximum gap of 40 mm. Different runs generate different deliveries. The previous impact CSV files describe the original timing sweep. A second sweep with ball_clock=1 exposed a 12.07 mm late back-foot punch gap on 0c21bbb, so the overall contact issue remains under review.

## Stroke and running checks

The 25 actions use the existing solved movements in `look/library/shots.res`. Original motion adjustments are in `look/strokes.gd`, `look/cover.gd` and `look/running.gd`. The jersey and felt details are procedural. No third-party player meshes, animations or footage were added.

- Run `godot --headless --path . --fixed-fps 60 -s tools/qa_contact.gd -- wide` to check 11,016 blade placements. This adds intermediate lines and heights 5 cm above and below each source height.
- Run `godot --headless --path . -s tests/run.gd` to check the endpoint of each blade, bat weight, missed shots, launch foot and handover to the crease animation.
- Run `godot --headless --path . --fixed-fps 60 -s tests/glitch.gd -- each=all verbose` and repeat with `hand=-1`. Inspect the individual findings as well as the rate.
- Compare the launch on the same ball in [the drive](after/drive.jpg) and [the first strides](after/drive-run.jpg). These use a close review camera. Run timing and scoring still come from the match.
- Run `godot --headless --path . --fixed-fps 60 -s tests/stroke_rig.gd` for a controlled view of all 25 actions. It checks three variations per hand for 68 frames each with the same collision and joint thresholds as the full match test. It excludes the switch from the ready position, calls, running and camera cuts.

For the recovery after a pull, run `godot --headless --path . --fixed-fps 60 -s tests/glitch.gd -- each=pull ball_clock=1 verbose`. The first practice deliveries otherwise include tutorial time, which changes the contact and can send the batter into a run. The ball clock recreates the three timings of balls 37 through 39 of the full sweep. The workshop script `look/make/bow.gd` now previews the shaped stroke at all library lines before trying recovery paths.

### Fielding and practice review

- Run `godot --headless --fixed-fps 60 -s tests/field_contact.gd` to check actual mesh size and both hands across 18 trajectories. The 54 checks include the first touch of nine spills per side as well as pickups, completed catches and the keeper. A hand measurement uses the same point between the solved wrists as the displayed ball. It does not assert that every finger touches the felt.
- Run `godot --headless --fixed-fps 60 -s tools/qa_review.gd -- what=each` to select, watch, return, retry and start a fresh over. The replay remembers the contact point, original path, player movement, timing adjustments and fielding events for the current practice over only.
- On a phone, check distant ball visibility against pale walls and dark roofs. The physical radius is 36 mm in all views. The timing guide and the dot on the field map are separate from the ball.

### Changing shots and setting off

- Run `godot --headless --fixed-fps 60 -s tests/glitch.gd -- each=reverse_sweep ball_clock=1 verbose` for three flick timings and repeat with `hand=-1`. Check the stride from a glance with `each=glance` and the full sweep too. The first three tutorial balls use a different clock.
- Run `godot --headless --fixed-fps 60 -s tools/qa_contact.gd -- wide` with the actual 36 mm ball radius. Pay attention to the lowest slog sweep. This checks the final blade against the ball in isolated poses. The live sweep checks motion through a late change of stroke.
- The grip, first step and reach changes are procedural. They use the existing shot library and introduce no new assets.

### Following a catch and recovery

- Run `godot --headless --fixed-fps 60 -s tests/field_contact.gd -- wide`. The first pass checks the actual hands on 54 contacts including fielders, the bowler and the keeper. The extra sweep uses a 360 by 800 camera, 500 seeds per hand and only trajectories with a receiver. It tests the final 0.4 seconds before the first touch through pickup. It also holds the pickup target for half a second to check the return pan.
- Watch seeds 7 and 209 from this test at 30 Hz. Check that the ball reaches the hands, changes direction, bounces and stays visible until pickup. The first displayed frame across a spill samples the hand contact. Any fractional frame is recovered on the outgoing path before the next event. A hitch over 50 ms past contact is too late to resample. The match clock, scoring, path and run calls stay on their original times.
- The camera sweep checks the projected centre of the ball. Check separately for a player, building or control covering that point on screen.
