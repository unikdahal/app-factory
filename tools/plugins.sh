#!/usr/bin/env bash
set -eu
dest=${1:-"$(mktemp -d)"}
base=https://github.com/poingstudios/godot-admob-plugin/releases/download/v5.1.0
get_plugin(){
  if ! [ -f "$dest/$1.zip" ];then curl -fLsS --retry 3 "$2" -o "$dest/$1.zip"; fi
  echo "$3  $dest/$1.zip"|sha256sum -c -
}
get_plugin billing https://github.com/godot-sdk-integrations/godot-google-play-billing/releases/download/3.3.0/godot-google-play-billing.zip 20d75623d6f337f08d8283c83098b73678d5f575e39247af5a8eb80588b18568
get_plugin admob $base/poing-godot-admob-v5.1.0.zip 8c53ff52719edf6a81cc7d32a9cdaad2d9e11693c85faca25008a1c19355726f
get_plugin android-plugin $base/android-template-v4.8.0.zip f7fdf644d50c0e231d8f02ae044057e489d0bcafcf50e908a4858477e7ee05ee
unzip -oq "$dest/billing.zip" -d addons/
unzip -oq "$dest/admob.zip" 'poing-godot-admob/addons/*' -d "$dest"
cp -R "$dest/poing-godot-admob/addons/admob" addons/
unzip -oq "$dest/android-plugin.zip" -d addons/admob/android/bin/
# Android-only project. Skip Poing's automatic iOS binary download in headless CI.
sed -i 's/if not PluginVersion.is_ios_installed:/if ProjectSettings.get_setting("admob\/general\/ios\/enabled", true) and not PluginVersion.is_ios_installed:/' addons/admob/internal/services/network/binary_installer.gd
grep -q 'billing-ktx:9.1.0' addons/GodotGooglePlayBilling/export_plugin.gd
