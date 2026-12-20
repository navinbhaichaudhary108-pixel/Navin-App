package com.example.core.firebase

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Provides the provisioned named Firestore database instance for Navin App.
 * Always passes R.string.firestore_database_id explicitly.
 */
object FirebaseProvider {
    @Volatile
    private var cachedDb: FirebaseFirestore? = null

    fun firestore(context: Context): FirebaseFirestore {
        cachedDb?.let { return it }
        return synchronized(this) {
            cachedDb ?: run {
                val appContext = context.applicationContext ?: context
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    FirebaseApp.initializeApp(appContext)
                }
                val databaseId = appContext.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(databaseId).also { cachedDb = it }
            }
        }
    }
}
