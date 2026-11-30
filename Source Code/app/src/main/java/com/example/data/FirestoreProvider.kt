package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Resolves the configured Cloud Firestore database cleanly for both a brand-new Firebase Console
 * using the "(default)" database and any custom named Firestore database.
 */
object FirestoreProvider {
    fun get(context: Context): FirebaseFirestore {
        val configuredId = try {
            context.getString(R.string.firestore_database_id).trim()
        } catch (_: Exception) {
            ""
        }
        return if (configuredId.isBlank() || configuredId.equals("(default)", ignoreCase = true)) {
            FirebaseFirestore.getInstance()
        } else {
            FirebaseFirestore.getInstance(configuredId)
        }
    }
}
