# Deducove
Status: redesigned daily desk, offline emulator walkthrough and store captures included. Physical device and publishing checks remain.

Open a daily puzzle with one tap. Design 003 gives the phrase “logic puzzles offline” and the rival snapshots. The leading free puzzle collection had 1M+ installs and a Sep 2025 update. Nurikabe had 50K+ and an Apr 2026 update. Skyscrapers had 10K+ and an Oct 2023 update. Confusing rules motivate short playable lessons. The collection combines lessons, daily sessions and printable books.
All generation, solving, art, lessons and text are original work for commercial use in this project. No rival code, levels or assets were incorporated, so there is no third-party puzzle licence to reproduce.

## Screens
Today has five different daily puzzles, a count of distinct active dates and resume. Types gives a miniature, a size choice and a Learn marker. Lesson offers three short playable examples. Puzzle has a stable board, input controls, undo, check and hints.
Full edition adds a 400-board Journey, School with tests, Endless, a weekend mix, explanations, editor, Statistics and PDF booklets.

## Rules with examples
- Daily selection shuffles types by local calendar day. On leap day all five differ, and reopening the same puzzle resumes it. Playing twice on one date adds one day. Three lessons per type increase the number of missing cells.
- Boards are 4, 5 or 6 cells across (even only for Sudoku, Binary, Dominoes and Magnets). A bounded search enumerates legal assignments to a limit of two. Starting with a valid answer, remove givens only while one answer remains. An invalid dimension, an empty array or an oversized value is refused. Search exhaustion is inconclusive, never unique.
- On two-state boards a filled cell is 1, a cross is 2, unknown is 0. On number boards enter a value from 1 to the size unless the rule specifies a smaller set. Fixed clues cannot change. Undo after setting a blank restores zero. Check counts incorrect entries, excluding unknowns. A hint repairs one error or fills one blank. Only an exact answer finishes.
- Tents pair one tent orthogonally with each tree. No two tents touch even diagonally. Margins count tents, so a row marked 0 is clear.
- Light Up lamps shine along rows and columns until walls. Light every open cell and never another lamp. A wall marked 2 needs two edge neighbours.
- Skyscrapers use 1 through n once per line. Side clues count record highs from that side. 2 1 4 3 shows two.
- Nonogram clues give runs in order. Two filled, gap, one filled gives 2 1. Zero means empty.
- Binary uses equal counts in each line, never three identical neighbours and no repeated rows or columns. 1122 is balanced.
- Mines clues count mines in all eight neighbours. A corner 3 forces all three.
- Sudoku uses each number once per row, column and 2-row box. The 4-wide version uses 2×2 boxes.
- Stars use one star per row and column with no touching. Adjacent diagonal stars are illegal.

## Data and ads
Versioned private local saves after moves. No account or permission. Only shared consent and ads may use network services. No banners during puzzles or reading. Only a completed puzzle acknowledged on its result can trigger shared ad pacing. Hints are unrestricted. No rewarded ads or payments.

## Full rules
- Futoshiki, Consecutive and Sandwich share the 1 to n line rule. Horizontal signs show the larger digit (3 > 1). A horizontal dot is present exactly for consecutive values (2 and 3). Sandwich counts the sum between the two extremes (1 3 2 4 gives 5).
- Kakurasu adds filled positions from the left or top. First and third make four. Mosaic counts the local neighbourhood including the cell itself. An empty block has zero.
- Nurikabe uses connected sea without solid 2×2 pools. Each land region has a single size clue. Two diagonally touching land cells form separate islands.
- Shikaku uses exactly n rectangular regions. A corner area clue of six admits a 2×3 rectangle. Repeat its large identifier in each cell. The area anchor is fixed.
- Queens occupy one cell per line and never share diagonals. Columns 2 4 1 3 solve a 4-wide board.
- Hitori hides nonadjacent cells to leave connected, non-repeating visible digits. Two visible 3s on the same line fail. Sightlines uses the same blockers and connectivity, counting open cells visible from a clue including itself. An isolated sight of one requires blocked neighbours.
- Dominoes have reciprocal arrows (1 up, 2 right, 3 down, 4 left). A 2 requires a 4 on its right. Magnets use horizontal pairs of 1 and 2 in either order, or 3 and 3. Equal charged poles never share edges. Left and top count 1s. Right and bottom count 2s.
- Journey cycles through all types in order. Stop 1 starts at size 4. Stop 400 ends at size 6. Difficulty raises the removal target from a third to two thirds to all eligible cells, stopping before ambiguity or excessive search. A school test disables hints. Endless increments a saved seed. Weekend mix adds visibility clues to Sudoku. One board per Monday–Sunday week stays available all week.
- The editor changes answer givens over a generated layout. For example, blank Sudoku admits multiple answers and a conflicting digit admits none. Only verified unique boards with a blank can launch. A hint tests alternatives against the rules or identifies an incorrect entry first. PDF books contain 20 distinct clue layouts and their verified answers. Repeated small solutions may use different givens.
- SQLite schema 1 stores sessions and moves. Version 1 JSON stores navigation, editor, dates and progress. Statistics group completed boards by type, averaging active seconds and ordering practice by mean errors per finish. Two checks with one wrong mark each count two errors.

## Daily desk redesign
Use an inky cobalt masthead, clean heavy type, a pearl surface and rounded toy-like tiles in apricot, mint, lilac and sky. The five daily games are all available without leaving Today. Each puzzle has an original isometric miniature built from solid shaded tiles, keyed to its rules and shape. A short settling motion belongs to the featured piece, and the progress ring and a tick record real finishes. Flat grids stay square for accurate input. Keep play quiet, with a light response on touch and no new permission. The label and a symbol always accompany colour. Rules and accessible margin clues can expand on demand. Library, Journey and More give stable routes to the full catalogue, saved work, practice, statistics, construction and export. Test IDs end in .debug.v2, leaving the first preview untouched.
On wide screens the daily feature sits beside the other four games. During play the input pad moves to the side. General audience for independent logic practice.

Each of the 400 journey puzzles opens either from its numbered stop or from the corresponding illustrated row. The same action records the selected stop. Solved stops display a tick. Each hint presents one step at a time with the target coordinates, keeping the arrow and the final action together on a standard phone.

## Store facts
- Permissions: none
- The shaded launcher, store icon and feature art are original SVG illustrations for the project, available for commercial use. Feature lettering uses DejaVu fonts under the DejaVu font licence. The adaptive icon keeps a separate high-contrast monochrome layer.
