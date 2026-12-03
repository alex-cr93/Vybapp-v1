package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.FirebaseInitStatus
import com.example.core.NotificationHelper
import com.example.core.StartupCrashGuard
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import java.io.File

class VybApplication : Application(), ImageLoaderFactory {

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
}
