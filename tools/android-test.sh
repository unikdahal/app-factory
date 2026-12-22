#!/usr/bin/env bash
set -eu
app=com.inkfernstudio.oneroomtorich
adb shell wm size 720x1600
adb shell wm density 320
adb install -r out/test.apk
adb logcat -c
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
sleep 7
adb exec-out screencap -p > out/night.png
adb shell input swipe 508 976 232 768 670
sleep 3
adb shell input tap 334 1330
sleep 2
adb shell input swipe 360 1438 360 1438 2450
sleep 2
adb exec-out screencap -p > out/coin.png
adb shell input tap 362 1474
sleep 1
adb shell am force-stop "$app"
sleep 2
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
sleep 6
adb exec-out screencap -p > out/return.png
for t in 1820 2760;do
 adb shell input swipe 360 1438 360 1438 "$t"
 sleep 2
 adb shell input tap 364 1479
 sleep 2
done
adb shell input tap 356 1518
sleep 1
adb exec-out screencap -p > out/choice.png
adb shell input tap 523 1448
sleep 2
adb shell input swipe 350 1060 414 838 700
sleep 2
adb shell input tap 360 1470
sleep 2
adb exec-out screencap -p > out/photo.png
adb shell pidof "$app"
adb shell dumpsys meminfo "$app" >out/memory.txt
adb logcat -d >out/emulator.log
if grep -E 'SCRIPT ERROR|Parse Error|FATAL EXCEPTION|Fatal signal [0-9]+' out/emulator.log;then exit 1;fi
# Require the game to have saved the first cup before the restart.
grep 'ROOM_TEST' out/emulator.log
grep -q 'ROOM_TEST open tea 1' out/emulator.log
grep -q 'ROOM_TEST next photo 3' out/emulator.log
grep 'TOTAL PSS' out/memory.txt || true
# The optional test screen only exists in the plugin build.
for coords in '640 79' '362 1213' '362 1274' '362 1252';do
 adb shell input tap $coords
 sleep 1
done
sleep 10
adb exec-out screencap -p > out/probe.png
adb logcat -d >out/probe.log
if grep -q 'ROOM_TEST video ready' out/probe.log;then
 adb shell input tap 361 1181
 sleep 6
 adb exec-out screencap -p > out/test-video.png
 adb logcat -d >out/probe.log
fi
grep -E 'ROOM_TEST|Test query|godot.*Billing' out/probe.log |tail -14 || true
if grep -E 'SCRIPT ERROR|Parse Error|FATAL EXCEPTION|Fatal signal [0-9]+' out/probe.log;then exit 1;fi
