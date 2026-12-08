# DHAMMA AUDIO PRO — R8 / ProGuard Rules

# Keep Room entities & generated implementations
-keep class com.dhammaaudiopro.data.local.** { *; }
-keep @androidx.room.Entity class * { *; }

# Keep Media3 Playback Service & Session callbacks
-keep class com.dhammaaudiopro.service.DhammaPlaybackService { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep WorkManager Download Worker
-keep class com.dhammaaudiopro.worker.AudioDownloadWorker { *; }

# Keep Kotlin coroutines metadata
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Avoid stripping optional Firebase classes
-dontwarn com.google.firebase.**
