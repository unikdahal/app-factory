#!/usr/bin/env bash
set -uo pipefail
app=com.inkfernstudio.cricketcareer
mkdir -p out/walk
adb install -r out/proof.apk
adb logcat -c
adb shell monkey -p $app -c android.intent.category.LAUNCHER 1
for i in $(seq 1 20); do sleep 5; adb logcat -d > out/walk/proof.txt; grep -q "test ad shown\|test ad failed" out/walk/proof.txt && break; done
sleep 4; adb exec-out screencap -p > out/walk/proof.png
echo "::notice title=Plugins::$(grep -o 'CC: proof.*' out/walk/proof.txt | tr '\n' ';')"
grep -E "FATAL|AndroidRuntime" out/walk/proof.txt | head -20
grep -q "ads library true" out/walk/proof.txt && grep -q "shop library true" out/walk/proof.txt
