# Seedhush Mancala
Status: redesigned table, offline emulator walkthrough and store captures included. Physical device and publishing checks remain.

One tap starts an offline seed game against the phone or a second person. Design 002 supplies “mancala offline” and “mancala 2 player”, and the rival snapshots Mancala (5M+, Aug 2026) and Mancala Online (1M+, Dec 2026). Keep results readable before any ad. The focus here is sowing and replay.

## Screens
Start with rule, opponent, strength and continuation controls. Rules shows three animated plays. Game has two rows, counted stores, adjustable drop speed, hints and a thinking indicator. Result holds the score until Next game. Replay steps through the saved moves.
Full edition adds an illustrated route through eight fictional countries, eight playable rule pages, 200 tactical positions, a two-move coach, knockout cup, materials and sound selection, and a profile with wins, levels and achievements. Fictional geography keeps real locations out of public content.

## Rule examples
- Each row runs toward its own store. Six pits of four give 48 seeds. Pick only nonempty pits on your side. Reject missing, huge and opposing indices. Sowing from the first pit puts a fifth seed in each of the next four.
- Kalah skips the opposing store. Opening pit 3 ends in the store for another turn. Finishing in an empty home pit facing four takes five. An empty side ends play, with remaining seeds swept home.
- Oware skips both stores and the origin on every lap. A landing on the opponent making two or three captures it and preceding consecutive groups of two or three. Taking the entire row forfeits that capture. Feed a bare row if possible, otherwise collect remaining home seeds. A majority (25 of 48) or 24 each ends play. To resolve cycling, settle rows after 80 scoreless turns.
- Replay from the same start and moves reproduces the ending. Phone play is seeded, using random, occasional greedy, greedy, three-ply and five-ply decisions with a work budget. Hints use the strongest level. No hidden information. Scores 25–23 give the first player a win. Count one win only for a completed single-player victory at its variant and strength.
- Saved moves and the back stack live in version 1 private JSON, no account or permissions. Only the shared ad and consent services use network access. Start banner only. Next game after a result is the only interstitial opportunity.
- Traditional game rules with explicit house choices, original code, board art, graphics, instructions and audio made for this project for commercial use. No online play, payments or external assets.

## Extended play
- Short and Deep Kalah use 3 and 6 seeds (36 and 72 total). Lone Capture takes one even opposite zero. Single Oware takes just the last three from a trailing pair of two and three.
- Pallanguzhi is a single harvest round with seven pits of five. Skip stores, relay from the next pit and take beyond an empty one. A gap before six earns six. Congkak uses seven pits of seven and alternating turns. Relay from a multiple landing, otherwise apply Kalah captures and bonus turns. Pit 1 opens with a bonus. End relays at the first hand boundary after 512 drops to prevent loops. All rules use the 80 quiet turn settlement.
- The 200 Kalah problems use seed 722 and have exactly one move earning the target (at least two seeds). More choices, longer hands and close alternatives increase rank. The coach compares each legal choice through one reply and shows the largest two lost margins (equal best gives zero).
- Eight phone rivals play for seven bracket slots with a preliminary match. Seven become three, then one. Phone-only matches cap search at three plies and seed a tied match to the first seat. Human ties replay. Winning the final earns one cup and winning a route match earns its stamp.
- Every ten points grants a level. A solo win gives two and each distinct puzzle one, so ten puzzles give level two. Five or eight seeds in one move and an extra turn unlock badges. Win data is keyed by rule and phone level. Notes trim whitespace and go newest first.
- Board and piece combinations use original vector drawing and three synthesized decaying tones. All map nations and opponents are invented.

## Table redesign
Use malachite felt, a warm linen background, honey highlights, a high-contrast serif wordmark and sans numerals. Carved bowls have deep contact shadows and elliptical seeds with a highlight and a cast shadow. Lift, travel and settle show the sowing direction. Slow, measured, quick and instant settings plus Skip let the player set the pace. Original drop sounds are opt-in on new installs. No new permission. Keep the board level in play for accurate touches. Route, Cup, Tactics and the rule book live in Explore. A raised play marker and text identify the active row. Debug IDs end in .debug.v2 for side-by-side comparisons.
A live local game can undo one move. A solo undo returns to the last human decision, including all automatic replies. Example, open from pit 1, let the phone sow twice, undo to the initial 48 seeds. Empty or completed histories stay unchanged. Earned achievements remain in the profile.
The score trays show up to twenty decorative seeds. The number always gives the exact store value. A short prompt explains the active rule or another turn. The general audience is independent strategy players.

The workshop repeats the chosen material and pieces on the preview table. A check accompanies the selected label so colour is optional.

## Store facts
- Permissions: none
- The shaded launcher, store icon and feature art are original SVG illustrations for the project, available for commercial use. Feature lettering uses DejaVu fonts under the DejaVu font licence. The adaptive icon keeps a separate high-contrast monochrome layer.
