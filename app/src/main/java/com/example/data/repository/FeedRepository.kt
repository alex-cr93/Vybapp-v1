package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.R
import com.example.core.EncodedMediaPayload
import com.example.core.MediaUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicUser
import com.example.data.model.Story
import com.example.reactions.ReactionCatalog
import com.google.firebase.Timestamp
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.Date
import java.util.UUID

class FeedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Debes iniciar sesión.")

    private fun prioritizeAndCapAuthors(authorIds: List<String>, effectiveUid: String): List<String> {
        val distinct = authorIds.filter { it.isNotBlank() }.distinct()
        if (distinct.size <= MAX_OBSERVED_AUTHORS) return distinct
        val prioritized = buildList {
            if (effectiveUid in distinct) add(effectiveUid)
            distinct.forEach { id ->
                if (id != effectiveUid && size < MAX_OBSERVED_AUTHORS) add(id)
            }
        }
        return prioritized
    }

    fun observeActiveStoriesForAuthors(
        authorIds: List<String>,
        currentUserId: String = auth.currentUser?.uid.orEmpty()
    ): Flow<List<Story>> {
        val activeUid = auth.currentUser?.uid
        if (activeUid.isNullOrBlank()) return flowOf(emptyList())
        val effectiveUid = currentUserId.ifBlank { activeUid }
        val cleanIds = prioritizeAndCapAuthors(authorIds, effectiveUid)
        if (cleanIds.isEmpty()) return flowOf(emptyList())
        val authorFlows = cleanIds.map { authorId ->
            val baseFlow = db.collection("stories")
                .whereEqualTo("authorId", authorId)
                .whereEqualTo("active", true)
                .orderBy("expiresAt", Query.Direction.DESCENDING)
                .limit(STORIES_PER_AUTHOR_LIMIT)
                .snapshots()
                .map { snapshot ->
                    val now = Timestamp.now()
                    snapshot.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { story -> story.active && (story.expiresAt == null || story.expiresAt > now) }
                }
            if (authorId == effectiveUid) {
                baseFlow
            } else {
                baseFlow.catch { err ->
                    val fsError = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && err is CancellationException) throw err
                    emit(emptyList())
                }
            }
        }
        return combine(authorFlows) { batches ->
            batches.flatMap { it }
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
    }

    fun observePostsForAuthors(
        authorIds: List<String>,
        currentUserId: String = auth.currentUser?.uid.orEmpty(),
        perAuthorLimit: Long = FEED_POSTS_PER_AUTHOR_LIMIT
    ): Flow<List<Post>> {
        val activeUid = auth.currentUser?.uid
        if (activeUid.isNullOrBlank()) return flowOf(emptyList())
        val effectiveUid = currentUserId.ifBlank { activeUid }
        val cleanIds = prioritizeAndCapAuthors(authorIds, effectiveUid)
        if (cleanIds.isEmpty()) return flowOf(emptyList())
        val safeLimit = perAuthorLimit.coerceIn(1L, MAX_POSTS_QUERY_LIMIT)
        val authorFlows = cleanIds.map { authorId ->
            val baseFlow = db.collection("posts")
                .whereEqualTo("authorId", authorId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(safeLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            if (authorId == effectiveUid) {
                baseFlow
            } else {
                baseFlow.catch { err ->
                    val fsError = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && err is CancellationException) throw err
                    emit(emptyList())
                }
            }
        }
        return combine(authorFlows) { batches ->
            batches.flatMap { it }
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
    }

    suspend fun fetchOlderPostsForAuthors(
        authorIds: List<String>,
        beforeTimestamp: Timestamp,
        perAuthorLimit: Long = 10L
    ): Result<List<Post>> {
        val activeUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val cleanIds = prioritizeAndCapAuthors(authorIds, activeUid)
        if (cleanIds.isEmpty()) return Result.success(emptyList())
        val safeLimit = perAuthorLimit.coerceIn(1L, MAX_POSTS_QUERY_LIMIT)
        return try {
            val collected = coroutineScope {
                cleanIds.chunked(10).flatMap { authorChunk ->
                    authorChunk.map { authorId ->
                        async {
                            runCatching {
                                db.collection("posts")
                                    .whereEqualTo("authorId", authorId)
                                    .orderBy("createdAt", Query.Direction.DESCENDING)
                                    .startAfter(beforeTimestamp)
                                    .limit(safeLimit)
                                    .get()
                                    .await()
                                    .toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            }.getOrElse { emptyList() }
                        }
                    }.awaitAll().flatten()
                }
            }
            Result.success(
                collected
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "posts")
            Result.failure(e)
        }
    }

    fun observePostsByAuthor(authorId: String, pageSize: Long = PROFILE_POSTS_PAGE_SIZE): Flow<List<Post>> {
        if (authorId.isBlank() || auth.currentUser?.uid.isNullOrBlank()) return flowOf(emptyList())
        return db.collection("posts")
            .whereEqualTo("authorId", authorId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(1L, MAX_POSTS_QUERY_LIMIT))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
    }

    suspend fun fetchOlderPostsByAuthor(
        authorId: String,
        beforeTimestamp: Timestamp,
        pageSize: Long = PROFILE_POSTS_PAGE_SIZE
    ): Result<List<Post>> {
        if (authorId.isBlank() || auth.currentUser?.uid.isNullOrBlank()) return Result.success(emptyList())
        return try {
            val snap = db.collection("posts")
                .whereEqualTo("authorId", authorId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(beforeTimestamp)
                .limit(pageSize.coerceIn(1L, MAX_POSTS_QUERY_LIMIT))
                .get()
                .await()
            Result.success(
                snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "posts")
            Result.failure(e)
        }
    }

    suspend fun getPostsByIds(postIds: List<String>): List<Post> {
        if (auth.currentUser?.uid.isNullOrBlank()) return emptyList()
        val cleanIds = postIds.filter { it.isNotBlank() }.distinct().take(50)
        if (cleanIds.isEmpty()) return emptyList()
        return coroutineScope {
            cleanIds.chunked(10).flatMap { batchIds ->
                batchIds.map { postId ->
                    async {
                        runCatching {
                            val snap = db.collection("posts").document(postId).get().await()
                            if (snap.exists()) {
                                snap.toObject(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            } else {
                                null
                            }
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }
        }
    }

    fun observeComments(postId: String, pageSize: Long = COMMENTS_PAGE_SIZE): Flow<List<PostComment>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(1L, MAX_COMMENTS_QUERY_LIMIT))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun fetchOlderComments(
        postId: String,
        beforeTimestamp: Timestamp,
        pageSize: Long = COMMENTS_PAGE_SIZE
    ): Result<List<PostComment>> {
        if (postId.isBlank() || auth.currentUser?.uid.isNullOrBlank()) return Result.success(emptyList())
        return try {
            val snap = db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(beforeTimestamp)
                .limit(pageSize.coerceIn(1L, MAX_COMMENTS_QUERY_LIMIT))
                .get()
                .await()
            val items = snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "posts/$postId/comments")
            Result.failure(e)
        }
    }

    suspend fun uploadChunkedMedia(
        payload: EncodedMediaPayload,
        scope: String,
        allowedUids: List<String>,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val mediaId = "med_${UUID.randomUUID().toString().replace("-", "").take(20)}"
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

    suspend fun downloadChunkedMedia(mediaId: String): Result<Pair<String, ByteArray>> {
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

    suspend fun deleteChunkedMedia(mediaId: String) {
        if (mediaId.isBlank()) return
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
            // Best-effort cleanup (peer may not own the blob doc)
        }
    }

    suspend fun createStory(
        author: PublicUser,
        media: EncodedMediaPayload,
        caption: String?,
        locationLabel: String?,
        onProgress: (Float) -> Unit,
        musicTrackLabel: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val mediaId = uploadChunkedMedia(media, scope = "public", allowedUids = listOf(uid), onProgress = onProgress)
                .getOrThrow()
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
            val safeAuthorName = author.displayName.trim().ifBlank { "Usuario VYB" }.take(60)
            val safeAuthorUsername = author.username.trim().ifBlank { "vyb_user" }
                .let { if (it.length < 3) it.padEnd(3, '_') else it }
                .take(30)
            val safeAvatar = author.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200_000 }
            val safeMusic = musicTrackLabel?.trim()?.take(120)?.takeIf { it.isNotBlank() }
            val cleanPollQuestion = pollQuestion?.trim()?.take(160)?.takeIf { it.isNotBlank() }
            val cleanPollOptions = pollOptions
                ?.map { it.trim().take(60) }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.take(4)
                ?.takeIf { it.size >= 2 }
            val storyData = mapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to safeAuthorName,
                "authorUsername" to safeAuthorUsername,
                "authorAvatarUrl" to safeAvatar,
                "authorVerified" to author.verified,
                "mediaType" to if (media.isVideo) "video" else "image",
                "mediaId" to mediaId,
                "mediaPreviewData" to media.previewDataUri,
                "caption" to caption?.trim()?.take(300)?.takeIf { it.isNotBlank() },
                "locationLabel" to locationLabel?.trim()?.take(100)?.takeIf { it.isNotBlank() },
                "musicTrackLabel" to safeMusic,
                "pollQuestion" to if (cleanPollQuestion != null && cleanPollOptions != null) cleanPollQuestion else null,
                "pollOptions" to if (cleanPollQuestion != null && cleanPollOptions != null) cleanPollOptions else null,
                "pollVotes" to if (cleanPollQuestion != null && cleanPollOptions != null) emptyMap<String, List<String>>() else null,
                "viewerUids" to emptyList<String>(),
                "active" to true,
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("stories").document().set(storyData).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "stories")
            Result.failure(e)
        }
    }

    suspend fun voteStoryPoll(story: Story, optionIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val options = story.pollOptions.orEmpty()
        if (story.id.isBlank() || optionIndex !in options.indices || optionIndex > 3) {
            return Result.failure(IllegalArgumentException("Opción de encuesta inválida."))
        }
        return try {
            val targetKey = optionIndex.toString()
            val currentVotes = story.pollVotes.orEmpty()
            val updatedVotes = mutableMapOf<String, List<String>>()
            for (i in options.indices) {
                val k = i.toString()
                val existingVoters = currentVotes[k].orEmpty().filter { it != uid }
                val nextVoters = if (k == targetKey) {
                    val alreadyVotedThis = uid in currentVotes[k].orEmpty()
                    if (alreadyVotedThis) existingVoters else (existingVoters + uid).distinct()
                } else {
                    existingVoters
                }
                if (nextVoters.isNotEmpty()) {
                    updatedVotes[k] = nextVoters
                }
            }
            db.collection("stories").document(story.id)
                .update(mapOf("pollVotes" to updatedVotes))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stories/${story.id}")
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(storyId: String, authorId: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (!authorId.isNullOrBlank() && uid == authorId) {
            return Result.success(Unit)
        }
        return try {
            db.collection("stories").document(storyId)
                .update(mapOf("viewerUids" to FieldValue.arrayUnion(uid)))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            require(storyId.isNotBlank()) { "El identificador del estado no es válido." }
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun updateStoryCaption(storyId: String, newCaption: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            require(storyId.isNotBlank()) { "El identificador de la historia no es válido." }
            val trimmed = newCaption.trim().take(300)
            val updateValue: Any = if (trimmed.isNotEmpty()) trimmed else FieldValue.delete()
            db.collection("stories").document(storyId)
                .update(mapOf("caption" to updateValue))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stories/$storyId")
            Result.failure(e)
        }
    }

    suspend fun createPost(
        author: PublicUser,
        text: String,
        explicitTags: List<String>,
        media: EncodedMediaPayload?,
        locationLabel: String? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val inlineTags = Regex("#([\\p{L}0-9_]+)").findAll(text).map { it.groupValues[1].lowercase() }.toList()
            val mergedTags = (explicitTags.map { it.trim().removePrefix("#").lowercase() } + inlineTags)
                .filter { it.isNotBlank() }
                .distinct()
                .take(15)

            var mediaId: String? = null
            if (media != null) {
                mediaId = uploadChunkedMedia(
                    payload = media,
                    scope = "public",
                    allowedUids = listOf(uid),
                    onProgress = onProgress
                ).getOrThrow()
            }

            val safeAuthorName = author.displayName.trim().ifBlank { "Usuario VYB" }.take(60)
            val safeAuthorUsername = author.username.trim().ifBlank { "vyb_user" }
                .let { if (it.length < 3) it.padEnd(3, '_') else it }
                .take(30)
            val safeAvatar = author.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200_000 }
            val postData = mapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to safeAuthorName,
                "authorUsername" to safeAuthorUsername,
                "authorAvatarUrl" to safeAvatar,
                "authorVerified" to author.verified,
                "text" to text.trim().take(2000),
                "hashtags" to mergedTags,
                "locationLabel" to locationLabel?.trim()?.take(100)?.takeIf { it.isNotBlank() },
                "mediaType" to when {
                    media == null -> "none"
                    media.isVideo -> "video"
                    else -> "image"
                },
                "mediaId" to mediaId,
                "mediaPreviewData" to media?.previewDataUri?.takeIf { it.isNotBlank() && it.length <= 300_000 },
                "mediaAspectRatio" to media?.aspectRatio?.coerceIn(0.25, 4.5),
                "likedBy" to emptyList<String>(),
                "reactions" to emptyMap<String, List<String>>(),
                "commentsCount" to 0L,
                "shareCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val postRef = db.collection("posts").document()
            val userPubRef = db.collection("users_public").document(uid)
            val batch = db.batch()
            batch.set(postRef, postData)
            batch.update(
                userPubRef,
                mapOf(
                    "postsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val alreadyLiked = uid in post.likedBy
            val op = if (alreadyLiked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.collection("posts").document(post.id).update(
                mapOf(
                    "likedBy" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/${post.id}")
            Result.failure(e)
        }
    }

    suspend fun togglePostReaction(post: Post, reactionKey: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (ReactionCatalog.findByKey(reactionKey) == null) {
            return Result.failure(IllegalArgumentException("Reacción no válida."))
        }
        return try {
            val postRef = db.collection("posts").document(post.id)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                val existing = extractReactionsMap(snap.get("reactions"))
                val updated = computeUpdatedPostReactions(existing, uid, reactionKey)
                tx.update(
                    postRef,
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/${post.id}")
            Result.failure(e)
        }
    }

    companion object {
        const val MAX_OBSERVED_AUTHORS = 50
        const val STORIES_PER_AUTHOR_LIMIT = 15L
        const val FEED_POSTS_PER_AUTHOR_LIMIT = 15L
        const val PROFILE_POSTS_PAGE_SIZE = 20L
        const val MAX_POSTS_QUERY_LIMIT = 50L
        const val COMMENTS_PAGE_SIZE = 30L
        const val MAX_COMMENTS_QUERY_LIMIT = 50L

        private val VALID_REACTION_KEYS = ReactionCatalog.getAll().map { it.key }.toSet()

        private fun extractReactionsMap(raw: Any?): Map<String, List<String>> {
            val map = raw as? Map<*, *> ?: return emptyMap()
            return buildMap {
                map.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    if (key !in VALID_REACTION_KEYS) return@forEach
                    val uids = (v as? List<*>)?.mapNotNull { it as? String }?.distinct() ?: emptyList()
                    if (uids.isNotEmpty()) put(key, uids)
                }
            }
        }

        fun computeUpdatedPostReactions(
            existing: Map<String, List<String>>,
            uid: String,
            reactionKey: String
        ): Map<String, List<String>> {
            if (uid.isBlank() || reactionKey !in VALID_REACTION_KEYS) return existing
            val mutable = LinkedHashMap<String, List<String>>()
            existing.forEach { (k, v) ->
                if (k in VALID_REACTION_KEYS) {
                    val clean = v.distinct()
                    if (clean.isNotEmpty()) mutable[k] = clean
                }
            }
            val currentList = mutable[reactionKey].orEmpty()
            if (uid in currentList) {
                val next = currentList.filterNot { it == uid }
                if (next.isEmpty()) mutable.remove(reactionKey) else mutable[reactionKey] = next
            } else {
                // Remove from at most one previous key to strictly satisfy Firestore rules affectedKeys <= 2
                val prevKey = mutable.entries.firstOrNull { (k, list) -> k != reactionKey && uid in list }?.key
                if (prevKey != null) {
                    val prevNext = mutable[prevKey].orEmpty().filterNot { it == uid }
                    if (prevNext.isEmpty()) mutable.remove(prevKey) else mutable[prevKey] = prevNext
                }
                mutable[reactionKey] = (currentList + uid).distinct()
            }
            return mutable
        }
    }

    suspend fun incrementShare(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "shareCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, author: PublicUser, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotBlank()) { "El comentario no puede estar vacío." }
            val safeAuthorName = author.displayName.trim().ifBlank { "Usuario VYB" }.take(60)
            val safeAuthorUsername = author.username.trim().ifBlank { "vyb_user" }
                .let { if (it.length < 3) it.padEnd(3, '_') else it }
                .take(30)
            val safeAvatar = author.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200_000 }
            val commentData = mapOf<String, Any?>(
                "postId" to postId,
                "authorId" to uid,
                "authorName" to safeAuthorName,
                "authorUsername" to safeAuthorUsername,
                "authorAvatarUrl" to safeAvatar,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(commentRef, commentData)
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/$postId/comments")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        requireUserId()
        return try {
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                tx.delete(commentRef)
                if (postSnap.exists()) {
                    val count = postSnap.getLong("commentsCount") ?: 0L
                    if (count > 0L) {
                        tx.update(
                            postRef,
                            mapOf(
                                "commentsCount" to count - 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun deletePost(post: Post): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (post.authorId != uid) {
            return Result.failure(IllegalStateException("Solo el autor puede eliminar esta publicación."))
        }
        return try {
            val postRef = db.collection("posts").document(post.id)
            // Delete child comments in bounded batched pages (matching rule limit <= 50)
            runCatching {
                while (true) {
                    val commentSnaps = postRef.collection("comments")
                        .whereEqualTo("postId", post.id)
                        .limit(MAX_COMMENTS_QUERY_LIMIT)
                        .get()
                        .await()
                    if (commentSnaps.isEmpty) break
                    val batch = db.batch()
                    commentSnaps.documents.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                    if (commentSnaps.size() < MAX_COMMENTS_QUERY_LIMIT) break
                }
            }

            // Delete owned chunked media atomically if attached
            post.mediaId?.takeIf { it.isNotBlank() }?.let { medId ->
                deleteChunkedMedia(medId)
            }

            // Delete post and decrement user's postsCount atomically
            val publicRef = db.collection("users_public").document(uid)
            db.runTransaction { tx ->
                val pubSnap = tx.get(publicRef)
                tx.delete(postRef)
                if (pubSnap.exists()) {
                    val current = pubSnap.getLong("postsCount") ?: 0L
                    if (current > 0L) {
                        tx.update(
                            publicRef,
                            mapOf(
                                "postsCount" to current - 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/${post.id}")
            Result.failure(e)
        }
    }
}
