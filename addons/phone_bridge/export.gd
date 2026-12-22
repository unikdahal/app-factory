@tool
extends EditorExportPlugin
## Puts the small Java class into the Android build and tells the engine about it.

const SOURCE := "res://addons/phone_bridge/PhoneBridge.java"
const TARGET := "res://android/build/src/main/java/com/inkfernstudio/bridge/PhoneBridge.java"


func _get_name() -> String:
	return "PhoneBridge"


func _supports_platform(platform: EditorExportPlatform) -> bool:
	return platform is EditorExportPlatformAndroid


func _export_begin(features: PackedStringArray, _debug: bool, _path: String, _flags: int) -> void:
	if features.has("android"):
		DirAccess.make_dir_recursive_absolute(TARGET.get_base_dir())
		var file := FileAccess.open(TARGET, FileAccess.WRITE)
		file.store_string(FileAccess.get_file_as_string(SOURCE))


func _get_android_manifest_application_element_contents(_platform: EditorExportPlatform, _debug: bool) -> String:
	return "\t\t<meta-data android:name=\"org.godotengine.plugin.v2.PhoneBridge\" android:value=\"com.inkfernstudio.bridge.PhoneBridge\" />\n"
