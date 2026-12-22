#!/usr/bin/env bash
set -eu
mkdir -p out
godot --headless --script tests/rules.gd >out/rules.txt 2>&1
cat out/rules.txt
grep -q PASS out/rules.txt
export XDG_DATA_HOME="$(mktemp -d)"
ROOM_SAVE_TEST=isolated godot --headless --script tests/save.gd >out/save.txt 2>&1
cat out/save.txt
grep -q PASS out/save.txt
