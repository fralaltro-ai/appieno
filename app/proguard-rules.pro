# KeepRoom entities, DAOs and generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature, AnnotationDefault, InnerClasses, EnclosingMethod
-keepattributes *Annotation*

# MapLibre Native Android
-keep class org.maplibre.android.** { *; }
-keep interface org.maplibre.android.** { *; }
-keep class org.maplibre.geojson.** { *; }
-dontwarn org.maplibre.android.**
-dontwarn com.google.gson.**

# Strip verbose debug logs in release builds (prevents accidental GPS/data logs)
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# Keep Kotlin metadata for coroutines/Room reflection
-keep class kotlin.Metadata { *; }
-keepclassmembers class io.github.fralaltro_ai.appieno.domain.model.** { *; }
