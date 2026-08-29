package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.Flashcard
import com.example.data.local.StudyNote
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth: FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (e: Exception) {
        null
    }

    val currentUser: FirebaseUser?
        get() = try { auth?.currentUser } catch (e: Exception) { null }

    val authState: Flow<FirebaseUser?> = callbackFlow {
        if (auth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { fAuth ->
            trySend(fAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun signOut() {
        try {
            auth?.signOut()
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error signing out", e)
        }
    }
}

class FirestoreRepository {
    private val db: FirebaseFirestore? = try {
        FirebaseFirestore.getInstance()
    } catch (e: Exception) {
        null
    }

    suspend fun syncNote(userId: String, note: StudyNote): Boolean {
        if (db == null) return false
        return try {
            val noteMap = hashMapOf(
                "id" to note.id,
                "title" to note.title,
                "content" to note.content,
                "summary" to note.summary,
                "category" to note.category,
                "tags" to note.tags,
                "timestamp" to note.timestamp,
                "isFavorite" to note.isFavorite,
                "aiGenerated" to note.aiGenerated,
                "thinkingTrace" to note.thinkingTrace
            )
            db.collection("users")
                .document(userId)
                .collection("notes")
                .document(note.id.toString())
                .set(noteMap, SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e("FirestoreRepository", "Sync failed: ${e.message}")
            false
        }
    }

    suspend fun syncFlashcards(userId: String, deckName: String, cards: List<Flashcard>): Boolean {
        if (db == null) return false
        return try {
            val batch = db.batch()
            cards.forEach { card ->
                val docRef = db.collection("users")
                    .document(userId)
                    .collection("flashcards")
                    .document(card.id.toString())
                val cardMap = hashMapOf(
                    "deckName" to card.deckName,
                    "question" to card.question,
                    "answer" to card.answer,
                    "difficulty" to card.difficulty,
                    "reviewCount" to card.reviewCount,
                    "lastReviewed" to card.lastReviewed
                )
                batch.set(docRef, cardMap, SetOptions.merge())
            }
            batch.commit().await()
            true
        } catch (e: Exception) {
            Log.e("FirestoreRepository", "Flashcard sync failed: ${e.message}")
            false
        }
    }
}
