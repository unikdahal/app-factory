#!/usr/bin/env bash
# Starts the real app on an emulator, plays a few balls with real touches, and looks for crashes.
# It says nothing about speed or feel: the emulator draws with software.
set -uo pipefail
app=com.inkfernstudio.cricketcareer
mkdir -p out/walk
adb install -r out/emulator.apk
adb logcat -c
adb shell am start -W -n $app/com.godot.game.GodotAppLauncher || adb shell monkey -p $app -c android.intent.category.LAUNCHER 1
shot() { adb exec-out screencap -p > "out/walk/$1.png"; }
sleep 12; shot 1-start
for i in $(seq 1 14); do
  adb shell input swipe 540 1800 640 1450 60
  sleep 0.7
done
shot 2-played
for i in $(seq 1 25); do adb shell input swipe 540 1800 620 1500 70; sleep 0.8; done
shot 3-later
adb shell input keyevent HOME; sleep 2
adb shell monkey -p $app -c android.intent.category.LAUNCHER 1; sleep 4; shot 4-back
adb logcat -d > out/walk/log.txt
grep -E "godot|Godot|AndroidRuntime|PhoneBridge" out/walk/log.txt | tail -60
if ! adb shell pidof $app > /dev/null; then echo "::error title=Walk::the app is not running any more"; exit 1; fi
if grep -E "FATAL EXCEPTION|SCRIPT ERROR|Fatal signal" out/walk/log.txt; then
  echo "::error title=Walk::$(grep -m4 -E 'FATAL EXCEPTION|SCRIPT ERROR|Fatal signal' -A4 out/walk/log.txt | head -c 800 | tr '\n' ' ')"; exit 1
fi
echo "::notice title=Walk::$(grep -E 'CC:' out/walk/log.txt | sed 's/.*CC:/CC:/' | tail -8 | tr '\n' ' ')"
