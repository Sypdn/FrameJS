# Keep Room classes and generated code
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep Gson models and serialization
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.syaepuddin.framejs.data.model.** { *; }
-keep class com.syaepuddin.framejs.data.local.** { *; }

# Keep WebInterface / JavascriptInterface annotations
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep MediaCodec and Surface callbacks
-keepclassmembers class * {
    *** onFrameAvailable(...);
}
