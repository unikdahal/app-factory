# Handover: cricket career game, after chapter 2

"My Cricket Career: Story Game" is an offline Android game in Godot 4.8 (GDScript, `gl_compatibility`, portrait phone). Claude built chapter 2 on top of Astra's commit `e6bac7d`. This page holds the facts. Who does what now stands in `WORK.md`.

## Where the work is
- Repo: `github.com/unikdahal/app-factory` (public). The game's main branch is `game/cricket-career`. Chapter 2 is merged there.
- Do not merge the game into the repo's `main`. That branch holds the Kotlin apps and shares no history with the game.
- The checks run on every branch whose name begins with `game/cricket-career`.
- `game/cricket-career-chapter2` still exists and holds the same work.

## Read first, in this order
1. `CHAPTER2.md`: review of chapter 1, plan of chapter 2, what differs from the plan.
2. `SPEC.md`, last section: rules, balance table, app size, what the emulator taught.
3. `qa/README.md`: Astra's own measurements.
4. `look/make/PHOTOS.md` and `look/make/people/README.md`: where every surface and person comes from.

## What the owner wants
- Amazing, realistic gameplay and graphics come first. The story follows the player's career and never gets sidetracked.
- Batting only. The player never bowls.
- Chapter 2 has to be clearly better than chapter 1, and he asked for chapter 1 to be reviewed as well.
- Offline, no accounts, no server, no analytics. No permission except vibration. A new library needs his yes.
- Every asset is made here or CC0/OFL, with source and version written down.
- Signing, store forms, payments and releases are his.
- Never weaken a check to get green, never merge red, never force-push.

## What chapter 2 contains
- 12 matches, 57 scenes and 14 talks from the owner's script (`content/school_script.txt`), playable with Bablu or Rafi, depending on who got on the bus in chapter 1.
- Grounds: school, Hill School, River School, bakery yard, Neel's garden at night, and the old street for the match on Sunday. Rooms: dormitory, corridor, kitchen, bus, the green door.
- New people: Omi, Tej, Auntie Kanta, a baker, the man in gray, five unnamed players. Whites, helmet, pads, gloves, caps, leather ball.
- New rules in `rules/ball.gd`: feet that go back from short balls, holding them with a resting thumb, calling runs yourself, Tej's shoe before the fast ball, dew, wind, one wicket left, an innings that goes on from 26 to 50.
- Letters and phone calls cut to the person who writes or answers.

## Where things are
| Part | Files |
|---|---|
| Chapters, marks, stars, what opens when | `life/career.gd` (`BOOKS`) |
| Script to data | `python3 content/make/school.py` writes `content/school.json`. Who stands where, which close-up: `content/make/school_stage.py`. All match numbers: `content/make/school_matches.py`. Never edit this JSON by hand |
| Chapter 1's data | `content/street.json`, edited by hand. Its old script `street.py` stops when it is run, because it would throw away later scenes and choices |
| Scenes, camera, poses with things in the hand | `life/stage.gd`, `life/story.gd`, `life/insert.gd` |
| Match, camera after the hit, running | `match/over.gd`, `match/street_view.gd`, `match/hud.gd` |
| Grounds and rooms in the game | `match/ground_set.gd`, `match/room_set.gd`, shaders `around`, `turf`, `blades`, `water`, `room`, `kit` |
| Grounds and rooms, how they are rendered | `look/make/world/` (Blender as a Python library) |

## Commands
```sh
godot --headless --path . --import                       # after every new file or class
godot --headless --path . -s tests/run.gd                # 64 rule tests
godot --headless --path . -s tests/matches.gd -- chapter=2 [only=s9,s10 times=300 ease=0.9]
godot --headless --fixed-fps 30 --path . -s tests/story.gd -- what=life option=0 chapter=2 [rafi] [rough]
godot --headless --fixed-fps 30 --path . -s tests/sight.gd -- what=life chapter=2 [rafi] [only=s6,t2_4]
godot --headless --fixed-fps 30 --path . -s tests/acting.gd -- chapter=2 [only=s6]
godot --headless --fixed-fps 30 --path . -s tests/beats.gd -- chapter=2
FIXED=1 SCREEN=720x1600 tools/pic.sh out=out/a what=scene school=12 line=s6 only=0,3 kind=1 [mate=rafi]
FIXED=1 SCREEN=720x1600 tools/pic.sh out=out/b what=match school=5 id=s6 times=-97,0.3,1.2 angle=30 size=120
SCREEN=720x1600 tools/film.sh out/film.mp4 "s2:5:0/3/0.5:15:200:-1.3:4.0,t2_10/1/2.4"
```
- `school=N` means N matches of chapter 2 are won. Times count from the hit; -97 is while he waits.
- In a film, `scene/line/seconds` is a scene and `match:seed:kind/length/line:angle:size:from:to[:yes][:held][:shoe]` is a ball.
- A full run of the build machine takes about 30 minutes.

## Builds for his phone
- Every push to `game/cricket-career` that builds replaces the download in the release `cricket-test`, even while the other checks still run or fail. It installs over the game he already has. So push there only what he may play.
- `game/cricket-career-chapter2` builds a separate app, "Cricket Chapter 2" (release `cricket-chapter2-test`), which offers to jump to chapter 2 at the first start.
- In any test build, five taps on the version in the settings open the testers' page, which starts chapter 2 with either friend.

## Traps that cost time
- **Android showed the wide pictures black.** A texture array wider than 2048 fails on the emulator. `pack.py` cuts pieces of 2048. `services/tour.gd` opens every ground and room on the emulator and `tools/walk.sh` fails if a ground is dark. Add every new place to its list.
- **The renders are not in the repo.** Working files (about 1.2 GB) and the photo library (14 GB, pinned in `tools/versions.txt`) lived on Claude's machine. The scripts in `look/make/world` read `PHOTO_SRC` and `WORLD_WORK`. Scripts in `look/make/people` and `look/make/treework` still have paths under `/home/claude` written into them.
- A full ring or far picture took 4 to 18 minutes on two cores, a room up to 20. With 8 GB of memory, render one piece per process, as `big.sh` does.
- **`ring_river.webp` was changed by hand** after rendering: the reeds between 50 and 104 degrees were removed so that one sees the water. A new render brings them back.
- **People were repaired after their export.** If you rebuild one, run `tuck.gd`/`tuck.py` (skin under the collar) and `fillskin.py` (skin under the jaw) again, and keep cloth normals at 640 pixels. Their Blender exports (`*.man`, 31 MB for the ten new people) are not in the repo. Claude still has them for a few weeks: ask the owner if you need them.
- The tests must set their chapter after `main.tscn` is loaded, because the game reads its save there.
- The last scene of a chapter turns the page to the next one. A test that walks through all scenes has to turn it back.
- The balance numbers come from simulated players, not from people.

## Checked
- Rule tests, story in all three ways for each chapter, faces visible, people moving while they speak, calls in matches: green on the build machine, on x86 and ARM.
- The boundary, contact and touch tools of round 1 and the glitch test for both hands give clean results on the merged code (0 wrong-side boundaries, 0 gaps over 1 mm, 0 bad glitches).
- The street plays exactly as before: 1,600 balls, same results with old and new rules.

## Not tested
- **Chapter 2 has never run on a real phone.** Speed, heat, memory and loading times are unknown. On the emulator the first opening of the school took about 8 seconds, other places 1 to 5, and textures took up to 342 MB.
- Whether YES and BACK are easy to reach, and whether the night garden and the dormitory are bright enough outdoors.
- Nobody has judged the sound of chapter 2. It has no new recordings; it uses the sounds and music of chapter 1.
