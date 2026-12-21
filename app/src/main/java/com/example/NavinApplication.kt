package com.example

import android.app.Application
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

/**
 * Custom Application class guaranteeing Firebase is initialized before any
 * Activity, ViewModel, or Sign-In flow touches FirebaseAuth / Firestore / AI Logic.
 */
class NavinApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ensureFirebaseInitialized(this)
    }

    companion object {
        private const val TAG = "NavinApplication"

        private val REQUIRED_GOOGLE_SERVICES_STRINGS = listOf(
            "google_app_id",
            "google_api_key",
            "project_id"
        )

        /**
         * Ensures the default [FirebaseApp] exists for this process.
         * Returns true when Firebase is ready to use, false if Google Services
         * resources from app/google-services.json were not packaged into this build.
         */
        fun ensureFirebaseInitialized(context: Context): Boolean {
            val appContext = context.applicationContext ?: context
            if (FirebaseApp.getApps(appContext).isNotEmpty()) return true
            return try {
                val app = FirebaseApp.initializeApp(appContext)
                if (app != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
                    Log.i(TAG, "FirebaseApp initialized successfully.")
                    true
                } else {
                    val missing = missingGoogleServicesResources(appContext)
                    Log.e(
                        TAG,
                        "FirebaseApp.initializeApp returned null. Missing resources: " +
                            missing.joinToString(", ").ifBlank { "none detected" }
                    )
                    false
                }
            } catch (t: Throwable) {
                Log.e(TAG, "FirebaseApp initialization failed", t)
                false
            }
        }

        /**
         * Lists any required Firebase string resources missing from this APK's resources.
         */
        fun missingGoogleServicesResources(context: Context): List<String> {
            val appContext = context.applicationContext ?: context
            return REQUIRED_GOOGLE_SERVICES_STRINGS.filter { name ->
                val resId = appContext.resources.getIdentifier(name, "string", appContext.packageName)
                resId == 0 || runCatching { appContext.getString(resId).isBlank() }.getOrDefault(true)
            }
        }
    }
}
