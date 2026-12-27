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
