# Balloon and Bubble Pop

Status: ready to package. Everything that is left needs the owner: the support email, the site address and the live ad IDs. The handover is in pull request 15.

## The one job
A child aged 1 to 5 can pop balloons and bubbles within three seconds of opening the app, with all fingers at once, without meeting an ad, a lost game or a way out.

## Who searches for it, and the exact words
Parents of toddlers: "balloon pop", "bubble pop for kids", "baby games for 1 year old". The Play search itself couldn't be opened from the machine this was built on, so the order of results for these words is not known. What a web search showed on 22 Dec 2026 is below.

## Why this and not the top result
- Kids Balloon Pop Game (App Family Kids): over 10 million installs, 4.5 stars. A parent writes that the adverts next to the play area get touched and lead the child away.
- Balloon Pop Games for Toddlers (Bebi Family): over 5 million, 4.3 stars. The complaints are the price, and that a three-year-old was bored with it quickly.
- Baby Balloons pop: 4.4 stars, with a complaint about ads every ten seconds. Another small rival is asked for more than one finger at once.

What we do about it: no ad where a child can be, nothing to buy, any number of fingers, seven games that behave differently, and a sticker book that grows for weeks.

## Different from my other apps
Open play for the youngest: nothing to solve and nobody to beat. The other children's games colour in, build vehicles or pretend to phone. This one only pops, and its world is a watercolour sky.

## The whole experience
- First minute: the first screen is seven bubbles, each with its game inside. Popping one opens it, so the menu teaches the game. After eight pops the first sticker floats by.
- First week: six ways to pop and one to blow, tunes that come out of the popping, new stickers for four pages.
- Third month: forty stickers in all, each one a little further away than the last, pages to make over and over, letters from capitals to small ones, numbers from 5 to 20.
- The one thing people will show a friend: every pop leaves a bloom of paint that dries on the sky, and plays the next note of a song.
- For the grown-up: a sunset. Five to twenty minutes, then the moon falls asleep and there is nothing left to pop. The end of play comes from the sky and not from a parent's hand.

## Look and sound
Watercolour on cold-pressed paper, with things of thin glass in front of it.
- **Light:** seven hours, each with its own colours: dawn (lilac to peach), morning, noon, late afternoon (gold), sunset (violet to orange), dusk, night (navy). The land stays the same and one hour fades into the next. In the phone's dark mode it is always between sunset and night.
- **Colours of things:** rose E8527C, yellow F5B41C, green 57B050, turquoise 1FA8A0, blue 3C8FE0, violet 8A63D6, orange F0683C. Ink 3E3346, cream FFF8EA. Pink, not red, is the accent of the grown-ups' page.
- **Glass:** bubbles are almost clear in the middle, with colours that swim at the rim and a bent window of light high on the left. Balloons let the light through and gather colour where they dry.
- **Writing:** the app has its own brush alphabet in school letter shapes, used for letters, numbers, labels and headings. Running text on the grown-ups' page is the phone's own font, so that it can grow to 200%.
- **Motion:** things drift and lean, strings trail behind, a pop throws drops and then a wet bloom, stickers spring up and settle. "Calm pictures" takes out wobble and rays, and is the start setting on phones with animations switched off.
- **Sound:** a soft pop, a rising blip, a thumb piano and night chimes, all worked out in code. Seven tunes, traditional or more than a century old.
- Everything is painted by `logic/paint`, pixel by pixel, on the phone, and kept in its cache for the next start. The land comes as a quick wash first and sharpens. No picture files except the launcher icon, which the same code made.

## Screens
1. Home: seven bubbles, the sticker book on the grass, a long press to close, the way to the grown-ups.
2. Balloons, Bubbles, Blow bubbles, Letters, Numbers, Shapes, Night sky.
3. Sticker book: garden, sea, sky and night, with a tray of ten for each.
4. Good night: only when a sunset is set.
5. Grown-ups' page, behind the parental gate.

## Rules (each is a unit test)
- The same seed and the same touches give the same sky, at any number of pictures a second.
- A sky opens full, is never empty for more than two seconds, and never holds more than 40 things.
- A touch counts within the thing's size plus 10dp, and nothing is smaller than 56dp across. A miss changes nothing.
- Three fingers pop three things in the same moment. One thing pops once.
- A soap bubble becomes three small ones that stay on the screen. Those are the last.
- Letters come A to Z and start again. Numbers go from 1 to 5, 10 or 20. All nine shapes come before one repeats. Neighbours have different colours.
- A lantern becomes a star. The night keeps the last 60.
- The first sticker comes after 8 pops, then 12, 16 and so on. Forty gifts give forty different stickers, the first four from four pages. A sticker that floats away comes back.
- 84 pops make a day. The light goes round without a jump. A sunset is over exactly when its minutes are.
- Every step in the sticker book can be undone, the last 24 of them. A page holds 40.
- Starting again keeps the settings, and can be undone while the page is open.
- What comes up at the left is carried past the button in the top corner by a light wind.
- Turning the phone keeps everything in its place.
- No sound clips, and each starts and ends in silence.

## Data
- Stored on the phone only, in a versioned `JsonStore`: stickers, pages, settings and every open sky. No account. No network calls except ads and consent.
- Audience: child, the same as in `AdConfig`. It is designed for ages 1 to 5, and nobody older would pick it for themselves.
- Permissions: none. The advertising ID permission that the ads software adds is removed.

## Ads
- One banner, on the grown-ups' page. The ads software isn't started before a grown-up has passed the gate.
- No full-screen ads at all.

## Decisions
- **Plain names.** The owner asked for names that say what each game is. So "Balloon and Bubble Pop", "Letters", "Blow bubbles", and a store text that lists them. Under the icon it says "Balloon Pop", because a launcher cuts longer names.
- **No banner on the home screen.** It is the calmest place a child sees, but a child taps everywhere on it. The most common complaint about the rivals is exactly this. It costs income, and it is one line in `MainActivity` if the owner decides otherwise.
- **A sum as the gate,** the shared one from `core/ui`.
- **No faces on balloons.** Popping a face can upset a small child. Faces are on stickers, which are never popped.
- **The voice** is the phone's own, and only one that works offline. Without one the game is silent but whole.
- **Silent while other music plays,** unless a grown-up allows both.
- **Left out:** scores, levels, timers to beat, streaks, a daily reminder, animal sounds (they belong to baby phone and animals), recording a child's voice (a permission).

## What was tested, and what wasn't
- On an emulator in CI, offline: every game, the sticker reveal, the book, closing and reopening, turning the phone in a game and in the book, the gate, the whole grown-ups' page, sharing a page, dark mode, text at 200%. The five-minute sunset and the good night screen were walked once, in run 51190312452, and left out afterwards because they take six minutes.
- Only in unit tests: several fingers at once. The emulator has one.
- Not at all: a real phone, how the sounds and the voice sound to a person, a tablet, TalkBack by hand, real ads, real children.
