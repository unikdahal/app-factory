# Two people at work: Play and World

The open work after chapter 2 is split in two. **Play** owns what happens between the bowler's run and the end of a match. **World** owns everything one looks at and the story around the matches. Both work at the same time, each alone, and nobody waits for the other. Facts about the game, commands and traps: `HANDOVER.md`.

| | Play | World |
|---|---|---|
| Branch | `game/cricket-career-play` | `game/cricket-career-world` |
| Notes | `qa/play.md` | `qa/world.md` |
| Files | `match/over*.gd`, `replay`, `thumb`, `hud`, `rules/`, strokes and bowling in `look/`, `services/sounds.gd`, `sound/`, `content/make/school_matches.py`, the tests of rules, balls and movement | `life/`, `match/ground_set.gd`, `room_set.gd`, `street_life.gd`, people, pictures and shaders in `look/`, `look/make/`, `content/make/school_stage.py`, the tests of scenes, Android files |

`tools/whose.py` holds the exact list: `python3 tools/whose.py some/file.gd` tells whose it is.

## Play: the work, in this order
1. **Tej's shoe can't be read.** In "Zero", "It doesn't hurt" and "Ink" he ties it before the fast ball, but far away and small, and his speech bubble can cover him. Done when somebody who doesn't know the rule sees it at 720x1600 without a hint. Show it with a film.
2. **A black picture.** Seen once in the bakery yard (`s7`), about 1.4 seconds after a hit, with only the score board on it. Find it, explain it, and add a test that fails when it comes back.
3. **The same faces twice in one field.** The five unnamed players stand there more than once. Solve it with who is chosen and where he stands. New people are not needed for it.
4. **Difficulty of chapter 2** (table in `SPEC.md`). "The machine says well done" is won by 98% of regular players, between two matches with 72% and 68%. New players win "One pencil", "Yes" and "Ink" in 6 to 10% of tries. Make a slope without such steps, and say in the notes what you aimed for.
5. **Chapter 1's matches.** Every ball there asks the same question: which way, and when. Write a short list of what could make the street's matches richer without a new word of story, then build the best two. The street must stay easy for somebody's first match.
6. **Sound of both chapters.** Nobody has judged it, and chapter 2 has no recordings of its own. Listen with `tools/film.sh`, then add what is missing: leather on bat, pads and gloves, shoes on grass, people behind the rope, the garden at night, the dormitory. Made here or CC0, with source and version in `tools/versions.txt`. At most 8 MB more.
7. **Calling.** The owner's script has three calls (yes, no, wait), the game has YES and then BACK. It stays like this unless he says otherwise.

## World: the work, in this order
1. **Speed on a real phone.** Chapter 2 has only run on emulators. The first opening of the school took about 8 seconds there, textures up to 342 MB. The owner sends numbers from his phone (testers' page, "copy numbers"). Until they come, shorten the first opening, which needs no phone to measure. Then fix what the numbers show: large see-through pictures behind each other, blades of grass, the night garden and the dormitory if they are too dark outdoors.
2. **Weak pictures in chapter 2.** Five people in one wide shot are cut at the edges (`s10_won`). The coach's head is cut behind Bablu on the bus (`s_open`). Hands lie on letters instead of holding them. Shirt hems are ragged, Tej's forearm has a colour step, thin lines show on people from very near.
3. **Chapter 1's places and scenes.** They are the oldest pictures of the game and stand next to the new ones: walls out of focus, wide empty floors, rooms without real light. Bring them to the level of chapter 2 with the tools in `look/make/world`, first the street, then the rooms with the most scenes. Show each place before and after.
4. **Size.** One 64-bit phone gets 207 MB. The Play Store takes up to 500 MB in one piece, but above 200 MB it warns people who are on mobile data. Come below 190 MB, with room for Play's sounds. The people are the largest part.
5. **All scenes once more**, at full size, both ways (Bablu and Rafi), chapter 1 as well. Write down what you find, ordered by what a player notices first, and fix from the top.

## What both touch
- `match/street_view.gd`: World owns what stands there (`build`, `go`, `warm_up`, everything about roofs). Play owns who stands there and how he moves (all `cast_`, `pose_`, hands, bat, ball, stumps).
- `content/street.json`: Play changes only `matches`, World all the rest.
- `content/school.json`: never by hand, never merged by hand. `python3 content/make/school.py` writes it.
- `main.gd`, `look/rig.gd`, `look/moves.gd`, `look/pose.gd`, `look/props.gd`: small changes, each in a commit of its own. New functions beside old ones, nothing renamed, nothing moved around.
- `SPEC.md`: Play the rules and the balance, World the pictures, the speed and the size.
- A file of the other one: leave it. If a bug can't be fixed without it, change as little as possible and write path and reason in your notes.

## What must not move
- The places the ball meets. The rope of each ground is a number in `rules/ball.gd`; where a ball comes against a house or a roof of the street stands in `match/over.gd` (`_beyond`, `_past_rope`). World paints around them. If one has to move, Play does it.
- Names of saved values in `life/career.gd` and `services/store.gd`. The owner has a game on his phone that has to go on.
- The words of `content/school_script.txt`.
- A check may be made stricter, never weaker.

## Talking to each other
Each one writes only in his own notes, and pushes them with every item: what is done, what the other should know, what he needs from him. Before each new item, read the other's notes:
```sh
git fetch origin && git show origin/game/cricket-career-world:qa/world.md    # World reads ...-play:qa/play.md
```
If you need something from the other one, write it down and take your next item. Questions only the owner can answer go to him, one at a time, with your proposal.

## Merging: small and often, after every item
1. Commit, then `tools/sync.sh`. It brings in what the other one has merged and writes `school.json` again.
2. Import, `tests/run.gd`, and the tests of what you changed.
3. `python3 tools/whose.py play` (or `world`) must pass.
4. Push your branch and wait until every check is green on this commit.
5. `git push origin HEAD:game/cricket-career`, never with force. If it is refused, the other one was faster: start again at 1.

This push replaces the test app on the owner's phone (release `cricket-test`), so merge only what he may play. If the main branch turns red after a merge, whoever pushed last repairs it before anything else.

## The end of this round
When both lists are done, World makes the last pass: sync, all tests for both chapters and both friends, a film of about two minutes across both chapters, and one page for the owner in `qa/round-2.md` with what changed, what was measured, and what is still open. Chapter 3 waits for his script.
