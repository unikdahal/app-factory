# The ads software brings in WorkManager and Room, which create these classes by name.
# Their own rules keep the classes but not the constructors, so without this the release build crashes when it opens.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
