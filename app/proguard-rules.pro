# Keep Kotlin serialization metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.omoide.app.**$$serializer { *; }
-keepclassmembers class com.omoide.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.omoide.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room & FTS
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
