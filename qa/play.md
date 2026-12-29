# Notes of Play

World reads this before each new item. Newest on top. Per item: done, what World should know, what I need.

## 2. The black frame behind the score

On the bakery push described below, the old cut reached 100% opacity on the first WAIT frame. The scoreboard was above it. I recorded the same 21 frames at 30 Hz before and after. Frame 151 now has the new batter and field in place under an 18% shade. The cut clock is independent of the tint, including in replays. No change to the ground or to the ball.

The new test in tests/test_fit.gd checks the actual shade node for a dot, a run, a wicket and a replay at four frame intervals through 350 ms. All 16 cases failed on the previous code and pass now. Nothing needed from World.

## 1. Tej at his mark

In Zero, It doesn't hurt and Ink, the waiting camera cuts to Tej’s hands and left shoe for just over a second. The two loose ends follow his hands. Speaking moves his head and mouth without pulling a hand away. A return from the keeper finishes before he kneels. The batting camera is back before he runs. The story choices and ball speeds are unchanged.

World can keep using Rig.apply as before. The optional gesture argument defaults to true. The close shot uses the existing shoe with two small procedural cords, and needs no new model. The chapter 2 beats test now checks all three cues, including a return throw, with no added story text. The 720×1600 film was inspected without the coaching hint. A first-time viewer has yet to judge it.

## Starting point at b905b0f

Godot 4.8 stable on Linux x86-64. All 64 tests passed. The two runs of tests/matches.gd each used 600 attempts per profile per match. All win rates below are simulated. The first-time profile and the new player are separate.

### Street before

| Match | Target | First time ever | The same after two defeats | New player | Regular | Strong | Regular, trained |
|---|---|---|---|---|---|---|---|
| The new kid | 8 from 9 | 89% | 93% | 99% | 100% | 100% | 100% |
| Tea with a lot of sugar | 11 from 12 | 88% | 93% | 99% | 100% | 100% | 100% |
| Under Uncle's window | 13 from 15 | 91% | 95% | 99% | 100% | 100% | 100% |
| A piece of a door | 15 from 15 | 62% | 77% | 92% | 100% | 100% | 100% |
| The man at the wall | 17 from 18 | 64% | 82% | 96% | 99% | 100% | 100% |
| White shoes | 18 from 18 | 49% | 68% | 90% | 99% | 100% | 100% |
| Onions | 20 from 18 | 27% | 40% | 72% | 98% | 99% | 98% |
| After the rain | 19 from 18 | 24% | 34% | 66% | 96% | 100% | 97% |
| Don't talk to me | 21 from 18 | 8% | 17% | 43% | 88% | 99% | 92% |
| Like a sparrow | 24 from 21 | 6% | 14% | 39% | 89% | 98% | 95% |
| Eleven letters | 26 from 21 | 1% | 4% | 17% | 69% | 97% | 84% |
| One of us | 30 from 24 | 0% | 1% | 10% | 63% | 96% | 76% |

### School before

| Match | Target | First time ever | The same after two defeats | New player | Regular | Strong | Regular, trained |
|---|---|---|---|---|---|---|---|
| Sixteen names | 10 from 12 | 38% | 54% | 82% | 98% | 99% | 99% |
| The hard ball | 14 from 15 | 14% | 23% | 53% | 93% | 99% | 97% |
| Zero | 14 from 15 | 9% | 16% | 43% | 93% | 99% | 94% |
| Nobody shouted | 16 from 18 | 10% | 19% | 45% | 91% | 98% | 95% |
| The last pair | 12 from 15 | 28% | 46% | 61% | 74% | 84% | 76% |
| It doesn't hurt | 18 from 18 | 7% | 13% | 31% | 91% | 99% | 94% |
| Behind the bakery | 18 from 18 | 12% | 21% | 49% | 93% | 99% | 96% |
| Sunday | 20 from 18 | 3% | 6% | 25% | 88% | 100% | 94% |
| One pencil | 22 from 18 | 0% | 2% | 7% | 65% | 96% | 74% |
| Yes | 24 from 21 | 0% | 1% | 10% | 71% | 95% | 78% |
| The machine says well done | 26 from 21 | 5% | 10% | 45% | 97% | 100% | 98% |
| Ink | 24 from 21 | 0% | 1% | 9% | 66% | 90% | 74% |

I filmed a ball from each of the 24 matches at 720×1600 with a 30 Hz game clock and sampled six pictures per second. Both street weather changes are visible, but most street balls still call for the same response. The opening three are forgiving. The school grounds read differently, especially the machine at night, but matching kits make the repeated players conspicuous. The rise in difficulty at One pencil and the dip at the machine are real in this simulation.

In a separate s6 take the bowler was only about 130 pixels tall while crouching and his speech took his right hand off his shoe. A six in s7 stayed visible. A straight push (seed 2, full centre, 22 dp) showed only the scoreboard and overlays as the next ball began. The full-screen shade reached 1.0 on that very frame, after about 1.78 seconds. No requests for World yet.

## In World's files
Path and reason, before the merge.
