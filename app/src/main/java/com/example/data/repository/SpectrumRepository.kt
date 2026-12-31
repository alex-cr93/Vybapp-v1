package com.example.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.R
import com.example.core.EncodedMediaPayload
import com.example.core.MediaUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.SpectrumMemory
import com.example.data.model.SpectrumMemoryType
import com.example.data.model.SpectrumTimelineLogic
import com.example.data.model.SpectrumVisibility
import com.example.reactions.ReactionCatalog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SpectrumRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val inFlightMediaDownloads = ConcurrentHashMap<String, CompletableDeferred<Result<File>>>()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión para usar Espectro VYB.")

    fun observeOwnMemories(ownerUid: String, year: Int): Flow<List<SpectrumMemory>> = flow {
        val activeUid = requireUserId()
        require(ownerUid.isNotBlank())
        emitAll(
            db.collection(COLLECTION_MEMORIES)
                .whereEqualTo("ownerId", ownerUid)
                .whereEqualTo("year", year)
                .limit(MAX_MEMORIES_PER_YEAR)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SpectrumMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SpectrumMemory>({ it.dateKey }, { it.createdAt?.seconds ?: 0L }))
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    if (auth.currentUser?.uid == activeUid && error is Exception) {
                        handleFirestoreError(error, OperationType.LIST, COLLECTION_MEMORIES)
                    }
                    throw error
                }
        )
    }

    fun observeVisitorMemories(
        ownerUid: String,
        viewerUid: String,
        year: Int
    ): Flow<List<SpectrumMemory>> = flow {
        val activeUid = requireUserId()
        if (ownerUid == viewerUid) {
            emitAll(observeOwnMemories(ownerUid, year))
            return@flow
        }
        val publicFlow = db.collection(COLLECTION_MEMORIES)
            .whereEqualTo("ownerId", ownerUid)
            .whereEqualTo("year", year)
            .whereEqualTo("visibility", SpectrumVisibility.PUBLIC.key)
            .limit(MAX_MEMORIES_PER_YEAR)
            .snapshots()
            .map { snap ->
                snap.toObjects(SpectrumMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                if (auth.currentUser?.uid == activeUid && error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, COLLECTION_MEMORIES)
                }
                emit(emptyList())
            }

        val closeCircleFlow = db.collection(COLLECTION_MEMORIES)
            .whereEqualTo("ownerId", ownerUid)
            .whereEqualTo("year", year)
            .whereEqualTo("visibility", SpectrumVisibility.CLOSE_CIRCLE.key)
            .whereArrayContains("allowedUids", viewerUid)
            .limit(MAX_MEMORIES_PER_YEAR)
            .snapshots()
            .map { snap ->
                snap.toObjects(SpectrumMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }

        emitAll(
            combine(publicFlow, closeCircleFlow) { pub, circle ->
                (pub + circle)
                    .distinctBy { it.id }
                    .sortedWith(compareBy<SpectrumMemory>({ it.dateKey }, { it.createdAt?.seconds ?: 0L }))
            }
        )
    }

    suspend fun createMemory(
        type: SpectrumMemoryType,
        media: EncodedMediaPayload,
        year: Int,
        month: Int,
        day: Int,
        visibility: SpectrumVisibility,
        closeCircleUids: List<String>,
        durationSec: Int,
        caption: String?,
        chapterTitle: String?,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val allowedUids = buildAllowedUids(uid, visibility, closeCircleUids)
            val mediaId = uploadChunkedMedia(
                payload = media,
                scope = visibility.mediaScope,
                allowedUids = allowedUids,
                onProgress = { onProgress(0.25f + it * 0.65f) }
            ).getOrThrow()

            val previewBytes = MediaUtils.decodeBase64DataUri(media.previewDataUri)
            val previewBitmap = previewBytes?.let {
                runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull()
            }
            val dominantArgb = SpectrumTimelineLogic.extractDominantColorArgb(
                bitmap = previewBitmap,
                fallbackArgb = type.accentArgb
            )
            runCatching { previewBitmap?.recycle() }

            val safeYear = year.coerceIn(SpectrumTimelineLogic.MIN_YEAR, SpectrumTimelineLogic.MAX_YEAR)
            val safeMonth = month.coerceIn(1, 12)
            val safeDay = day.coerceIn(1, 31)
            val dateKey = SpectrumTimelineLogic.formatDateKey(safeYear, safeMonth, safeDay)
            val memoryRef = db.collection(COLLECTION_MEMORIES).document()

            val payload = linkedMapOf<String, Any?>(
                "ownerId" to uid,
                "year" to safeYear,
                "month" to safeMonth,
                "day" to safeDay,
                "dateKey" to dateKey,
                "type" to type.key,
                "visibility" to visibility.key,
                "allowedUids" to allowedUids,
                "mediaId" to mediaId,
                "previewDataUri" to media.previewDataUri?.take(290_000),
                "dominantColorHex" to dominantArgb,
                "durationSec" to durationSec.coerceIn(0, 600),
                "caption" to caption?.trim()?.take(220)?.takeIf { it.isNotBlank() },
                "chapterTitle" to chapterTitle?.trim()?.take(60)?.takeIf { it.isNotBlank() },
                "viewCount" to 0L,
                "viewerUids" to emptyList<String>(),
                "reactions" to emptyMap<String, List<String>>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            memoryRef.set(payload).await()
            onProgress(1f)
            Result.success(memoryRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, COLLECTION_MEMORIES)
            Result.failure(e)
        }
    }

    suspend fun updateMemoryMetadata(
        memory: SpectrumMemory,
        visibility: SpectrumVisibility,
        closeCircleUids: List<String>,
        caption: String?,
        chapterTitle: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (memory.ownerId != uid) return Result.failure(IllegalAccessException("Sin permisos"))
        return try {
            val allowedUids = buildAllowedUids(uid, visibility, closeCircleUids)
            val updates = mapOf<String, Any?>(
                "visibility" to visibility.key,
                "allowedUids" to allowedUids,
                "caption" to (caption?.trim()?.take(220) ?: ""),
                "chapterTitle" to (chapterTitle?.trim()?.take(60) ?: ""),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_MEMORIES).document(memory.id).update(updates).await()
            if (!memory.mediaId.isNullOrBlank()) {
                updateMediaAccess(memory.mediaId, visibility.mediaScope, allowedUids)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_MEMORIES/${memory.id}")
            Result.failure(e)
        }
    }

    suspend fun syncCloseCircleUids(closeCircleUids: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val cleanFriends = closeCircleUids
                .map { it.trim() }
                .filter { it.isNotBlank() && it != uid }
                .distinct()
                .take(49)

            db.collection("users_private").document(uid)
                .update(
                    mapOf(
                        "closeCircleUids" to cleanFriends,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            val allowedUids = buildAllowedUids(uid, SpectrumVisibility.CLOSE_CIRCLE, cleanFriends)
            val circleSnap = db.collection(COLLECTION_MEMORIES)
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("visibility", SpectrumVisibility.CLOSE_CIRCLE.key)
                .limit(MAX_MEMORIES_PER_YEAR)
                .get()
                .await()

            circleSnap.documents.forEach { doc ->
                runCatching {
                    doc.reference.update(
                        mapOf(
                            "allowedUids" to allowedUids,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val mediaId = doc.getString("mediaId")
                    if (!mediaId.isNullOrBlank()) {
                        updateMediaAccess(mediaId, SpectrumVisibility.CLOSE_CIRCLE.mediaScope, allowedUids)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memory: SpectrumMemory): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (memory.ownerId != uid) return Result.failure(IllegalAccessException("Sin permisos"))
        return try {
            db.collection(COLLECTION_MEMORIES).document(memory.id).delete().await()
            if (!memory.mediaId.isNullOrBlank()) {
                deleteChunkedMedia(memory.mediaId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_MEMORIES/${memory.id}")
            Result.failure(e)
        }
    }

    suspend fun incrementViewCount(memoryId: String) {
        val viewerUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (memoryId.isBlank()) return
        try {
            val ref = db.collection(COLLECTION_MEMORIES).document(memoryId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction null
                val ownerId = snap.getString("ownerId").orEmpty()
                if (viewerUid == ownerId) return@runTransaction null
                val current = snap.getLong("viewCount") ?: 0L
                val existingViewers = (snap.get("viewerUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() }
                    ?.distinct()
                    .orEmpty()
                if (viewerUid in existingViewers || existingViewers.size >= 500) {
                    return@runTransaction null
                }

                val updates = linkedMapOf<String, Any>(
                    "viewCount" to (current + 1L),
                    "viewerUids" to (existingViewers + viewerUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(ref, updates)
                null
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking view telemetry
        }
    }

    suspend fun toggleReaction(memoryId: String, reactionKey: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (memoryId.isBlank() || !ReactionCatalog.isValidKey(reactionKey)) {
            return Result.failure(IllegalArgumentException("Reacción no válida"))
        }
        return try {
            val ref = db.collection(COLLECTION_MEMORIES).document(memoryId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction null
                @Suppress("UNCHECKED_CAST")
                val rawMap = snap.get("reactions") as? Map<String, Any?> ?: emptyMap()
                val nextMap = linkedMapOf<String, List<String>>()
                rawMap.forEach { (k, v) ->
                    if (ReactionCatalog.isValidKey(k)) {
                        val list = (v as? List<*>)?.mapNotNull { it as? String }?.distinct()?.take(50) ?: emptyList()
                        if (list.isNotEmpty()) nextMap[k] = list
                    }
                }
                val previousKey = nextMap.entries.firstOrNull { uid in it.value }?.key
                val updates = linkedMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (previousKey == reactionKey) {
                    val remaining = (nextMap[reactionKey] ?: emptyList()).filter { it != uid }
                    updates["reactions.$reactionKey"] = remaining
                } else {
                    if (previousKey != null) {
                        val remainingPrev = (nextMap[previousKey] ?: emptyList()).filter { it != uid }
                        updates["reactions.$previousKey"] = remainingPrev
                    }
                    val targetList = ((nextMap[reactionKey] ?: emptyList()).filter { it != uid } + uid).take(50)
                    updates["reactions.$reactionKey"] = targetList
                }
                tx.update(ref, updates)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_MEMORIES/$memoryId")
            Result.failure(e)
        }
    }

    suspend fun loadMediaFile(context: Context, mediaId: String): Result<File> {
        if (mediaId.isBlank()) return Result.failure(IllegalArgumentException("MediaId vacío"))
        findCachedMediaFile(context, mediaId)?.let { return Result.success(it) }

        val existing = inFlightMediaDownloads[mediaId]
        if (existing != null) return existing.await()

        val deferred = CompletableDeferred<Result<File>>()
        val raced = inFlightMediaDownloads.putIfAbsent(mediaId, deferred)
        if (raced != null) return raced.await()

        try {
            val result = downloadChunkedMedia(mediaId).mapCatching { (mimeType, bytes) ->
                MediaUtils.writeTempMediaFile(
                    context = context.applicationContext,
                    mediaId = mediaId,
                    mimeType = mimeType,
                    bytes = bytes
                )
            }
            deferred.complete(result)
            return result
        } catch (e: CancellationException) {
            deferred.cancel(e)
            throw e
        } catch (e: Exception) {
            val failure = Result.failure<File>(e)
            deferred.complete(failure)
            return failure
        } finally {
            inFlightMediaDownloads.remove(mediaId, deferred)
        }
    }

    private fun findCachedMediaFile(context: Context, mediaId: String): File? {
        val dir = context.applicationContext.cacheDir
        val safeId = com.example.core.SecurityValidators.sanitizeMediaId(mediaId)
        val prefix = "vyb_media_${safeId}."
        return dir.listFiles()?.firstOrNull { it.isFile && it.name.startsWith(prefix) && it.length() > 0L }
    }

    private fun buildAllowedUids(
        ownerUid: String,
        visibility: SpectrumVisibility,
        closeCircleUids: List<String>
    ): List<String> = when (visibility) {
        SpectrumVisibility.PRIVATE -> listOf(ownerUid)
        SpectrumVisibility.PUBLIC -> listOf(ownerUid)
        SpectrumVisibility.CLOSE_CIRCLE -> (listOf(ownerUid) + closeCircleUids)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(50)
    }

    private suspend fun uploadChunkedMedia(
        payload: EncodedMediaPayload,
        scope: String,
        allowedUids: List<String>,
        onProgress: (Float) -> Unit
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val mediaId = "spec_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        return try {
            val bytes = payload.fullBytes
            val chunkSize = MediaUtils.CHUNK_SIZE_BYTES
            val totalChunks = ((bytes.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)
            val meta = mapOf(
                "ownerId" to uid,
                "mimeType" to payload.mimeType.take(80).ifBlank { "application/octet-stream" },
                "totalChunks" to totalChunks,
                "totalBytes" to bytes.size,
                "scope" to scope,
                "allowedUids" to allowedUids.take(50),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("vybmedia_files").document(mediaId).set(meta).await()
            for (i in 0 until totalChunks) {
                val start = i * chunkSize
                val end = minOf(start + chunkSize, bytes.size)
                val slice = bytes.copyOfRange(start, end)
                val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)
                val chunkDoc = mapOf(
                    "ownerId" to uid,
                    "scope" to scope,
                    "allowedUids" to allowedUids.take(50),
                    "chunkIndex" to i,
                    "dataBase64" to b64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("vybmedia_files").document(mediaId)
                    .collection("chunks").document("chunk_$i").set(chunkDoc).await()
                onProgress((i + 1).toFloat() / totalChunks.toFloat())
            }
            Result.success(mediaId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "vybmedia_files/$mediaId")
            Result.failure(e)
        }
    }

    private suspend fun updateMediaAccess(
        mediaId: String,
        scope: String,
        allowedUids: List<String>
    ) {
        try {
            val metaRef = db.collection("vybmedia_files").document(mediaId)
            val metaSnap = metaRef.get().await()
            if (!metaSnap.exists()) return
            val totalChunks = (metaSnap.getLong("totalChunks") ?: 0L).toInt().coerceIn(0, 40)
            val batch = db.batch()
            val updateMap = mapOf(
                "scope" to scope,
                "allowedUids" to allowedUids.take(50)
            )
            batch.update(metaRef, updateMap)
            for (i in 0 until totalChunks) {
                batch.update(metaRef.collection("chunks").document("chunk_$i"), updateMap)
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort sync
        }
    }

    private suspend fun downloadChunkedMedia(mediaId: String): Result<Pair<String, ByteArray>> {
        return try {
            val metaRef = db.collection("vybmedia_files").document(mediaId)
            val metaSnap = metaRef.get().await()
            if (!metaSnap.exists()) {
                return Result.failure(IllegalStateException("Archivo multimedia no encontrado."))
            }
            val mimeType = metaSnap.getString("mimeType") ?: "image/jpeg"
            val totalChunks = (metaSnap.getLong("totalChunks") ?: 0L).toInt().coerceIn(0, 40)
            val out = ByteArrayOutputStream()
            coroutineScope {
                (0 until totalChunks).chunked(6).forEach { window ->
                    val chunkBytes = window.map { idx ->
                        async {
                            val chunkSnap = metaRef.collection("chunks").document("chunk_$idx").get().await()
                            chunkSnap.getString("dataBase64")?.let { Base64.decode(it, Base64.DEFAULT) }
                        }
                    }.awaitAll()
                    chunkBytes.forEach { bytes ->
                        if (bytes != null) out.write(bytes)
                    }
                }
            }
            Result.success(mimeType to out.toByteArray())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "vybmedia_files/$mediaId")
            Result.failure(e)
        }
    }

    private suspend fun deleteChunkedMedia(mediaId: String) {
        try {
            val metaRef = db.collection("vybmedia_files").document(mediaId)
            val metaSnap = metaRef.get().await()
            if (!metaSnap.exists()) return
            val totalChunks = (metaSnap.getLong("totalChunks") ?: 0L).toInt().coerceIn(0, 40)
            val batch = db.batch()
            for (i in 0 until totalChunks) {
                batch.delete(metaRef.collection("chunks").document("chunk_$i"))
            }
            batch.delete(metaRef)
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    companion object {
        const val COLLECTION_MEMORIES = "spectrum_memories"
        const val MAX_MEMORIES_PER_YEAR = 200L
    }
}
