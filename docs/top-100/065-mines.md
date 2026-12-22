# 65. Minesweeper with no guessing and your own boards

Slug: `mines`. Middle group: build only if an earlier app in the same family does well. [Back to the list](README.md)

**In plain words:** The classic puzzle that came with old Windows computers. It is a board of covered squares, and some of them hide mines. You must uncover every safe square without touching a mine.

**What makes it more than basic:** The classic is one mode of six. A career, a daily board and lessons that teach real patterns turn a small time-filler into a game that people keep for years.

**Who uses it and when:** People who remember it from old Windows computers, and puzzle fans who want short games. They play while waiting or on the bus, for two to ten minutes.

**How you play:** You tap a square to open it. If it is safe, it shows a number, which tells you how many of the eight squares around it hold mines. A 1 in a corner with only one covered neighbour means that neighbour is a mine, so you mark it with a flag. You keep reasoning from number to number. You win when every safe square is open, and you lose when you open a mine.

**Example:** Ravi has five minutes on the bus. He opens a 9 by 9 board with 10 mines, finishes in three minutes and tries to beat his time. Most versions sometimes force a blind guess near the end, which feels unfair. Ours never does.

**The main screens:**

1. **Start:** four boards (small, medium, large, your own) with your best time under each.
2. **Your own board:** sliders for width, height and number of mines, and a switch for "no guessing".
3. **Game:** the board, a mine counter and a clock. A tap opens a square, a long press sets a flag, and a button swaps the two. You pinch to zoom on large boards.
4. **Result:** after a loss, the board stays visible. One square glows green to show a safe move that you missed, with a sentence that explains it.

**More in the full version:**

- **Career:** 100 boards that get harder in small steps, with up to three stars for time and for playing without help.
- **Daily board:** one board for everyone each day, a calendar and a world list through Google Play Games.
- **Academy:** 25 short lessons on patterns, such as "1-2-1 along a wall", each with five practice boards.
- **Other shapes:** hexagons, triangles and boards with holes in the middle.
- **Endless mode:** the board scrolls and keeps growing as long as you make no mistake.
- **Analysis:** your game played back move by move, with the places where you hesitated or guessed.
- **Statistics:** times by size, longest series of wins and a heat map of where you lose.
- **Look:** 12 themes, your own colours for the numbers, left-hand mode and large print.

**What the first test version has:** Every board is checked by the app so that logic alone can solve it. You can set your own width, height and number of mines, up to 40 by 60. If you lose, it shows a square that was safe and explains why. It also keeps your times and wins.

**What brings people back:** Beating your own time, and making the board a little harder each week.

**The research:** Game, small build. Score 73 of 100. Evidence A.

**Unmet need:** "there should be a way to create your own boards" (Sep 2026). "it's sporadically showing me ads again even though I've purchased the ad free version" (Aug 2026). The no-guess rival has bugs: the pointer "falls further and further off-centre" (Feb 2025).

**Demand:** Minesweeper - The Clean One took in about 19K new installs in 30 days, out of about 2.3M so far.

**Main rivals:**

- [Minesweeper - The Clean One](https://play.google.com/store/apps/details?id=ee.dustland.android.minesweeper): 1M+ installs, 4.7 stars, 32.7K reviews, updated Jun 2026. [19K new installs in 30 days](https://www.appbrain.com/app/minesweeper-the-clean-one/ee.dustland.android.minesweeper). Copy from 25 Oct.
- [Antimine](https://play.google.com/store/apps/details?id=com.logical.minato): 100K+ installs, 3.9 stars, 1.29K reviews, updated Sep 2024. Copy from 7 Oct.

**How you win:** Custom size and mine count, still with no guessing. After a loss, it shows the safe move you missed.

**How people find it:** "minesweeper no guess", "minesweeper custom".

**How it earns:** Interstitial after every few boards, banner.

**Build:** For the first version: under 2 weeks. A logic solver in the generator is the only hard part. The full version adds about 2 to 4 weeks.

**Risks:** Low.

**First version, in short:** Any size to 40 by 60, no-guess switch, "why it was safe", statistics.

**Why it is number 65:** It was number 2 when quick builds got extra points. As a plain Minesweeper it has little room to grow, and Pocket logic can include it. The leader takes in about 19K installs a month and is well liked.
