package com.example

import android.app.Application
import android.util.Log
import com.example.core.NotificationHelper
import com.example.core.StartupCrashGuard

class VybApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        StartupCrashGuard.install(this)
        StartupCrashGuard.ensureFirebaseInitialized(this)
        runCatching {
            NotificationHelper.ensureChannels(this)
        }.onFailure { err ->
            Log.w("VybApplication", "Deferred notification channel setup: ${err.javaClass.simpleName}")
        }
    }
}
