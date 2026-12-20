package com.example.core.services

/**
 * Phase 1 Firebase-Ready Architecture Contract for Navin App.
 *
 * STRICT SECURITY RULES (DO NOT deploy unrestricted public read/write rules):
 *
 *   rules_version = '2';
 *   service cloud.firestore {
 *     match /databases/{database}/documents {
 *       match /users/{userId} {
 *         allow read, write: if request.auth != null && request.auth.uid == userId;
 *       }
 *       match /users/{userId}/{collection=**} {
 *         allow read, write: if request.auth != null && request.auth.uid == userId;
 *       }
 *       match /syllabus/{docId} {
 *         allow read: if request.auth != null;
 *         allow write: if false; // Admin/server-only writes
 *       }
 *       match /{document=**} {
 *         allow read, write: if false; // Default deny all
 *       }
 *     }
 *   }
 *
 * Phase 2 will activate authenticated user-scoped persistence behind Google Sign-In.
 * No live database reads or writes occur in Phase 1.
 */
object FirebaseConfig {
    const val PHASE_1_CONNECTED = false
    const val AUTH_REQUIRED = true
    const val PUBLIC_READ_WRITE_ALLOWED = false
}
