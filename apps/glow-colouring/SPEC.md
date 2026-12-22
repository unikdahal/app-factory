# Glow Coloring

Status: finished and store-ready, except for what only the owner can supply (see "Open"). Dec 2026.

## The one job
A child of three to eight can light up a picture or draw with light within ten seconds of opening the app, without reading, without an ad in the way, and without being able to do anything wrong.

## Name
A plain name, because the owner wants anyone to know at once what the app is: **Glow Coloring** on the phone, "Glow Coloring Book for Kids" in the store. The texts for the store are for the US, so it's "coloring" everywhere in the app. The slug and the package keep "colouring". Sections have plain names too: Draw, Animals, Vehicles, Space, Garden, My pictures. A web search on 22 Dec 2026 found similar words in other titles, but no app with exactly this one. The owner should search Play once more before the first upload.

## Who searches for it, and the exact words
"glow coloring for kids", "glow draw", "neon coloring book". Play's own results can't be opened from the machine this was built on, so nobody has compared them yet. That's a job for the owner.

## Rivals, as seen on the web on 22 Dec 2026
- Coloring Games by RV AppStudios: large, made of many small games. Glow is one mode among several.
- Kalemo: brushes that stay inside a shape, patterns, a wall for finished art, no ads. The strongest one on craft. White paper, not light.
- Kids Doodle (IDZ/KidloLand) and Doodle Glow Kids Coloring Book: glow pages, with some of them sold.

What ours does that these descriptions don't mention: the whole app is a night that the child lights up, a finished picture wakes and moves, and every picture is also a tune.

## Different from my other apps
Night and light. No other app of ours is dark all through, made for children only, or free of rules and scores.

## The whole experience
- First minute: the fox hangs on an easel on the first screen. One tap and it's open, with the moth and a ring at the first shape. Every tap lights a shape and plays its note.
- First week: 24 pages in four worlds, six ways to fill, seven brushes in three sizes, an empty page with mirrors in 2, 4, 6 and 12 parts.
- Third month: 24 stars, one for each page. A page can be colored again as often as a child likes, and each one is another tune. All of them hang on the wall.
- What they'll show a friend: the finished picture that blinks, rolls or flaps while its own colors play.

## Look and sound
- **Palette:** night blues #070A20, #0C1130, #121A40, moonlight #8EA6F0 for lines nobody has lit yet, and 16 lights from red to white. There are no other colors. Everything bright is something to touch or something a child made.
- **Type:** titles are bent from one glass tube, in an alphabet drawn for this app (`Tubes.kt`, a to z). Anything outside it falls back to the phone's own letters. Settings are in the phone's letters, because those are for reading.
- **Shapes:** paper lanterns in five forms for colors, so color is never the only difference. Round glass lamps for tools. Panes of colored glass for doors into a world.
- **Motion:** lanterns sway, and swing when touched. Light spreads from the finger to the edge of the shape. Finished pictures move part by part: a wheel turns, a tail sways, wings flap. "Less motion" stops all of it, and so does the phone's own setting.
- **Sound:** a thumb piano and glass bells, worked out from sine waves. Sixteen colors are sixteen notes of a five-note scale, so nothing sounds wrong. Silent while other music plays.
- All pages, letters, signs, the moth and all sounds are original code in this folder.

## Screens
1. Home: neon sign, Draw, four worlds with their stars, the house with my pictures, an easel to go on with, the sound lamp, the key to the page for parents.
2. A world: six pages on strings, showing the child's own colors.
3. The easel, for pages and for free drawing. Tools and colors hang around the picture, and trays show each choice painted with the real thing.
4. A picture to look at: it moves, plays its tune, and can be colored on, colored again, shared or deleted.
5. My pictures, with a way to put a deleted one back, and a first screen for an empty wall.
6. Parents: sounds, vibration, less motion, bedtime, deleted pictures, privacy.
7. Good night, at the end of the time a grown-up has set. The moth sleeps too.

## Rules (each is a unit test)
- 24 pages, six in a world. The number of shapes on a page never changes, because pictures are saved by shape number.
- Every shape can be hit with a small finger: about 56 dp on a phone 411 dp wide. Small shapes answer a little beyond their edge, but only into large ones. Any touch on the page means something.
- Filling a shape with what it already has is no step. Clearing is one step, and one undo brings everything back. A new step forgets the redo.
- A page is finished when every shape has light by fill or by brush. The eraser isn't light.
- A finished page is a star for good, even when the picture is undone or deleted.
- Opening a page goes on with the newest unfinished picture of it, or starts a new one.
- A picture without light isn't kept. Deleted pictures can be put back, and the last 30 are kept.
- Mirrors repeat a line exactly 1, 2, 4, 6 or 12 times around the middle.
- The first hint points at the largest shape that has a clear spot for a finger.
- The same path and seed always give the same stars, hearts, bubbles and glitter.
- The tune follows the order of the marks and never takes longer than about 14 seconds.
- Sounds start and end in silence and stay well below full volume.
- Bedtime counts time in use, dims through its last minute, and is over after eight hours. A jump of the clock can't use it up.

## For children
- Nothing can be failed, lost or bought. No timer, no streak, no score, no message.
- All targets are 56 dp or larger. Sharing, the privacy page and ending a good night are behind `ParentalGate`.
- Everything can be done without reading.
- With TalkBack a page says how many parts are colored and offers "Color the next part". Drawing freely with TalkBack isn't solved.

## Data
- Stored on the phone only. No account. No network calls except ads and consent. No backup, so pictures don't leave the phone unless a grown-up shares one.
- One file for each picture, one for the shelf, both versioned `JsonStore`s, saved after every step.
- Audience: child. It's designed for ages 3 to 8 and looks it.
- Permissions: none. The advertising ID and the ad services permissions are removed.

## Ads
- One banner, on two quiet screens: a picture being looked at, and the page for grown-ups. The controls of both are at the top, and at least 48 dp of night lie between the banner and anything to tap. Never on Home, in a world, on the wall or on the easel.
- No full-screen ads, though our rules would allow one after a finished picture. A child who has just finished is looking at the picture. `interstitialUnit` stays unused.

## Decisions
- The app fills the whole screen, and the easel keeps the edges for itself. The phone run showed why: a line drawn from the edge was taken for the system's way back. The price is Android's own note about the full screen, once, at the first start.
- Half the picture is light, half is order: shapes are drawn over one another and a tap goes to the top one. That makes full scenes possible, with sky and hills that run on to the edges of any screen.
- Backgrounds light up dimmer than the things in front, so a page stays a night even when everything on it is lit.
- The brush stays inside the shape where the finger came down. That's what makes a three-year-old's picture look good.
- Lamps, lanterns and neon words are painted once and kept as pictures. Drawn again for each frame, their small curves came out rough.
- Left out: zoom (children lose their way back), a color wheel (sixteen good ones beat any), stickers to collect, printing.

## Open
- From the owner: the website's address for the privacy page and a support address, AdMob units, a last look at the name in Play, and the closed test.
- Not tested, because CI's emulator has animations off and no sound anybody hears: every movement, the light that spreads, the pictures that wake, the tune, the sounds, vibration, two fingers at once, the speed on a slow phone, a tablet, TalkBack by ear, and a banner with a real ad in it.
