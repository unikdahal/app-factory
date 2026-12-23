#!/usr/bin/env bash
# Distributable playtest. Build in a clean project with no advertising libraries.
set -eu
root="$PWD"
dest="$PWD/out"
mkdir -p "$dest/web"
work=${OFFLINE_DIR:-"$dest/offline"}
mkdir -p "$work"
touch "$dest/.gdignore"
cp -R art stories rules screens hands sound text world project.godot export_presets.cfg "$work/"
cd "$work"
sed -i '/^enabled=PackedStringArray/c enabled=PackedStringArray()' project.godot
sed -i -e "/gradle_build\/min_sdk=/d" -e "/gradle_build\/target_sdk=/d" export_presets.cfg
sed -i -e 's/^gradle_build\/use_gradle_build=true/gradle_build\/use_gradle_build=false/' -e 's/^architectures\/x86_64=true/architectures\/x86_64=false/' -e 's/^permissions\/internet=true/permissions\/internet=false/' -e 's/^package\/signed=true/package\/signed=false/' export_presets.cfg
godot --headless --editor --import
godot --headless --check-only --script screens/main.gd
godot --headless --export-release Android "$dest/phone-unsigned.apk"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
bin="$sdk/build-tools/36.1.0"
keystore="${XDG_DATA_HOME:-$HOME/.local/share}/godot/keystores/debug.keystore"
if ! [ -e "$keystore" ]; then
 mkdir -p "$(dirname "$keystore")"
 keytool -genkeypair -keystore "$keystore" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug"
fi
"$bin/zipalign" -P 16 -f 4 "$dest/phone-unsigned.apk" "$dest/phone-aligned.apk"
"$bin/apksigner" sign --ks "$keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$dest/Room-to-Rich.apk" "$dest/phone-aligned.apk"
"$bin/apksigner" verify "$dest/Room-to-Rich.apk"
"$bin/zipalign" -P 16 -c 4 "$dest/Room-to-Rich.apk"
"$bin/aapt" dump badging "$dest/Room-to-Rich.apk" > "$dest/phone-details.txt"
if grep -E 'INTERNET|AD_ID|BILLING' "$dest/phone-details.txt";then exit 1;fi
rm "$dest/phone-aligned.apk" "$dest/phone-unsigned.apk"
if [[ "${WEB:-no}" == "yes" ]]; then
 godot --headless --export-release Web "$dest/web/index.html"
 mv "$dest/web/index.html" "$dest/web/game.html"
 python3 "$root/tools/web-load.py" "$dest/web/game.html"
 cp "$root/tools/web-frame.html" "$dest/web/index.html"
fi
