#!/usr/bin/env bash
set -euo pipefail
base=https://github.com/godotengine/godot-builds/releases/download/4.8-stable/Godot_v4.8-stable
mkdir -p "$HOME/.local/bin" "$HOME/.local/share/godot/export_templates/4.8.stable" "$HOME/.config/godot"
curl -fsSL --retry 3 "${base}_linux.x86_64.zip" -o editor.zip
echo 'df6cc1aa1dab73ae61bfe9607a4cbcd8e9d8312f1c2792bc7234c2c3bb3b8893  editor.zip'|sha256sum -c -
unzip -oq editor.zip
mv Godot_v4.8-stable_linux.x86_64 "$HOME/.local/bin/godot"
echo "$HOME/.local/bin" >>"$GITHUB_PATH"
tools/plugins.sh
mkdir -p out
touch out/.gdignore
if [ "$1" = android ]; then
 curl -fsSL --retry 3 "${base}_export_templates.tpz" -o templates.tpz
 echo 'b8469c093e25fab3b78c8e3e12474cd962550116ba363eac7bb83adc9c730c78  templates.tpz'|sha256sum -c -
 unzip -joq templates.tpz 'templates/android*' -d "$HOME/.local/share/godot/export_templates/4.8.stable"
 rm templates.tpz
 sdkmanager 'platforms;android-36' 'build-tools;35.0.0' 'build-tools;36.1.0'
 cat >"$HOME/.config/godot/editor_settings-4.8.tres" <<SETTINGS
[gd_resource type="EditorSettings" format=3]

[resource]
export/android/android_sdk_path = "$ANDROID_HOME"
export/android/java_sdk_path = "$JAVA_HOME"
SETTINGS
fi
"$HOME/.local/bin/godot" --headless --editor --import
