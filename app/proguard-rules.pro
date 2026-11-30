-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# GeoLog data models & Room entities/DAOs
-keep class com.geolog.app.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# kotlinx.serialization
-keep,includedescriptorclasses class com.geolog.app.**$$serializer { *; }
-keepclassmembers class com.geolog.app.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# CameraX / Camera2Interop
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**
-dontwarn kotlinx.serialization.**
