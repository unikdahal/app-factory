# Deducove
Status: first version awaiting Android checks

Open a daily puzzle with one tap. Design 003 gives the phrase “logic puzzles offline” and the rival snapshots. The leading free puzzle collection had 1M+ installs and a Sep 2025 update. Nurikabe had 50K+ and an Apr 2026 update. Skyscrapers had 10K+ and an Oct 2023 update. Confusing rules motivate short playable lessons. The collection combines lessons, daily sessions and printable books.
All generation, solving, art, lessons and text are original work for commercial use in this project. No rival code, levels or assets were incorporated, so there is no third-party puzzle licence to reproduce.

## Screens
Today has five different daily puzzles, a count of distinct active dates and resume. Types gives a miniature, a size choice and a Learn marker. Lesson offers three short playable examples. Puzzle has a stable board, input controls, undo, check and hints.
Full edition adds a 400-board Journey, School with tests, Endless, a weekend mix, explanations, editor, Statistics and PDF booklets.

## Rules with examples
- Daily selection shuffles types by local calendar day. On leap day all five differ, and reopening the same puzzle resumes it. Playing twice on one date adds one day. Three lessons per type increase the number of missing cells.
- Boards are 4, 5 or 6 cells across (even only for Sudoku and Binary). A bounded search enumerates legal assignments to a limit of two. Starting with a valid answer, remove givens only while one answer remains. An invalid dimension, an empty array or an oversized value is refused. Search exhaustion is inconclusive, never unique.
- On two-state boards a filled cell is 1, a cross is 2, unknown is 0. On number boards enter a value from 1 to the size. Fixed clues cannot change. Undo after setting a blank restores zero. Check counts incorrect entries, excluding unknowns. A hint repairs one error or fills one blank. Only an exact answer finishes.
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
