# Truck and House Builder

Status: ready to package. The owner's list is in the pull request. Not yet played on a real phone or by a child.

## The one job
A child of 2 to 6 can put a truck together and drive it within a minute of the first launch, without reading, without failing and without an ad in the way.

## Who searches for it, and the exact words
Parents, with words such as "truck games for kids", "build a house game" and "construction games for toddlers". A web search on 22 Dec 2026 returned these Play listings: Truck games - build a house (GoKids!), Construction Truck Kids Games (gamesfarm), Construction Vehicles & Trucks (Timpy), Kids truck games Build a house (GoKids!). Play itself couldn't be opened from the build machine, so the order of its own results is not checked.

## Why this and not the top result
Truck games - build a house by GoKids! had 230K reviews on its Play page. In the reviews shown for games of this kind, parents complain about ads during play, and a child mentions locked parts. Here nothing is locked, nothing is sold, no ad is on a screen where a child plays, and the whole world is one hand-made cardboard model.

## Different from my other apps
The only one about building: loose pieces become a truck or a house that stays in the child's own town. No other app of ours uses cardboard and cut paper.

## The whole experience
- First minute: a half-built digger stands on the road with a paper hand pointing at it. One tap opens it, five pieces finish it, one more tap drives it.
- First week: eight trucks with eight different jobs, twelve papers, six drivers, eight stickers. Six houses with their own pieces, fourteen garden things.
- Third month: every drive is a new road in the next of four seasons, twelve finds to collect on the string in the album, a town of up to 24 houses, an album of up to 120 pictures.
- The one thing people will show a friend: pulling the sun up on its string, so the moon comes down, and lighting the windows of a house they built.

## Look and sound
**World:** a model made at the kitchen table. Everything is a sheet of paper or corrugated cardboard with a real shadow, a cut edge and visible fibres. Wheels are held by brass split pins, signs and clouds hang on string, tape holds the corners.
- **Palette:** kraft brown `#CB9C67`, light kraft `#E0BB8A`, cream `#F8EDD6`, coal `#3B3634`. Strong colours, few at a time: tomato `#DB4631`, sun `#F3B12E`, cobalt `#2C6BA4`, leaf `#5A9150`. Orange, berry and mint only on papers. Blueprint blue `#2F6794` for what isn't built yet.
- **Letters:** an own alphabet of capitals, cut with straight snips and glued on a little crooked. The page for grown-ups uses the phone's own font, so it follows the text size.
- **Shapes:** hand-cut: no line is quite straight, circles have small flats. Buttons are thick round cardboard knobs.
- **Light:** from the top left. At night a sheet of blue film darkens the paper, and windows, lamps, headlights, stars and the moon shine on top of it.
- **Motion:** pieces travel, go a little too far and settle. Two flaps of a box close and open between screens. Paper scraps fall when something is finished. Less movement stops everything that sways.
- **Sound:** made in code: cardboard knocks, paper, gravel, water, eight horns, a soft motor that follows the speed, and a slow music box that stays off while the phone plays other music.

## Screens
1. **Town.** The first screen. Garage, finished houses with gardens, trucks on the road, a plot for the next house, a windmill. Drag to walk along it. Pull the sun to make it night. Three toy boxes: Trucks, Houses, Photos. Something half built stands here too and can be carried on.
2. **Trucks** and 3. **Houses.** What isn't built is a white outline on blue paper.
4. **Workshop.** Dashed outlines on blue drawing paper, loose pieces in a box, and the driver waiting.
5. **Paint.** Papers, drivers, stickers, take apart, wash, drive.
6. **Drive.** A dashboard with a steering wheel that is the horn, a red button for the work and a green one to go. The trip hangs on a string at the top.
7. **Car wash.** Sponge, foam, shower, shine.
8. **Building site.** Dig, pour, build, paper, garden, lights and a photo.
9. **Photos.** Instant pictures, the string of finds, undo, share.
10. **For grown-ups.** Sound, music, vibration, less movement, how it works, privacy, start again.

## Rules (each is a unit test)
- A piece clicks in within 74 units of its place or 0.62 of its size, whichever is more. Too far away it glides back, without a sound of failure.
- Any wheel fits any wheel place. Tapping a piece puts it in place too.
- A truck is built when its last piece is in. Taking it apart keeps paper, driver and sticker.
- Walls come before the roof, then windows and door, then the extras.
- The same seed and truck give the same road: three jobs in order on flat ground, three puddles, two finds, nothing in front of the work.
- The truck stops at a job by itself. A job can be left undone. The drive always ends at the car wash.
- Mud adds up to 18 splashes, and all of it can be washed off.
- A house goes dig, pour, build, paper, garden, lights. Digging the same place twice or pouring nothing changes nothing.
- Anything planted stands on the plot. With 24 things the oldest makes room.
- Starting a house that isn't finished carries on with it.
- A removed photo goes back to its place with undo.
- Every place to touch on every screen is 56 or more on eight sizes of screen, has a name, and no fixed button covers another.

## Data
- Stored on the phone only. No account. No network calls except ads and consent.
- Audience: child, `CHILD_DIRECTED`. The pictures, the words and the play are for ages 2 to 6. `AD_ID` is removed in the manifest.
- Permissions: none

## Ads
- Banner only on the page for grown-ups. It's the one calm screen where a child has nothing to tap.
- Full-screen ad only after a wash is done or a house is photographed, when the child leaves for the town, and only as often as `AdPacing` allows. Never on launch, exit, back or during play.

## Decisions
- Every truck starts in the colour a child expects, such as a yellow digger and a red fire engine. A sticker turns cream on paper of its own colour.
- Mud lands only on the big flat pieces, never in the air between them.
- The pointing hand comes after three seconds without a touch, and only its fingertip lies on the button, so the picture on it stays visible.
- **The name says what it is.** An invented name was dropped, because the owner wants anyone to understand the game from its name alone. A web search on 22 Dec 2026 showed no game with exactly this name. The Play search is still to be done by the owner.
- **All pictures, screens and sounds are plain Kotlin in `logic/`,** drawn through a small `Pen`. The tests play every truck and house from start to finish without a phone, and the screens could be looked at while they were made. `app/` holds only the Android canvas, sound, touch and the page for grown-ups.
- **TalkBack** gets an invisible named button over everything that can be touched. Tapping replaces every drag, rub and hold.
- Tablets get the phone's layout, larger.
- Sharing makes a picture and goes through the sum. So do the privacy policy, ad choices and removing everything.
- Rotating the phone doesn't restart the game.
- Left out: fuel, coins, stars, levels and timers, because they would add ways to fail. Spoken words, because there is no recording and the phone's own voice differs from phone to phone.
