package com.example.core.services

/**
 * Firebase configuration status for Navin App (Phase 2).
 *
 * - Provisioned named Firestore database configured via R.string.firestore_database_id.
 * - Zero-trust rules enforced per authenticated user under /users/{userId}/...
 * - Authentication: Google Sign-In via Jetpack Credential Manager exclusively.
 */
object FirebaseConfig {
    const val PHASE_1_CONNECTED = false
    const val PHASE_2_CONNECTED = true
    const val AUTH_REQUIRED = true
    const val PUBLIC_READ_WRITE_ALLOWED = false
}
