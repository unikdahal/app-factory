# Ludo, Snakes and Ladders

Status: ready for the owner. Built, every screen looked at, CI green

## The one job
A family can sit down to ludo or snakes and ladders on one phone in under ten seconds, with dice that anybody can check.

## Who searches for it, and the exact words
"ludo", "ludo offline", "snakes and ladders". On 22 Dec 2026 a web search for these words led to Ludo King, Ludo Club, Snakes and Ladders King and many small clones. Search inside the Play Store itself couldn't be tried from here.

## Why this and not the top result
Ludo King's Play page (read as a stored copy from 10 Oct 2026) shows more than a billion downloads, 4.1 stars and an update of 28 Sep 2026. Reviews there and on the App Store say again and again that the dice feel rigged, and complain about ads, coins and a daily limit on local games. This app answers that one thing: the phone fixes its rolls behind a seal before the game, you can mix in your own word, and afterwards every roll can be checked here or on any computer. You can also roll your own real die. There are no coins, no purchases and no limits.

## Different from my other apps
Two dice games for two to four people at one phone. No other app of ours has dice, ludo or snakes and ladders. Pairlark is for two people and has other games.

## The name
Plain on purpose: the owner wants a name that says what the app is. "Ludo, Snakes and Ladders" in the store, "Ludo & Snakes" under the icon. It describes the two games and names no brand. Words inside the app are plain for the same reason: Levels, Today's game, Dice count, House rules.

## The whole experience
- First minute: two lids on the first screen. Tap one, tap Start. All answers are filled in already. A glowing dish says where to tap.
- First week: eighteen levels up the hill, each with its own rules. Three are open at once, and two tries open the next one, so nobody stays stuck. House rules to try, four snake boards, today's game.
- Third month: the family's own rules, the scores and the finished games with every roll, four board colours that come with levels.
- The one thing people will show a friend: "check every roll", and the snakes.

## Look and sound
Lacquered wood and folk painting from a hill town.
- **Paint:** deep teal, vermilion, saffron and ivory. Players are vermilion, saffron, leaf and blue, and each has a sign as well: flower, sun, leaf and peaks. The pieces have different tops too.
- **Letters:** our own alphabet, Hillbrush, drawn for this app with a broad nib (`art/alphabet.py`). It is used for titles, names and numbers. Running text is in the phone's letters.
- **Shapes:** petals, drops and dots, as a loaded round brush leaves them. Buttons are lacquered blocks with a dark lower edge that go down under the finger.
- **Motion:** pieces hop from square to square, a caught piece flies home in an arc, a climber takes the rungs one by one, and a slider follows the snake's back. The die is a real cube that is turned and lit. Slow, normal or fast, and a tap on the board hurries a move along. With animations turned off in the phone everything still works.
- **Sound:** knocks, rattles, plucks and a bell, worked out in code in `Feel.kt`. Quiet while the phone plays music.
- **Night:** the same town under a moon, with lit windows.

## Screens
1. First screen: carry on, the two games, levels, today's game, scores, dice count, how to play, settings
2. Laying a table: people and phone players, board, house rules, dice
3. Ludo and snakes and ladders tables
4. Result
5. Dice of one game: count, seal, check, every roll
6. Dice count of all games, with a test of 6,000 rolls
7. Levels
8. Scores and finished games
9. How to play
10. Settings

## Rules (each is a unit test in `logic/`)
- **Ludo:** 52 road squares, five squares home, two to four players. Two sit opposite. Leaving on a 6, on 6 or 1, or on anything. Pieces already out. A 6, a catch and coming home each roll again, one extra roll at a time. The third 6 in a row loses the turn. A caught piece goes to its corner, to its start square, or nowhere. Stars are safe or not, start squares always are. Two of a colour can block. The exact number home or not. Catch first or go round again. Play on for every place.
- **Snakes and ladders:** four boards. Wait, bounce back or finish with any big roll. Roll two and pick one. Kind snakes go half way. Bumping costs five squares. A 6 to start.
- **Dice:** roll n is made from SHA-256 of "secret|word|n". The first byte under 252, divided by six, gives the face, so every face is equally likely. The seal is SHA-256 of the secret and is shown before the word is typed. Turn, player and position are not part of the sum. Sixty thousand rolls, the rolls after a six, and first rolls of 12,000 boxes are tested for evenness.
- **Phone players:** easy avoids catching, medium catches and hurries, hard also weighs danger. None sees a coming roll. Hard beats easy in 233 of 240 test games, and medium in 134 of 240.
- **Taking back:** the last real choice, with the same roll, until a person rolls again. Rolls that were made in between stay in the count.
- **Saving:** after every roll and every move, before the screen acts it out. Six tables can stay open.
- **Levels:** each one is won between 10 and 51 times in 60 by the hard player in the test, so all can be won and none is certain.

## Data
- Stored on the phone only. No account. No network calls except ads and consent.
- Audience: mixed, as in `AdConfig`. Families with children play it, and so do adults without them.
- Permissions: none

## Ads
- Banner on the first screen, scores, dice count and how to play. Never on a table, a result or the levels.
- Full-screen ad only after a finished game, when somebody leaves the result screen. Never on launch, exit or back.

## Decisions
- One app for both games, because families look for both and the people, dice and scores are shared.
- Levels and today's game have the same dice for everybody, and the app says so. Everywhere else the seal hides them.
- Left out: playing online (needs a server), teams of two, coins and skins for sale, a streak for daily play.
- Pieces wait on the frame of a snakes and ladders board, and the words on a table grow to 130% at most, because the board, four trays and the message share one screen. Every other page grows to 200%.
- Left out: a share sheet. There is nothing a family needs to send.
