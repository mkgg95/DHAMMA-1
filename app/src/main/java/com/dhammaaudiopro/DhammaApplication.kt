package com.dhammaaudiopro

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

object LowRamProfile {
    @Volatile
    private var cachedIsLowRam: Boolean? = null

    fun isLowRamDevice(context: Context): Boolean {
        cachedIsLowRam?.let { return it }
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val low = am == null || am.isLowRamDevice || am.memoryClass <= 192
        cachedIsLowRam = low
        return low
    }
}

class DhammaApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memClassMb = am?.memoryClass ?: 0
        val lowRam = LowRamProfile.isLowRamDevice(this)
        val memPercent = if (lowRam) 0.10 else 0.18
        val diskBytes = if (lowRam) 32L * 1024L * 1024L else 64L * 1024L * 1024L

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .apply {
                        if (memClassMb > 0) {
                            maxSizePercent(memPercent)
                        } else {
                            maxSizeBytes(if (lowRam) 12 * 1024 * 1024 else 24 * 1024 * 1024)
                        }
                    }
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(diskBytes)
                    .build()
            }
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }
}
