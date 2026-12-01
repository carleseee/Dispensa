package com.carlese.dispensa.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Per-user Gemini API key. Stored in the user's private Firestore subcollection,
 * which is readable only by that authenticated Google account. It is never
 * written to the house or shared with other members.
 */
object GeminiKeyStore {
    private const val COLLECTION = "users"
    private const val PRIVATE = "private"
    private const val DOC = "gemini"

    private fun ref(db: FirebaseFirestore, uid: String) =
        db.collection(COLLECTION).document(uid).collection(PRIVATE).document(DOC)

    suspend fun load(uid: String, db: FirebaseFirestore = FirebaseFirestore.getInstance()): String? =
        runCatching {
            ref(db, uid).get().await().getString("apiKey")
        }.getOrNull()?.takeIf { it.isNotBlank() }

    suspend fun save(uid: String, apiKey: String, db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
        ref(db, uid).set(mapOf("apiKey" to apiKey.trim())).await()
    }
}
