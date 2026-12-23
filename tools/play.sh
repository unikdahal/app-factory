#!/usr/bin/env bash
set -eu
export LIBGL_ALWAYS_SOFTWARE=1
dir="$PWD/out/played"
mkdir -p "$dir"
xvfb-run -a godot --fixed-fps 24 --audio-driver Dummy --resolution 360x800 --rendering-method gl_compatibility -- touch "$dir" "$1"
