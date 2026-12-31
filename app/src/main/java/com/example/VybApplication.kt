package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.os.Build
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.core.BitmapMemoryCache
import com.example.core.FirebaseInitStatus
import com.example.core.NotificationHelper
import com.example.core.StartupCrashGuard
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class VybApplication : Application(), ImageLoaderFactory {

    private val appIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        StartupCrashGuard.install(this)
        val firebaseStatus = StartupCrashGuard.ensureFirebaseInitialized(this)
        if (firebaseStatus is FirebaseInitStatus.Ready) {
            configureFirestorePersistentCache()
        }
        runCatching {
            NotificationHelper.ensureChannels(this)
        }.onFailure { err ->
            Log.w("VybApplication", "Deferred notification channel setup: ${err.javaClass.simpleName}")
        }
        // Defer disk cache eviction off the synchronous cold-start critical path
        appIoScope.launch {
            runCatching {
                BitmapMemoryCache.trimDiskMediaCache(cacheDir)
            }.onFailure { err ->
                Log.w("VybApplication", "Deferred disk cache trim skipped: ${err.javaClass.simpleName}")
            }
        }
    }

    private fun configureFirestorePersistentCache() {
        runCatching {
            val dbId = getString(R.string.firestore_database_id)
            if (dbId.isNotBlank()) {
                val db = FirebaseFirestore.getInstance(dbId)
                val cacheSettings = PersistentCacheSettings.newBuilder()
                    .setSizeBytes(100L * 1024L * 1024L) // 100 MB offline-first disk cache
                    .build()
                db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(cacheSettings)
                    .build()
            }
        }.onFailure { err ->
            Log.w("VybApplication", "Firestore cache settings already initialized: ${err.javaClass.simpleName}")
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "vyb_image_cache"))
                    .maxSizeBytes(80L * 1024L * 1024L)
                    .build()
            }
            .crossfade(160)
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .build()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                BitmapMemoryCache.clearMemory()
                runCatching { imageLoader.memoryCache?.clear() }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                BitmapMemoryCache.trimMemory(keepRatio = 0.4f)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> {
                BitmapMemoryCache.trimMemory(keepRatio = 0.7f)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        BitmapMemoryCache.clearMemory()
        runCatching { imageLoader.memoryCache?.clear() }
    }
}
