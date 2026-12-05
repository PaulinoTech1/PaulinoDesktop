# Keep Android entry points declared in AndroidManifest.xml
-keep public class com.paulinotech.paulinodesktop.MainActivity
-keep public class com.paulinotech.paulinodesktop.DesktopNotificationListener
-keep public class com.paulinotech.paulinodesktop.SessionActionReceiver

# Keep Kotlin coroutines and DataStore preferences reflection/serialization intact
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Preserve enum values() / valueOf() used by ThemeMode, DesktopWallpaper, TierChoice, FileSort
-keepclassmembers enum com.paulinotech.paulinodesktop.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Optional ML Kit / AICore classes may reference platform APIs dynamically
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
