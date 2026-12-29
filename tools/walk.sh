#!/usr/bin/env bash
# Starts the real app on an emulator, plays a few balls with real touches, and looks for crashes.
# It says nothing about speed or feel: the emulator draws with software.
set -uo pipefail
app=com.inkfernstudio.cricketcareer
mkdir -p out/walk
adb install -r out/emulator.apk
adb logcat -c
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell am start -W -n $app/com.godot.game.GodotAppLauncher > /dev/null; sleep 3; adb shell am force-stop $app   # makes the folder
adb shell "run-as $app sh -c 'echo 1 > files/diag.txt'"
adb shell am start -W -n $app/com.godot.game.GodotAppLauncher > /dev/null; for i in $(seq 1 14); do sleep 5; adb logcat -d | grep -q 'CC: diag' && break; done; sleep 1; adb exec-out screencap -p > out/walk/0-diag.png
adb shell "run-as $app rm files/diag.txt"; adb shell am force-stop $app
printf 'flick 30 80 0\nflick -20 140 10\nflick 60 90 -25\nflick -80 90 40\ntap -60\nflick 0 140 95\nleave\nflick 20 40 5\nflick 120 80 0\nflick -120 80 0\nflick 30 140 -120\n' > /tmp/walk.txt
adb push /tmp/walk.txt /data/local/tmp/walk.txt > /dev/null
adb shell "run-as $app sh -c 'cat /data/local/tmp/walk.txt > files/walk.txt; ls -l files'"
adb shell am start -W -n $app/com.godot.game.GodotAppLauncher || adb shell monkey -p $app -c android.intent.category.LAUNCHER 1
shot() { adb exec-out screencap -p > "out/walk/$1.png"; }
sleep 12; shot 1-start
sleep 20; shot 2-played
sleep 6; shot 3-later
for i in $(seq 1 60); do sleep 5; adb logcat -d | grep -q 'CC: ball 9' && break; done; shot 3-over
adb shell input tap 985 215; sleep 3; shot 4-settings; adb shell input tap 830 1080; sleep 2; shot 4-settings-changed
adb shell settings put system screen_off_timeout 600000; adb shell input keyevent HOME; sleep 2
adb shell monkey -p $app -c android.intent.category.LAUNCHER 1; sleep 4; shot 5-back
# Once more as somebody who has never played: the title, the road, the dream.
adb shell am force-stop $app; adb shell "run-as $app sh -c 'rm -f files/walk.txt files/career_*.json; ls files'"
adb shell monkey -p $app -c android.intent.category.LAUNCHER 1; sleep 0.8; shot 6-splash; sleep 11; shot 6-title
size=$(adb shell wm size | tail -1 | grep -o "[0-9]*x[0-9]*"); w=${size%x*}; h=${size#*x}
adb shell input tap $((w / 2)) $((h / 2)); sleep 9; shot 7-road
adb shell input tap $((w / 2)) $((h - w * 69 / 412)); sleep 8; shot 8-dream
# Chapter 2: every ground and every room once.
adb shell am force-stop $app; adb shell "run-as $app sh -c 'echo 1 > files/tour.txt'"
adb shell am start -W -n $app/com.godot.game.GodotAppLauncher > /dev/null
seen=0
for i in $(seq 1 150); do
  sleep 1; now=$(adb logcat -d | grep -c 'CC: place')
  if [[ $now -gt $seen ]]; then seen=$now; shot "9-$(printf %02d $now)-$(adb logcat -d | grep -o 'CC: place [a-z]* [a-z]*' | tail -1 | cut -d' ' -f3-4 | tr ' ' '-')"; fi
  adb logcat -d | grep -q 'CC: tour done' && break
done
adb shell "run-as $app rm files/tour.txt"
adb logcat -d > out/walk/log.txt
grep -E "godot|Godot|AndroidRuntime|PhoneBridge" out/walk/log.txt | tail -40
played=$(grep -c "CC: ball " out/walk/log.txt)
[[ $played -ge 9 ]] || { echo "::error title=Walk::only $played balls were played, 9 are needed"; exit 1; }
grep -c "stroke [1-4]" out/walk/log.txt | grep -qv '^0$' || { echo "::error title=Walk::no ball was hit"; exit 1; }
# A later launch can hide a hang in the first session. Check both launches.
if grep -Fq "ANR in $app" out/walk/log.txt; then
  grep -F -A2 "ANR in $app" out/walk/log.txt
  echo "::error title=Walk::Android reported an unresponsive game"
  exit 1
fi
if ! adb shell pidof $app > /dev/null; then echo "::error title=Walk::the app is not running any more"; exit 1; fi
if grep -E "FATAL EXCEPTION|SCRIPT ERROR|Fatal signal|linking failed|compilation failed" out/walk/log.txt; then
  echo "::error title=Walk::$(grep -m4 -E 'FATAL EXCEPTION|SCRIPT ERROR|Fatal signal|linking failed|compilation failed' -A4 out/walk/log.txt | head -c 800 | tr '\n' ' ')"; exit 1
fi
places=$(grep -c "CC: place" out/walk/log.txt)
[[ $places -ge 12 ]] || { echo "::error title=Walk::only $places of 12 places were seen: $(grep -o 'CC: place.*' out/walk/log.txt | tail -1)"; exit 1; }
echo "::notice title=Places::$(grep -o 'CC: place .*' out/walk/log.txt | sed 's/CC: place //' | tr '\n' ';')"
# By day no ground is dark. A country that the graphics driver can't hold is black.
dark=$(grep -oE 'CC: place (school|hill|river|yard) (morning|gold|day) .*' out/walk/log.txt | awk '{for (i = 1; i < NF; i++) if ($i == "mean" && $(i + 1) + 0 < 42) print $3, $4, $(i + 1)}')
[[ -z $dark ]] || { echo "::error title=Walk::too dark: $dark"; exit 1; }
# A green run with a black picture is not green. The game reads its own picture and says how bright it is.
light=$(grep -o "CC: picture .*" out/walk/log.txt | tail -1 | grep -o "mean [0-9]*" | grep -o "[0-9]*")
[[ ${light:-0} -ge 45 ]] || { echo "::error title=Walk::the picture is too dark: ${light:-unknown} of 100"; exit 1; }
echo "::notice title=Walk::$(grep -aE 'CC:' out/walk/log.txt | sed 's/.*CC:/CC:/' | (head -5; echo ...; tail -14) | tr '\n' ';')"
