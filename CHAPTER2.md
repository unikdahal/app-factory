# Chapter 2, "Pencil and ink": review of chapter 1 and the build plan

## Chapter 1, looked at again (pictures at phone size, filmed balls, runs, catches, replays, pages)

What is good and stays: the 25 shots, the running, the light of the street, the replay, the pace of the talks.

| # | What is weak in chapter 1 | What chapter 2 does |
|---|---|---|
| 1 | After a hit the eye looks at empty brown earth. The ball is a dot that gets lost, and a four ends at a wall | A ball with a trail, the eye low behind it, a rope with boards and people who jump up behind it |
| 2 | Twelve matches in one street. Same walls, same friends | Seven grounds: nets, school, hill, river, bakery yard, your street, a garden at night |
| 3 | Five to seven friends in T-shirts, nobody looks like cricket | Whites, helmet, pads, gloves, a red leather ball, a keeper with gloves, an umpire in a hat, nine fielders, caps in the color of each school |
| 4 | Every ball asks the same question: which way, and when. The partner calls the runs | You call: YES, WAIT, NO. Your feet go back after a hit in the ribs and you hold them. You read a shoe, a tree, the wet grass |
| 5 | Nothing on the home page shows who you are in the team | The sheet on the door: your number, in pencil or in ink. It is the progress bar |
| 6 | Scenes: heads cut off at the top, walls out of focus, wide empty floors, ragged collars | Rooms and grounds followed with real light rays. The eye keeps air over the head |
| 7 | "43 km/h" next to a ball that looks fast | The speed of the real pitch |
| 8 | A match ends, a card comes. Nobody remembers an innings | Your score counts from match to match: 0, 0*, 3, 0, 1, then 26* to 50 |

## How the new places are made
1. **Far**: hills, forests, villages. A landscape in Blender with photographed surfaces and real tree models, followed with light rays (Cycles) into one wide picture around the ground.
2. **Near ring**: trees at the rope, pavilion, fence. The same way, in a second ring with holes, so that it moves against the hills when the eye moves.
3. **Ground**: grass from photographs, mown in stripes, worn where people stand, blades that stand up near the eye. Pitch, creases, rope, footmarks.
4. **Rooms** (door, dormitory, corridor, bus, kitchen, bakery yard): modelled, light worked out with rays, one picture for each room and hour.

## Matches: what is new in the hand
| # | Match | Ground | What you do for the first time |
|---|---|---|---|
| 1 | Sixteen names | nets | you bat last of sixteen |
| 2 | The hard ball | school, wet grass | the ball holds in the grass: wait |
| 3 | Zero | school | one ball you can't hit. Out for zero. Then the second innings |
| 4 | Nobody shouted | hill, wind | watch the tree. In the break Omi is run out |
| 5 | The last pair | school, evening | one out ends it. You call every run |
| 6 | It doesn't hurt | river, hard earth | short balls, the shoe, the ribs |
| 7 | Behind the bakery | yard | your feet go back by themselves |
| 8 | Sunday | your street | hold your feet: the step to the ball |
| 9 | One pencil | nets, morning | Omi's ball that comes back in |
| 10 | Yes | hill, dusk | the same run again, and you shout |
| 11 | The machine says well done | garden, night | no arm to read, only the hole |
| 12 | Ink | school, the final | from 26 to your first fifty |

## Order of work
1. New people and the kit. 2. The ground engine (worlds) and the school. 3. Hill, river, garden, yard, rooms. 4. The full script with both friends. 5. Calling, feet, shoe, last pair, fifty. 6. The sheet, the road, the shelf, the diary. 7. Play everything, both ways, look at every scene and match, balance, then build the APK.

## What came out of it (30 December 2026)
All twelve matches, all 57 scenes and 14 talks of the script are in, for both ways (Bablu or Rafi on the bus). Two small things are different from the plan:
- There is no eighth ground: the match on Sunday is played in the old street, as the script wants it.
- The runs in the last pair are called with one button (YES, then BACK while the ball is still on its way), not with three. Three were one too many for a thumb that also bats.

How to see it without a phone: `tools/film.sh out/film.mp4 "take,take"` films scenes and balls with their sound, `tools/pic.sh what=scene line=s6` takes a picture of every line of a scene.
