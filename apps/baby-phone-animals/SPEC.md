# Baby Phone

Status: done, waiting for the owner's store facts

## The one job
A child of one to four picks up a grown-up's phone and plays at once: every touch gives a sound, a dent and a face, with nothing to read, nothing to fail and nowhere to get lost.

**Name:** plain on purpose, so anyone can tell what it is. "Baby Phone" under the icon, "Baby Phone with Clay Animals" in the store. A web search on 22 Dec 2026 found many apps called "Baby Phone" plus something, and none with this title. The five games have plain names too: Toy phone, Animals, Xylophone, Peekaboo, Bedtime.

## Who searches for it, and the exact words
Parents, with "baby phone", "toy phone for toddlers" and "animal sounds for babies". Checked by web search on 22 Dec 2026, not inside the Play app: the results are full of apps with these words in their titles.

## Why this and not the top result
The rivals found were Baby Phone Games for Toddlers, Play Phone & animal Sound Game, Baby Phone for kids and Maimon Baby Phone. Most have flat cartoons, purchases, and pages of small modes. A review of the largest one complains that it asks for the camera and microphone at the start. This app asks for nothing, sells nothing and has no advert where a child taps. Installs and update dates weren't checked, because Play pages couldn't be compared from here.

## Different from my other apps
The only one for children who can't read or follow a rule yet. No scores, no opponents, no levels.

## The whole experience
- **First minute:** the phone is the first screen and its keys work before the last animal is shaped. A key sounds, dents, counts its dots out as beads and brings its own friend to the window.
- **First week:** calls with friends who chat, listen and wave. Feeding and putting to bed. A ladybird that knows five songs, and friends who sing the notes. Peekaboo that is different every round.
- **Third month:** six strokes, snacks or calls bring an animal's baby, and it stays: fifteen babies to find. The same number always reaches the same friend, which older children work out. The bedtime scene becomes part of the evening.
- **What people will show a friend:** the animals dent under a finger, and a cat sings Twinkle.

## Look and sound
**World:** soft clay on felt. Nothing is a flat picture: every lump is a shape with a height, lit by one lamp at the upper left, with thumb marks and fingerprints, and it bends where it is pressed. Tummies, patches and pockets are felt with fuzzy edges and stitches.

- **Palette:** oat felt `EBDCC4`, coral clay `E9816A`, cream `FBEFDC`, teal `2F7274`. Accents, one or two at a time: grass, berry, sun, sky, plum. Each friend has one felt colour that is far from its own. In dark mode the felt turns deep and the lamp goes low.
- **Shapes:** dumplings, eggs and rolls. No sharp corner anywhere. Eyes are glass beads with a window in them.
- **Motion:** squash before a jump, stretch in it, land and wobble. A key sinks at once and springs back past its place. Everyone breathes and blinks at their own moment. Less movement can be chosen, and the phone's own setting is followed.
- **Type:** none for the child. The grown-ups' page uses the phone's own font, black weight for the heading, 15.5 to 27 sp.
- **Sound:** made in code. An animal is a throat: a buzz with breath, shaped by moving resonances, so a cow opens from "m" to "oo". Keys are five notes to the octave, so mashing them is music. Everything is levelled to the same soft loudness, starts and ends in silence, and the loudest setting stays below full. If someone else's music is on, the app starts silent and shows one button.

**How it's drawn:** `logic/clay` turns shapes into lit pictures in plain Kotlin, so the art is tested and can be looked at on any machine. The app bakes them in the background and Compose draws them as bendable meshes.

## Screens
1. **Toy phone:** window, twelve keys with dots, animals or clay numbers, green call button, a tune.
2. **Call:** rings three times, then the friend picks up by itself. Hello, chat, listen, laugh, goodbye.
3. **Animals:** fifteen friends, babies beside them.
4. **One friend:** stroke, feed, put to bed, previous and next, hearts that fill up.
5. **Xylophone:** eight bars, any number of fingers, mallet or three singers, five songs.
6. **Peekaboo:** six pockets, ears showing. A dance when everyone is found.
7. **Bedtime:** three sleepers, five stars, a lullaby in the moon.
8. **For grown-ups,** behind a sum: sound, play time, numbers, vibration, movement, what each game is, app pinning, counts, start again with undo, privacy.

## Rules (each is a unit test)
- Keys rise in pitch and stay in the range one sound can be sped up. Keys 1 to 9 count that many beads, the star, flower and heart none.
- One key reaches its own friend. The same number always reaches the same friend, and every friend can be reached. Only the last nine keys count. Without a number everyone rings once before anyone rings twice.
- A call starts with hello, ends with goodbye and has at least three times to listen. The same seed gives the same call.
- Songs use the eight bars and end on the lowest. The wrong bar never moves the ladybird.
- Peekaboo hides six different friends. Opening twice changes nothing.
- The sixth care brings the baby, and it never leaves by itself. Counters stop at a million.
- Play time counts only while the app is in front, and a gap counts two seconds at most. Zero means no limit.
- An unreadable file starts clean, and one from a later version doesn't crash.
- Clay: solid inside, soft at the rim, lit from the upper left, the same every time. Every animal can talk, blink and sleep, and open and closed eyes are never both shown.
- Sound: every voice and effect is short, below the peak, silent at both ends, and singers are in tune.

## Data
- Stored on the phone only, version 1 of `home.json`. No account. No network calls except ads and consent.
- Audience: child, `CHILD_DIRECTED`. It is made for children of about one to four.
- Permissions: none

## Ads
- One banner, on the grown-ups' page only. On every other screen a child is tapping.
- No full-screen ads. The third AdMob ID isn't used.

## Decisions
- **Dots instead of digits** on the keys: no text for the child, and dots can be counted. Grown-ups can switch to clay numbers.
- **Touch, not release:** a small child looks at the moment of the touch.
- **System bars are hidden** and come back with a swipe. Back leads to the phone first, and leaves only when pressed twice.
- **No microphone:** the friend "listens" with a tilted head. Recording a child isn't worth the permission.
- **No streaks, stars to earn or locked animals.** Babies come from playing.
- **Left out:** letters and quizzes, because they bring right and wrong.
- **Not tested:** a real phone, real ears (the voices were checked by measurement and spectrograms, not by listening), a tablet, TalkBack by hand, and the grown-ups' page with text at 200%.
