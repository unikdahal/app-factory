#!/usr/bin/env bash
# Puts the ads and shop plugins into a copy of the project, with a small scene that tries both.
set -euo pipefail
cd "$(dirname "$0")/../.."
tools/fetch.sh admob /tmp/admob
cp -r /tmp/admob/platforms/godot_editor/addons/admob addons/admob
rm -rf addons/admob/csharp
mkdir -p addons/admob/android/bin addons/admob/ios/bin
tools/fetch.sh admob-android /tmp/admob-android.zip
unzip -q -o /tmp/admob-android.zip -d addons/admob/android/bin
echo 'const VERSION := "5.1.0"' > addons/admob/ios/bin/package.gd
tools/fetch.sh billing /tmp/billing.zip || { echo "::error title=Billing files::$(gh release view 3.3.0 -R godot-sdk-integrations/godot-google-play-billing --json assets --jq '[.assets[].name]|join(" ")')"; exit 1; }
unzip -q -o /tmp/billing.zip -d /tmp/billing
folder=$(dirname "$(find /tmp/billing -name plugin.cfg | head -1)")
mkdir -p addons/GodotGooglePlayBilling && cp -r "$folder"/. addons/GodotGooglePlayBilling/
find addons/admob/android addons/GodotGooglePlayBilling -maxdepth 3 | head -40
cp tools/proof/proof.gd.txt proof.gd
printf '[gd_scene load_steps=2 format=3]\n\n[ext_resource type="Script" path="res://proof.gd" id="1"]\n\n[node name="Proof" type="Node"]\nscript = ExtResource("1")\n' > proof.tscn
sed -i 's|run/main_scene=.*|run/main_scene="res://proof.tscn"|; s|enabled=PackedStringArray(.*|enabled=PackedStringArray("res://addons/phone_bridge/plugin.cfg", "res://addons/admob/plugin.cfg", "res://addons/GodotGooglePlayBilling/plugin.cfg")|' project.godot
