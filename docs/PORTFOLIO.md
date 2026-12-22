# The seven games being built now

Ads only, fully offline, one at a time in this order. The lists say what each game has to have. They're a floor: add modes, screens and touches that make the game better, and cut anything that doesn't. `EXPERIENCE.md` is the bar.

Slugs have hyphens, package names can't. The working titles aren't store names: choose an original one and check it first.

| # | Slug | Package `com.inkfernstudio.` | Audience |
| --: | --- | --- | --- |
| 1 | `two-player-pack` | `twoplayerpack` | `MIXED_AUDIENCE` |
| 2 | `family-bingo` | `familybingo` | `MIXED_AUDIENCE` |
| 3 | `ludo-snakes` | `ludosnakes` | `MIXED_AUDIENCE` |
| 4 | `glow-colouring` | `glowcolouring` | `CHILD_DIRECTED` |
| 5 | `truck-house-builder` | `truckhousebuilder` | `CHILD_DIRECTED` |
| 6 | `baby-phone-animals` | `babyphoneanimals` | `CHILD_DIRECTED` |
| 7 | `balloon-bubble-pop` | `balloonbubblepop` | `CHILD_DIRECTED` |

The package name can never change after the first upload, so it's worth a last look before then.

## Building them side by side
Each app has its own chat, branch and pull request. To stay out of each other's way:
- Touch only `apps/<slug>/`, `site/privacy/<slug>.html` and, when it can't be avoided, `core/`. Put a change to `core/` in its own small pull request, merge that first, and only add to what is there.
- Before each push, and before merging: `git fetch origin && git merge origin/main`.
- Don't restyle, fix or tidy another app. Don't edit this file from an app's branch.
- Every app has its own look, below. If yours starts to resemble another one, change yours.

| Slug | Its own world |
| --- | --- |
| `two-player-pack` | Painted wooden toys and two birds. Bright, flat, thick lower edges, heavy headlines |
| `family-bingo` | A kitchen table in the evening: an embroidered cloth, printed paper tickets with soft edges, ink that blots when it stamps, lamplight. Marigold, brick, indigo dye, cream |
| `ludo-snakes` | Lacquered wood and folk painting from a hill town: carved pieces with weight, brushed borders, long friendly snakes. Deep teal, vermilion, saffron, ivory |
| `glow-colouring` | Night and light. The page is dark and everything the child touches gives off light. The controls are lanterns, not toolbars |
| `truck-house-builder` | A cardboard and cut-paper model: layers with real shadows, tape, crayon marks, string. Kraft brown with a few strong colours |
| `baby-phone-animals` | Soft clay and felt: huge squashy shapes that dent under a finger. Few colours at a time, no text for the child |
| `balloon-bubble-pop` | Watercolour sky and glassy, see-through bubbles. The light moves from morning to night as they play |

## For all seven
- Rules are immutable, seeded and tested before there is a screen. The same seed and moves give the same game.
- Every move is saved in a versioned `JsonStore`. A game survives being closed.
- Sounds are made in code. Art is drawn in Compose. Nothing is licensed or downloaded.
- No purchases, no rewarded videos, nothing locked behind an ad.
- For children's games also: no way to fail, targets of 56dp or more, links and sharing behind `ParentalGate`, no `AD_ID` permission, and the banner on calm screens only, never beside something a child taps.

## 1. Two-player pack
Tic tac toe, dots and boxes, four in a row and table pong, for two people at one phone or one person against it.
- Tic tac toe on 3x3, 4x4 and 5x5. On 3x3 the hardest level can't be beaten. Dots and boxes from 4x4 to 6x6, with an opponent that understands chains. Four in a row with a searching opponent. Pong with two thumbs at once.
- Three strengths, best of three or five, a mixed tournament across all four games, a record between two named players, replays, table themes.
- What would make it special: a table that turns to face whoever moves next, and an evening's scoreboard worth a photo.

## 2. Family bingo
75-ball bingo, 90-ball tambola (housie), and a caller for paper tickets.
- **No gambling look at all:** no casino pictures, bets, coins, chips, jackpots or payouts. A living-room table.
- 75-ball: line, four corners, X and full house, against one to three phone players or passed around.
- 90-ball: proper 3x9 tickets with 15 numbers, early five, top, middle and bottom line, full house. Popular in India and Nepal.
- Caller: large number, board of called numbers, timer, optional spoken numbers with the phone's own voice, and a check of a claimed ticket.

## 3. Ludo and snakes
- Ludo for two to four, any mix of people and phone players. 52 squares, home lanes, safe stars, captures, bonus rolls, quick moves when only one is possible. House rules can be chosen, and are explained where they're chosen.
- Snakes and ladders for two to four, classic and quick boards, with climbs and slides that are fun to watch.
- Dice are fair and can be checked: show the count of every roll. This is the complaint about every rival.
- One tap to resume a family game.

## 4. Glow colouring
- Glow drawing on a dark page: rainbow brush, mirrored patterns in 2, 4 and 6 parts, sizes, undo and redo, clearing that can be undone.
- At least 16 original pages to colour: animals, vehicles, space, nature. Tap to fill, or a brush.
- A gallery with undo for deleting. Sharing goes through a grown-up.

## 5. Truck and house builder
- Six or more vehicles to put together by dragging, then drive, honk and wash. Houses from foundation to garden, then day and night with lights.
- Pieces click into place generously. A gallery keeps what was built.

## 6. Baby phone and animals
- Big keypad with notes, 12 or more animals drawn and voiced in code, a xylophone, a cheerful pretend call.
- Everything one tap apart with pictures, not words. Parents' settings behind the gate.

## 7. Balloon and bubble pop
- Gentle floating balloons, soap bubbles, letters, numbers and shapes. Many fingers at once.
- Stickers earned by popping. Leaving takes a long press in the corner, so a toddler doesn't leave by accident.
