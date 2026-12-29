package com.example.data.repository

import android.util.Log
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.PublicUser
import com.example.data.model.VybNote
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.Date

private const val VYB_NOTE_TAG = "VybNoteRepository"
private const val VYB_NOTE_TTL_MS = 24L * 60L * 60L * 1000L

/**
 * Repository for 24-hour ephemeral "Notas VYB" displayed in the horizontal bubble strip above Chats.
 * Mirrors the contacts-only visibility guarantees enforced by `/vyb_notes/{userId}` in firestore.rules.
 */
class VybNoteRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    fun observeActiveNotesForAuthors(authorUids: Set<String>): Flow<List<VybNote>> {
        val uniqueIds = authorUids.filter { it.isNotBlank() }.distinct().take(40)
        if (uniqueIds.isEmpty()) return flowOf(emptyList())

        val docFlows = uniqueIds.map { uid ->
            callbackFlow {
                val registration = db.collection("vyb_notes")
                    .document(uid)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            Log.w(VYB_NOTE_TAG, "Error observing vyb_notes/$uid: ${error.message}")
                            trySend(null)
                            return@addSnapshotListener
                        }
                        val note = if (snap != null && snap.exists()) {
                            runCatching { snap.toObject(VybNote::class.java) }
                                .getOrNull()
                                ?.takeIf { it.isActive(System.currentTimeMillis()) }
                        } else {
                            null
                        }
                        trySend(note)
                    }
                awaitClose { registration.remove() }
            }
        }

        return combine(docFlows) { items ->
            items.filterNotNull()
                .distinctBy { it.userId.ifBlank { it.id } }
                .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }
    }

    suspend fun publishNote(
        author: PublicUser,
        text: String,
        moodEmoji: String? = null,
        musicTrackLabel: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val cleanText = text.trim().take(80)
            require(cleanText.isNotBlank()) { "Escribe una nota breve para compartir." }
            val safeName = author.displayName.trim().ifBlank { "Usuario VYB" }.take(60)
            val safeUsername = author.username.trim().ifBlank { "vyb_user" }
                .let { if (it.length < 3) it.padEnd(3, '_') else it }
                .take(30)
            val safeAvatar = author.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200_000 }
            val safeMood = moodEmoji?.trim()?.take(16)?.takeIf { it.isNotBlank() }
            val safeMusic = musicTrackLabel?.trim()?.take(100)?.takeIf { it.isNotBlank() }
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + VYB_NOTE_TTL_MS))

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("authorName", safeName)
                put("authorUsername", safeUsername)
                if (safeAvatar != null) put("authorAvatarUrl", safeAvatar)
                put("text", cleanText)
                if (safeMood != null) put("moodEmoji", safeMood)
                if (safeMusic != null) put("musicTrackLabel", safeMusic)
                put("reactions", emptyMap<String, List<String>>())
                put("expiresAt", expiresAt)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            db.collection("vyb_notes").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "vyb_notes/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteOwnNote(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            db.collection("vyb_notes").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "vyb_notes/$uid")
            Result.failure(e)
        }
    }

    suspend fun toggleNoteReaction(note: VybNote, reactionKey: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val targetUid = note.userId.ifBlank { note.id }
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Nota inválida"))
        return try {
            val updated = FeedRepository.computeUpdatedPostReactions(
                existing = note.reactions,
                uid = uid,
                reactionKey = reactionKey
            )
            db.collection("vyb_notes").document(targetUid)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "vyb_notes/$targetUid")
            Result.failure(e)
        }
    }
}
