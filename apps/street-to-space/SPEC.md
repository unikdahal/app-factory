# Street to Space

Status: ready for the owner. Built, pictures looked at, CI green

## The one job
Tap a fruit cart, buy a street, and never want to put the phone down until you own the Sun.

## Who searches for it, and the exact words
"idle tycoon", "business game offline", "business empire", "rich game". People who play Cell to Singularity, Business Empire and AdVenture Capitalist.

## Why this and not the top result
A web search on 23 Dec 2026 found the same complaints about the big ones: grind late in the game, repetition, no clear goals, and long ads. Ours answers each:
- **Repetition:** haggling, choices with consequences, shares, managers and heirs, not only a number that grows.
- **No clear goal:** one next goal is always on the screen, and a story with an end runs through all of it.
- **A dull late game:** seven places that look nothing like each other, and heirs that change how you play.
- **Ads:** none during play. A full screen ad can only come after a landmark or an heir.
Play Store reviews themselves couldn't be read from here.

## Different from my other apps
The only tycoon, the only isometric world, the only game with a story here.

## The name
Says what happens. A web search on 23 Dec 2026 showed no game of this name, only others with "Space" and "Tycoon" in theirs. Not checked: trademark registers.

## What makes it special
**The camera.** Every place is an island of nine plots, and the front plot holds the whole place before it, small. When you have bought everything the camera pulls back, and you see that your world was one tile of a larger one.

## The whole experience
- First minute: three short lines of story (they can be skipped), ten taps, the first goal pays for the cart, the cart starts to earn.
- First week: haggling, managers, ideas, knocks, the home, shares, the first heir.
- Third month: the last two places. `art/pace.kt` plays the rules like a perfect, tireless player in six short sittings a day. `art/human.kt` plays like an ordinary person: Big City after about 7 minutes of play, The World after about an hour and a quarter, The Sun after six to eight hours, and then the heirs.
- What people will show a friend: the camera pulling back.

## Rules
All in `logic/`, all tested. Money is a double.
- A level costs 13% more than the last. Earnings double at levels 10, 25, 50 and every 50 after.
- The first business is open, each next one opens after the one before.
- A manager from level 15: seller (2 times), night owl (4 times while away), saver (20% cheaper).
- 13 ideas for each place: two for each business (3 times each), one for the place (2 times), one for taps (2 times), one for away time (+25%).
- A landmark needs all five businesses. The owner has one of four moods, and their words give it away. A right answer takes 12% off, a wrong one costs a heart and adds 4%. Six rounds. Without hearts they leave for two minutes.
- Knocks: 34 cards and 11 that come back 15 minutes after a choice. Every effect except what comes back later is shown before you choose.
- Name from -50 to 50. Loved: up to +40% earnings. Feared: up to 20% cheaper levels.
- Away time pays in full, for 2 to 24 hours depending on the home.
- Shares: prices depend only on a seed and the time. At most 12 minutes of earnings fit in one company.
- An heir can take over once Big City is yours. Stars grow with what this generation earned. Each adds 3%.
- A clock that is set back earns nothing. One that is set forward does, up to the hours of the home. It's a game for one person, so nobody else loses by it.

### Play while you wait (added after the owner found the first version slow and boring after a while)
`art/human.kt` plays like an ordinary person. In the first version it had nothing to do 60 to 80% of the time from Big City on, and waited up to five minutes for anything new in Market Town. Now that is close to 0% in the first hours, and something new happens about every ten to fifteen seconds of play.
- **Rush:** golden customers pop up for 20 seconds. Each one in a row is worth 15% more, up to 20. A bill breaks the row.
- **Crates and cards:** every goal, small job, race, landmark and second parcel gives a crate. Cards raise a business's rank, 1.5 times each, for good, heirs included. Crates can't be bought and no video gives one.
- **Powers:** one for each place, from three businesses on. They rest for 2 to 10 minutes.
- **Races against Crane:** one minute, from Market Town on, only when you say yes. The target grows with each win. Losing gives a crate too.
- **Small jobs:** one is always there beside the goal.
- **Upgrade everything:** one button for places that need no more thought.
- The economy is quicker: the wait for a business to pay for itself grows 1.70 times for each business, not 1.95.

## Look and sound
- **World:** isometric, toy-bright, drawn in code from boxes, drums and domes (`logic/.../art`). Light from the left, long soft shadows, windows that light up at night.
- **Around it:** pale violet paper, dark plum ink, thick buttons that go down. Green means you can, gold is money, coral wants something, violet is where you are.
- **Letters:** Rubik (SIL Open Font License, `FONT-LICENSE.txt`), 500, 700 and 900.
- **Ideas** are lamps on a string against the evening. **The paper** is a paper. **Haggling** has a room of its own.
- **Motion:** buildings squash when you tap them, coins fly, the island floats. "Less movement" turns it off.
- **Sound:** made in code in `Feel.kt`. Fast taps climb a scale. A calm tune of sixteen bars.

## Screens
Empire, Ideas, Shares, Home, Family, and on top of them: story, knock, haggling, landmark bought, welcome back, one business, one idea, newspaper, heirs, awards, family book, settings.

## Data and permissions
- Permissions: none beyond what the ads library adds
- One file, `empire.json`, saved every ten seconds, after each important step and on leaving.
- Audience: GENERAL, for people of 13 and older.

## Ads
- Banner only on Home and Family, below the tabs.
- A full screen ad may come after a landmark (from the second on) or an heir, through the shared pacing.
- Optional gift videos: double the welcome-back money, or everything times 2 for 10 minutes. The offer only shows when a video is ready. This is a deliberate exception to the repo's rules, which the owner lifted for this game on 23 Dec 2026. Leave `rewardedUnit` empty to do without them.

## Testers
Settings has "jump to" buttons in every build without live ads. A live build doesn't contain them.
