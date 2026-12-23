#!/usr/bin/env bash
set -eu
mkdir -p out
python3 tests/stories.py
godot --headless --script tests/rules.gd >out/rules.txt 2>&1
cat out/rules.txt
grep -q PASS out/rules.txt
export XDG_DATA_HOME="$(mktemp -d)"
ROOM_SAVE_TEST=isolated godot --headless --script tests/save.gd >out/save.txt 2>&1
cat out/save.txt
grep -q PASS out/save.txt
godot --headless --script tests/calendar.gd >out/calendar.txt 2>&1
cat out/calendar.txt
grep -q PASS out/calendar.txt
godot --headless --script tests/shop.gd >out/shop-test.txt 2>&1
cat out/shop-test.txt
grep -q 'PASS market' out/shop-test.txt
