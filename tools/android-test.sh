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
point=$(find_button tea_0 pour)
adb shell input swipe $point $point 2420
if ! find_button coin_1 tin 9 >/dev/null; then
 echo '::warning::Manual pour did not finish. Checking the guided pour on this emulator.'
 tap_control tea_0 auto
fi
picture coin_1 tin coin
tap_control coin_1 tin
find_button tea_1 auto >/dev/null
sleep 1
adb shell am force-stop "$app"
sleep 1
adb logcat -d -s godot:I AndroidRuntime:E DEBUG:F >out/first.log
grep -E 'ROOM_TEST|godot.*ERROR:' out/first.log |tail -20 || true
adb logcat -c
adb shell monkey -p "$app" -c android.intent.category.LAUNCHER 1
find_button tea_1 auto >/dev/null
sleep 2
picture tea_1 auto return
tap_control tea_1 auto
tap_control coin_2 tin
tap_control tea_2 auto
tap_control coin_3 tin
tap_control day_3 quick
picture choice_3 pick1 choice
tap_control choice_3 pick1
tap_control give_3 give
tap_control result_3 next
picture photo_3 next photo
adb shell pidof "$app"
adb shell dumpsys meminfo "$app" >out/memory.txt
grep 'TOTAL PSS' out/memory.txt || true
adb logcat -d -s godot:I AndroidRuntime:E DEBUG:F >out/emulator.log
grep -q 'ROOM_TEST open tea 1' out/emulator.log
grep -q 'ROOM_TEST next photo 3' out/emulator.log
# Check the optional plugin build after the restore test.
tap_control photo_3 menu
if ! find_button photo_3 settings 8 >/dev/null;then
 adb shell input tap 600 380
 sleep 1
 adb shell input tap 637 96
fi
open_panel() {
 local item="$1" next="$2" point
 for trial in 1 2 3;do
  point=$(find_button photo_3 "$item" 12) || return 1
  adb shell input swipe $point $point 190
  if find_button photo_3 "$next" 9 >/dev/null;then return 0;fi
 done
 return 1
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
