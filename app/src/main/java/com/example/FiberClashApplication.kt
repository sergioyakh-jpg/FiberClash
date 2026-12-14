package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class FiberClashApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ensureFirebaseInitialized()
    }

    fun ensureFirebaseInitialized() {
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { e ->
            Log.w("FiberClashApplication", "Firebase initialization deferred or unavailable", e)
        }
    }
}
