#!/usr/bin/env bash
set -eu
app=com.inkfernstudio.oneroomtorich
adb shell wm size 720x1600
adb shell wm density 320
adb install -r out/test.apk
adb logcat -c
stream=""
save_diagnostics() {
 if [ -n "$stream" ]; then
  kill "$stream" 2>/dev/null || true
  cat out/probe.log >>out/emulator.log
 else
  adb logcat -d -s godot:I AndroidRuntime:E DEBUG:F >out/emulator.log || true
 fi
 grep -E 'ROOM_TEST|Test query|godot.*Billing' out/emulator.log |tail -24 || true
}
trap save_diagnostics EXIT
find_button() {
 local state="$1" id="$2" pair
 for trial in $(seq 1 "${3:-70}"); do
  pair=$(adb logcat -d -s godot:I | tr -d '\r' | awk -v state="$state" -v id="$id" '
    /ROOM_INPUT / {
     pair=""
     for (i=1;i<NF;i++) if ($i=="ROOM_INPUT" && $(i+1)==state) {
      for (j=i+2;j<=NF;j++) {
       split($j,v,",")
       if (v[1]==id) {pair=v[2]" "v[3]; break}
      }
     }
    } END {print pair}')
  if [ -n "$pair" ];then echo "$pair"; return 0;fi
  sleep .45
 done
 adb logcat -d -s godot:I | tail -25 >&2
 adb exec-out screencap -p >out/stopped.png
 echo "Missing $id on $state" >&2
 return 1
}
tap_control() {
 local point
 point=$(find_button "$1" "$2") || exit 1
 adb shell input tap $point
}
picture() {
 find_button "$1" "$2" >/dev/null
 sleep .8
 adb exec-out screencap -p >"out/$3.png"
}
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
# Android 15 shows a first-launch "Viewing full screen" panel over the
# menu on a fresh emulator. Its Got it button is above the roof at 720x1600.
find_button rain_0 pot >/dev/null
sleep 2
adb shell input tap 600 380
sleep 1
picture rain_0 pot night
adb shell input swipe 508 976 232 768 670
tap_control cloth_0 dye1
find_button shop_0 sell0 >/dev/null
sleep 1
picture shop_0 sell0 first-sale
for i in 1 2 3;do tap_control shop_0 sell0;done
tap_control shop_0 upgrade0
picture shop_0 sell0 kettle
sleep 1
adb shell am force-stop "$app"
sleep 1
adb logcat -d -s godot:I AndroidRuntime:E DEBUG:F >out/first.log
grep -E 'ROOM_TEST|godot.*ERROR:' out/first.log |tail -20 || true
adb logcat -c
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
find_button shop_0 sell0 >/dev/null
sleep 2
picture shop_0 sell0 return
for i in $(seq 1 14);do
 if adb logcat -d -s godot:I |grep ROOM_INPUT |tail -1|grep -q " story,";then break;fi
 tap_control shop_0 sell0
done
picture shop_0 story next
tap_control shop_0 story
picture choice_0 pick1 choice
tap_control choice_0 pick1
tap_control give_0 give
sleep 2
picture shop_0 sell1 fruit
adb shell pidof "$app"
adb shell dumpsys meminfo "$app" >out/memory.txt
grep 'TOTAL PSS' out/memory.txt || true
adb logcat -d -s godot:I AndroidRuntime:E DEBUG:F >out/emulator.log
grep -q 'ROOM_TEST open shop 0 1' out/emulator.log
grep -q 'ROOM_TEST give shop 0' out/emulator.log
# Check the optional plugin build after the restore test.
tap_control shop_0 menu
if ! find_button shop_0 settings 30 >/dev/null;then
 adb shell input tap 600 380
 sleep 1
 adb shell input tap 640 76
fi
# Wait for the new panel itself. On a software GPU, the next draw can
# arrive after the old short timeout and a retry would tap a stale layout.
open_panel() {
 local item="$1" next="$2" point
 point=$(find_button shop_0 "$item") || return 1
 adb shell input swipe $point $point 190
 find_button shop_0 "$next" >/dev/null
}
open_panel settings credits
open_panel credits test
# Stream only application and crash tags. Repeatedly dumping the whole
# system log while the SDK starts can outrun the emulator's log buffer.
adb logcat -s godot:I AndroidRuntime:E DEBUG:F >out/probe.log &
stream=$!
open_panel test watch
for i in $(seq 1 45);do
 if grep -Eq 'ROOM_TEST (video ready|no video)' out/probe.log && grep -Eq 'godot.*(Billing |Test query )' out/probe.log;then break;fi
 if grep -Eq 'FATAL EXCEPTION|SCRIPT ERROR|Fatal signal [0-9]+' out/probe.log;then break;fi
 sleep 1
done
adb shell pidof "$app"
adb exec-out screencap -p > out/probe.png
if ! grep -q 'ROOM_TEST plugin check' out/probe.log;then
 adb logcat -d -s godot:I AndroidRuntime:E DEBUG:F >>out/probe.log
fi
grep -q 'ROOM_TEST plugin check' out/probe.log
if grep -q 'ROOM_TEST video ready' out/probe.log;then
 adb shell input tap 360 1182
 sleep 8
 adb exec-out screencap -p > out/test-video.png
 adb shell pidof "$app"
fi
if grep -E 'SCRIPT ERROR|Parse Error|FATAL EXCEPTION|Fatal signal [0-9]+' out/first.log out/emulator.log out/probe.log;then exit 1;fi
