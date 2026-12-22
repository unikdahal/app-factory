#!/usr/bin/env bash
# Puts the engine on a GitHub machine. Usage: tools/ci_godot.sh [with-android]
set -euo pipefail
cd "$(dirname "$0")/.."
arch=x86_64; [[ $(uname -m) == aarch64 ]] && arch=arm64
mkdir -p "$HOME/engine"
if [[ ! -x $HOME/engine/godot ]]; then
  tools/fetch.sh godot-$arch /tmp/godot.zip
  unzip -q -o /tmp/godot.zip -d /tmp/godot && mv /tmp/godot/Godot_v* "$HOME/engine/godot" && chmod +x "$HOME/engine/godot"
fi
sudo ln -sf "$HOME/engine/godot" /usr/local/bin/godot
godot --version
if [[ ${1:-} == with-android ]]; then
  where=$HOME/.local/share/godot/export_templates/4.8.stable
  if [[ ! -f $where/android_source.zip ]]; then
    mkdir -p "$where"
    tools/fetch.sh templates /tmp/templates.tpz
    unzip -q -o -j /tmp/templates.tpz "templates/android_*" "templates/version.txt" -d "$where"
    rm /tmp/templates.tpz
  fi
  mkdir -p "$HOME/.config/godot"
  cat > "$HOME/.config/godot/editor_settings-4.8.tres" <<EOF
[gd_resource type="EditorSettings" format=3]

[resource]
export/android/android_sdk_path = "$ANDROID_HOME"
export/android/java_sdk_path = "$JAVA_HOME"
export/android/debug_keystore = "$HOME/debug.keystore"
export/android/debug_keystore_user = "androiddebugkey"
export/android/debug_keystore_pass = "android"
EOF
  cp "$HOME/.config/godot/editor_settings-4.8.tres" "$HOME/.config/godot/editor_settings-4.tres"
fi
