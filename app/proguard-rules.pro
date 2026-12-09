# Dhamma Audio Pro - Release R8 / ProGuard keep rules

# Keep Room Entities, DAOs, and domain models
-keep class com.dhammaaudiopro.data.local.** { *; }
-keep class com.dhammaaudiopro.data.model.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <methods>;
}

# Keep Media3 Playback Service
-keep class com.dhammaaudiopro.service.DhammaPlaybackService { *; }
-keepclassmembers class * extends androidx.media3.session.MediaSessionService { *; }

# Keep WorkManager Download Worker
-keep class com.dhammaaudiopro.worker.AudioDownloadWorker { *; }

# Jsoup HTML parser
-keeppackagenames org.jsoup.nodes
-dontwarn org.jsoup.**

# Coil image loader
-dontwarn coil.**
-dontwarn okhttp3.**
