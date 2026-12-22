# Family Bingo

Status: built and playing through in CI. Waiting for the owner's support email, website, AdMob IDs and testers.

## The one job
A family can start a game of bingo or tambola in one tap, or have the phone call numbers for paper tickets, without a casino on the screen.

## Who searches for it, and the exact words
"tambola number caller", "housie game offline", "bingo caller for family". Searched on the web on 22 Dec 2026; Play itself couldn't be opened from the build machine, so the owner should look at these three on a phone. What came up:
- *Tambola Number Caller (Housie)* by Tech Waria: calls 1 to 90 with a voice, a grid and a history. AppGoblin, a third-party tracker, estimates about 573,000 installs and lists an update on 13 Oct 2026.
- *Tambola Housie with Caller* by YBS Puzzle Games: tickets on the phone, about 230,000 installs by the same tracker.
- Big online bingo games with treasure, power-ups and purchases.

## Why this and not the top result
The callers only call. None of the listings we read also plays, prints and checks a ticket. A buyer of one paid caller on the App Store missed two things: how many numbers are out, and the number before this one. Ours shows both all the time. The online games look like casinos; ours looks like a kitchen table.

## Different from my other apps
The only app about numbers called to a group, on paper or on the phone, and the only one that prints.

## The name
The owner asked for very plain names, so that anyone can tell what each thing is. The app is Family Bingo, and every button says what it does: Play tambola, Call numbers, Print tickets. Other apps use similar plain words (*Bingo Family* is one), so the store title adds "& Tambola Caller". The owner should look the title up on Play before the first upload.

## The whole experience
- First minute: one tap on Play tambola deals a ticket. The first numbers are on it, and the game waits: "47 is on your ticket. Tap it." The first game of each kind is the same for everyone, which How to play says openly.
- First week: 5 by 5 bingo, more tickets at once, quicker phone players, passing the phone, a printed evening with the caller.
- Third month: 14 patterns to make, today's game with the same tickets for everybody, new stamps, inks and cloths that open by playing, and a cloth that grows by one motif for every game.
- The one thing people will show a friend: the cloth. No two games leave the same motif.

## Look and sound
**World:** a kitchen table in the evening. A dyed twill cloth under one lamp, embroidered borders, printed tickets torn along the holes, ink that blots, marigolds for prizes and a teacup for every person.

| | Day | Night |
| --- | --- | --- |
| Cloth | `#2A3674` indigo, lamplight `#3C4C96`, corners `#161D47` | The same, turned down |
| Thread | cream `#F8EDD3`, marigold `#F5AF35`, brick `#EB7355` | A little softer |
| Paper | `#FDF5E1`, shade `#F0DEB6` | `#E9DCBD` |
| Print | `#272050` | The same |
| Ink | brick `#CF452B`, or indigo, marigold, leaf, plum | The same |

- **Type:** the phone's bold serif for everything printed, plain sans for what the app says, and our own cross-stitch alphabet for titles. No font file.
- **Shapes:** paper with small bites down the short sides; cloth patches with a running stitch for buttons; turned wooden counters for numbers. The counters have a plain painted ring. An earlier version with marks on the rim looked like casino chips and was thrown out.
- **Motion:** a counter rolls out of the bag and the ones before it move along. A stamp lands, spreads and leaves a few drops. A cup steams when its owner needs one more number. Petals fall when you win. The needle sews the new motif in front of you.
- **Sound:** made in code: a thumb on paper, wood on wood, a finger piano for a prize. If the person's own music is on, the table stays quiet unless they choose otherwise.
- All art is drawn in Compose for this app. Nothing is licensed or downloaded.

## Screens
1. Home: Play tambola, Play bingo, Call numbers, Pass the phone, Today's game, My tickets, Print tickets, Past games, Patterns, How to play, Settings
2. The game, with a board of all numbers
3. The end of a game
4. Options before a game
5. Pass the phone: names, the table between turns, handing over, one person's turn
6. Caller: set-up and calling
7. Check a ticket
8. My tickets: set-up and stamping
9. Print tickets
10. Past games
11. Patterns
12. How to play
13. Settings

## Rules (each is a unit test)
- A tambola ticket has 3 rows of 5 numbers in 9 columns. Every column has 1 to 3, ascending: 1–9, 10–19, … 80–90.
- Six tickets of one sheet hold every number from 1 to 90 once.
- A bingo card has 5 numbers from each of 1–15, 16–30, 31–45, 46–60 and 61–75, with a free middle.
- A code such as `K7MQ2-3` always gives the same ticket. It has no vowels and no letters that look like digits, and can be typed with or without the dash. A wrong code gives no ticket.
- The generator is pinned by a test, because printed tickets have to stay readable in later versions.
- Only a called number takes ink. A prize needs ink, not only luck.
- Prizes: any line (12 ways), four corners, X, 12 more shapes, full card. Early five, three lines, four corners (the outer numbers of the top and bottom rows), breakfast, lunch and dinner (three columns each), full house.
- Calls on the same number share a prize. One number later is too late.
- Phone players never call early. Slow ones are up to 3 numbers late, normal ones up to 1, quick ones never.
- Passing the phone: 5 numbers at a time. The earliest call wins, whoever held the phone first. A prize noticed late counts from this handful.
- The caller never repeats a number. Taking one back and drawing again gives the same number.
- Checking says which numbers are missing, or on which call the ticket was complete.
- A finished game is sewn on once. A motif is the same from every side, and never bare.
- The same day gives everyone the same table. The two games take turns.
- Everything saved comes back whole. A broken file starts clean and is kept aside.

## Data
- Stored on the phone only: `evening.json` with the games, names, winners, past games and settings. No account. No network calls except ads and consent.
- Audience: mixed, because grandparents, parents and children play it together. The birth date question comes first, and children get child ads.
- Permissions: none

The manifest asks to see the phone's speech engine with `<queries>`. That is not a permission.

## Ads
- Banner only on Home, Past games, Patterns and How to play. Never in a game, at the caller or next to a ticket.
- Full-screen ad only after a finished game, when the person has read the result and taps Play again or Home. The shared code spaces them out.

## Decisions
- **No gambling look.** No money, points, chips, wheels, spinning or streaks. A prize is a marigold.
- **No undo in a game against the phone**, because a stamp there can't be wrong. My tickets and the caller do have undo.
- **Nine columns on a narrow phone** make squares about 43dp wide and 48dp or more tall. Making them 48dp wide would need sideways scrolling, which is worse for spotting a number.
- **Voice in 17 languages** if the phone has them. Rhymes and "2 and 2" are only in English; other voices just say the number.
- **Left out:** playing between two phones (needs a network), pictures of people, a second full house.
- **Not tested on a real phone:** sound, speech, vibration, printing, real ads, and how smooth it feels.
