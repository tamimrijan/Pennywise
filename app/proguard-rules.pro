# Keep stack-trace line numbers for clean crash triage
-keepattributes SourceFile,LineNumberTable

# Strip verbose/debug/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# R8 full mode (AGP 9+) strips no-arg constructors on RoomDatabase / WorkDatabase_Impl,
# which causes WorkManagerInitializer to crash on app startup. Keep them explicitly.
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * implements androidx.startup.Initializer {
    public <init>();
}
