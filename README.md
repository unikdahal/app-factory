# Room to Rich

Drag a brass pot under a leak. Pour a glass of tea. Decide how to spend the first ₹60 your family saves. By sixteen, you can own a tea stall and put a bedroom over the room where you slept.

![Four game screens show a sleeping family in the rain, a kettle pouring tea, Bir with his goat and the finished home.](docs/opening.png)

**The first chapter is playable.** It ends at the second room. The family shop, home improvements, games and photo album stay open. [Try the new opening](PLAYTEST.md) · [Build status](STATUS.md) · [Design and timing](DESIGN.md)

### Android

Download the **Room-to-Rich-phone** artifact from a successful [game workflow](https://github.com/unikdahal/app-factory/actions/workflows/room.yml?query=branch%3Agame%2Fone-room-to-rich). Unzip it and install `Room-to-Rich.apk` on a 64-bit ARM Android phone. It uses a test signature, needs no account and works offline. Keep the same build for your playtest. Different test keys can prevent in-place updates. Removing the app can erase your family.

The **Android-check** artifact is a separate emulator and plugin test. It includes two CPU types, engine debug symbols and test-only services.

### Run from source

Use the independent `game/one-room-to-rich` branch. Keep changes off the default branch.

* Install Godot 4.8 stable for Linux, Python 3, curl and unzip. Use the Compatibility renderer.
* From the project root run the following commands.

```sh
tools/plugins.sh
godot --headless --editor --import
godot
```

The checked-in pictures and sound are ready to play. To redraw the landscapes, home, people and props, run the Python scripts in `tools/` named `paint.py`, `market.py`, `upstairs.py`, `valley.py` and `icon.py`. They use NumPy and cairocffi. Run `tools/sound.py` with Python to rebuild the sounds.

### Build the playtest

Install matching export templates, JDK 17 and the Android SDK. Set `ANDROID_HOME`, install platform 36 and build tools 35.0.0 and 36.1.0, then set Godot's SDK paths. See `tools/ci-setup.sh` for the CI setup. The command below also makes a single-threaded WebGL 2 build in `out/web`. Serve that folder over HTTP. The game saves to this browser on this origin.

```sh
WEB=yes tools/offline.sh
python3 -m http.server 3000 --directory out/web
```

The offline export uses a clean copy with no plugins. It signs with a development key and checks the APK signature, alignment and permissions. The test-only Android export uses Gradle. After the source setup above, run `godot --headless --install-android-build-template --export-debug Android "$PWD/out/test.apk"` with an existing `out` directory.

### Check changes

Install Xvfb, xauth, ImageMagick and Mesa for the picture and touch tests.

```sh
tools/test.sh
tools/see.sh tour
tools/film.sh
tools/play.sh tools/states/opening.txt
tools/play.sh tools/states/legacy-activities.txt
```

For an optional long test, run `godot --headless --script tests/paths.gd` with the editor binary. It checks 10,000 seeded paths through the original chapter, including interrupted orders, rejected bids, repeat attempts to bank coins, photo order and low scoring pours. The input harness uses a fixed 24 FPS clock so that emulated taps, holds and drags have the same timing on busy runners.

For a small comparison, try `SIZES=360x640 tools/see.sh short rain,shop,school,selling3,ready5,open_shop,rise`. Images go to `out/short/360x640/`. The picture tour stages specific states for review. The touch tests use input events. Both bypass player saves. The recovery test uses an isolated folder.

Read the [rules interface](rules/api.md) and [story format](stories/FORMAT.md) before extending the chapter. Translation keys live in `text/en.json`. The font licence is in `art/OFL.txt`. Godot, Godot Google Play Billing and Poing AdMob use the MIT licence.
