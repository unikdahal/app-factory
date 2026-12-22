# 2 Player Games

Status: full build, played on an emulator, waiting for a real phone

## The one job
Two people with one phone can start a proper game in one tap, without a video, a wait or a menu in the way.

## Who searches for it, and the exact words
"2 player games offline", "tic tac toe 2 player", "dots and boxes", "four in a row". Seen in web results on 22 Dec 2026; no Play search was possible from the build machine.

## Why this and not the top result
- 2 Player games: the Challenge (JindoBlu) and Tic Tac Toe 2 Player (Onetap Global, listed at 100M+ installs in one overview) are the large ones.
- A review of a similar iPhone app, Tic Tac Toe: 2 Player XO, complains that an ad appears before a game can be chosen. Here an ad can only follow a finished match, and never comes between the rounds of one.
- Those packs offer many thin games. This one has four with real opponents, matches, an evening of all four, puzzles, replays and a character of its own.

## Different from my other apps
The only one made for two people facing each other over one phone.

## Audience
- Audience: mixed. Families play it together, and it has birds and bright colours, so children are in the audience. `MIXED_AUDIENCE` in `AdConfig`.

## The whole experience
- First minute: a birth date question once, then four painted tiles. One tap and the board is there. Whoever's turn it is lights up.
- First week: best of three and five, larger boards, three rivals (Easy, Medium, Hard), Play all 4, one after the other.
- Third month: 60 puzzles, 13 badges, a record between two named people, replays of the last 60 games.
- The one thing people will show a friend: the bird on the far side is turned round to face the other player, and both birds react to every result.

## Look and sound
- Two original birds, a red one with a spiky crest and a blue one with a long curl (EMBER and INDIGO in the code). They blink, think, cheer and sulk. Marks double the colours everywhere: red is a cross, blue a ring.
- Everything you can press is a painted wooden block with a thicker lower edge. It goes down under the finger.
- Four tables, each with a day and a night version: Yellow, Green, Blue, Pink. Heavy tight headlines in the phone's own typeface.
- Motion explains: stones fall and bounce, lines grow, crosses are drawn stroke by stroke, the background leans to the colour of whoever moves.
- Sound is a few decaying bell tones worked out in code. It mixes with the user's own music.
- All art, sound and code is original to this project. No fonts, pictures or recordings from elsewhere.

## Screens
1. Home: the birds and their score, who plays, four games, play all 4, puzzles
2. Set-up of a game: board, match length, players, strength, pong table
3. The board, for each of the three turn games
4. Ping pong
5. Result
6. Play all 4
7. Puzzles, and a puzzle
8. Scores, badges and recent games
9. Watch again
10. How to play, with boards that play by themselves
11. Settings

## Rules (each is a unit test)
- Tic tac toe: three in a row on 3x3, four on 4x4 (10 lines) and 5x5 (28 lines). A full board without a line is a draw.
- Dots and boxes: 4x4 to 6x6 boxes. Closing a box keeps the turn, and one line can close two. All boxes are always shared out. A finger picks the closest free line.
- Four in a row: 7x6 (69 lines of four) and 8x7 (107). A full column refuses a stone.
- Pong: to 5, 7 or 11. The serve goes to whoever lost the last point. Each hit is faster, up to a limit. The edge of the bat gives an angle. The ball can't skip through a bat after a pause and can't stall between walls. Pegs bounce it.
- Rivals see only what a person sees, and the same seed gives the same move. Hard can't be beaten on 3x3: the test tries every possible game. Hard wins more than Medium at four in a row and at dots. Hard hands back two boxes to keep control of long chains, and solves the last 14 lines exactly.
- A match ends with more than half the rounds. Draws are played again, at most two extra rounds. The other seat starts the next round.
- Take back: one move between people. Against the phone, both moves, so it's the person's turn again. Never after the end.
- Play all 4: four single games, two points for a win, one each for a draw.
- Puzzles: 60, made from seeds. Exactly one first stone wins in two, and none wins at once.
- Each game keeps its own table, once for two people and once against the phone, so nothing is lost by switching.

## Data
- Stored on the phone only, as version 1 of one JSON file, after every move and every pong point. No account. No network calls except ads and consent.
- Permissions: none

## Ads
- Banner on home, scores, puzzles and evening. Never on a page with a board in play.
- Full-screen ad only after a finished match, when the player has read the result and pressed on. Never on launch, exit or back, and never between rounds.

## Decisions
- Name: "2 Player Games", with "2 Player Games: Four Classics" in the store. The owner wants basic names and descriptions, so that anyone can tell what a game is. The words are common in this category, so search Play for the exact title once more before the first upload.
- Plain words everywhere: Red and Blue, Easy, Medium and Hard, Undo, Settings. The birds have no names in the app.
- Board games start at once and pong waits for a tap, because pong needs hands in place.
- No online play and no locked looks. The four looks are open from the start.
- Closing the app in the middle of a pong rally keeps the score, not the ball.
