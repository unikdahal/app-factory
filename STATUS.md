# Family shop playtest • 0.2

The first playtest did not pass the fun check. The second playtest replaces its opening loop and keeps the same childhood story. [Try this build](PLAYTEST.md). The later milestones are on hold pending the owner's response.

The new APK uses version code 2. The web build uses the same rules. The offline builds have no ads, purchase flow or account. The app migrates older family saves when it loads. It keeps money, decisions, settings and pictures. An unfinished round of the old work routine returns to the shop.

Current checks include six market simulations, optional games, market screenshots at three sizes, a real input script and an Android relaunch test. The original tours and paths remain as comparison tests. Physical phone performance and enjoyment still need player feedback.

## Archive for version 0.1

# First chapter playtest

The owner can play from the first night through the second room, then serve tea and furnish the house. **The next decision is whether this opening is fun.** Use the [ten-minute guide and five questions](PLAYTEST.md). The later lives wait for that answer. If the opening falls flat, revise it before extending the game.

## What is in hand

* The phone playtest is `Room-to-Rich.apk`, 41,006,913 bytes in the local build. It uses a 64-bit ARM release runtime with a development signature, package `com.inkfernstudio.oneroomtorich`, minimum API 24 and target 36. The only requested permission is vibration. Backup is enabled. The APK passed signature verification and 16 KB ZIP alignment. It contains both story and English files. Store download size and transfer to a new device remain unmeasured.
* The browser has the same chapter. A Chromium touch test moved the pot, chose a cloth, served tea, banked ₹20 and reloaded at glass two. An earlier fast reload could miss the last coin. A synchronous local copy now backs up the IndexedDB save. The newest valid revision wins. In a mobile Chromium test, reloading about half a second after banking each of three cups preserved ₹20, ₹40 and ₹60 in order. Browser sound starts after a gesture. Saves are local to the browser or device.
* The separate Gradle debug build includes ARM64, x86-64 and two test plugins. Godot Google Play Billing 3.3.0 declares Billing Library 9.1.0. Poing AdMob 5.1.0 uses a Google test unit. The diagnostic screen can query products and request a test video. It cannot open a purchase or award currency. This large package is for development.
* The independent GitHub branch has its own workflow. [Run 51187611855](https://github.com/unikdahal/app-factory/actions/runs/51187611855) passed the desktop and API 35 emulator jobs, including a forced stop and relaunch. A stricter follow-up found the script could tap a cloth too early on a slow emulator. The Android test now waits for visible controls, sends ADB touches at their centres and checks the exact step after relaunch. The API 35 emulator restored glass two and reached the first family photo. A full-screen Android hint covered the top controls on a fresh emulator. The script now dismisses that hint. The workflow saves images as artifacts on each run and leaves other branches untouched. No production signing or publishing job runs.
* The local suite passed the two story checks, 5,711 rules assertions across 100 paths and repeats, interrupted-save recovery and four 180-day stall clock projections. See [the measured numbers](DESIGN.md). Both scripted touch journeys passed, one through home improvements and one through school, fruit orders, matching, the other family choice and settings. Repeated pours can change the last few rupees.
* The latest picture tour wrote 108 frames at each of 360×640, 360×800 and 1080×1920. The full tour and both input paths ran with the Compatibility renderer under Xvfb. The renderer could not enable VSync on the virtual screen. Godot's Gradle exporter can log an editor shutdown warning about ADB after a successful export.

## What changed after looking

| Round | Observed | Fix and check |
|---|---|---|
| 1 | The pot hid the child's face. A kite polygon crossed itself. Roof prompts overlapped the work. The last photo still showed one room. The upstairs room hid the old one. | Moved the pot to the window, redrew kite panels, separated instructions from the hand area, framed both floors and kept the ground floor in view. Replayed the tour. |
| 2 | The caught pot looked suspended. An old picture could show a later object. The memory of buying medicine lacked context. Giving money had no clear recipient. | Added the ledge and splash, used the photo age, added the remembered line and showed a hand reaching for the note. Checked the movement strips and smaller screens. |
| 3 | A touch could confuse choosing an item with opening an album picture. The lowest cart price needed a clear confirmation. Repeated houses lined up over the river. The moon shifted during the camera pull. | Separated input names, added a final price button, drew riverbanks and a bridge, varied the houses and aligned the moon. Repeated both touch scripts and inspected the short, tall and high-resolution layouts. |

An independent viewer read five strips without text. They understood the leak, pour, goat, counted money and camera journey. They could not identify the recipient of the money in the earlier strip. That led to the reaching hand. This review cannot establish whether playing is enjoyable. The tour covers this chapter. Future years, later eras and the final handover have no pictures yet.

## What remains

* Confirm the opening on a real phone. Check sound, vibration, startup, smoothness, memory, portrait cutouts, touch targets, double-size text and screen reader navigation. The app includes named touch controls, a large-text setting and tap alternatives. Automatic phone text-size and vibration preferences, spoken descriptions for every scene and native photo sharing are unfinished. The 3 GB phone performance targets remain unverified. The x86-64 API 35 debug emulator reported 155,572 KiB total PSS at the first photo. Its SwiftShader driver logged a uniform limit in Godot’s 3D shader. The chapter uses 2D drawing and the captured screens rendered. This measurement cannot predict memory or frame rate on an ARM phone.
* The story format and checks cover two early decisions. This build has no adult timeline, whole-life or inheritance simulation, later trades, marriage, generations, other regions or eras. There is no estimate of months of content from this chapter. The full story checks, novelty, dream timing and paid vs free balance need those systems.
* The offline APK contains no store, consent, paid products or advertising. Finish billing recovery, entitlement validation, ads and age-appropriate consent only after the service design is approved. Device tests with Play services are required before relying on these integrations.
* Store listing, production bundle and closed test are pending. Read the repository's publishing and policy documents before writing store materials. Only the owner can confirm the intended age group and content rating, set up the developer and merchant accounts, tax and bank details, products, regional prices, public key, real ad IDs, privacy page and forms, signing keys and Play Console release. If Google requires it, recruit at least 12 eligible testers for 14 days.
