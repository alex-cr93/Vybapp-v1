package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.CallLogMessageCodec
import com.example.core.CallLogOutcome
import com.example.core.EncodedDocumentPayload
import com.example.core.EncodedMediaPayload
import com.example.core.MessageUnlockEvaluator
import com.example.core.OperationType
import com.example.core.formatVoiceDuration
import com.example.core.handleFirestoreError
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRequest
import com.example.data.model.DirectoryEntry
import com.example.data.model.LiveLocationShare
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.SinpeProfile
import com.example.data.model.SinpeVisibility
import com.example.data.model.StarredMessage
import com.example.data.model.StructuredChatSummary
import com.example.data.model.VybConstants
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ChatRepository(
    private val db: FirebaseFirestore,
    private val feedRepository: FeedRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        FeedRepository(context)
    )

    private fun safeIdPart(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").take(20).ifBlank { "vyb" }

    fun deterministicDirectChatId(uid1: String, uid2: String): String {
        val sorted = listOf(uid1, uid2).sorted()
        return "dm_${safeIdPart(sorted[0])}_${safeIdPart(sorted[1])}"
    }

    fun deterministicRequestId(uid1: String, uid2: String): String {
        val sorted = listOf(uid1, uid2).sorted()
        return "req_${safeIdPart(sorted[0])}_${safeIdPart(sorted[1])}"
    }

    fun observeChats(uid: String, pageSize: Long = 50L): Flow<List<Chat>> =
        db.collection("chats")
            .whereArrayContains("participantUids", uid)
            .orderBy("lastMessageAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(1L, 100L))
            .snapshots()
            .map { snap ->
                snap.toObjects(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { uid !in it.hiddenForUids }
                    .sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: Timestamp(0, 0) }
            }

    fun observeChatRequests(uid: String, pageSize: Long = 40L): Flow<List<ChatRequest>> =
        db.collection("chat_requests")
            .whereArrayContains("participantUids", uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(1L, 50L))
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeMessages(chatId: String, uid: String, pageSize: Long = 50L): Flow<List<ChatMessage>> =
        combine(
            db.collection("chats").document(chatId).snapshots(),
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize.coerceIn(1L, 100L))
                .snapshots()
        ) { chatSnap, msgsSnap ->
            if (!chatSnap.exists()) return@combine emptyList()
            val chat = chatSnap.toObject(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (chat != null && uid in chat.hiddenForUids) return@combine emptyList()
            val watermark = chat?.clearedBeforeAt?.get(uid)
            msgsSnap.documents
                .mapNotNull { doc ->
                    val msg = doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@mapNotNull null
                    if (watermark == null) {
                        msg
                    } else if (doc.metadata.hasPendingWrites()) {
                        msg
                    } else {
                        val created = msg.createdAt
                        val isAfter = created != null && (
                            created.seconds > watermark.seconds ||
                                (created.seconds == watermark.seconds && created.nanoseconds > watermark.nanoseconds)
                            )
                        if (isAfter) msg else null
                    }
                }
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun fetchOlderMessages(
        chatId: String,
        uid: String,
        beforeTimestamp: Timestamp,
        watermark: Timestamp? = null,
        pageSize: Long = 50L
    ): Result<List<ChatMessage>> {
        if (chatId.isBlank() || uid.isBlank()) return Result.success(emptyList())
        return try {
            val snap = db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(beforeTimestamp)
                .limit(pageSize.coerceIn(1L, 100L))
                .get()
                .await()
            val messages = snap.documents
                .mapNotNull { doc ->
                    val msg = doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@mapNotNull null
                    if (watermark == null) {
                        msg
                    } else {
                        val created = msg.createdAt
                        val isAfter = created != null && (
                            created.seconds > watermark.seconds ||
                                (created.seconds == watermark.seconds && created.nanoseconds > watermark.nanoseconds)
                            )
                        if (isAfter) msg else null
                    }
                }
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            Result.success(messages)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "chats/$chatId/messages")
            Result.failure(e)
        }
    }

    suspend fun sendChatRequest(
        currentUser: PublicUser,
        target: DirectoryEntry,
        note: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (target.uid == uid) {
            return Result.failure(IllegalStateException("No puedes enviarte una solicitud a ti mismo."))
        }
        val reqId = deterministicRequestId(uid, target.uid)
        val docRef = db.collection("chat_requests").document(reqId)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingStatus = snap.getString("status")
                val existingFrom = snap.getString("fromUid")
                if (existingStatus == "pending") {
                    val msg = if (existingFrom == uid) {
                        "Ya enviaste una solicitud pendiente a @${target.username}."
                    } else {
                        "@${target.username} ya te envió una solicitud. Acéptala en la pestaña Solicitudes."
                    }
                    return Result.failure(IllegalStateException(msg))
                }
                // Remove old rejected/accepted record so a fresh pending invitation can be created cleanly
                docRef.delete().await()
            }

            val sortedParticipants = listOf(uid, target.uid).sorted()
            val exposePublicSinpe = currentUser.sinpeVisibility == SinpeVisibility.EVERYONE.key
            val payload = mapOf<String, Any?>(
                "fromUid" to uid,
                "fromName" to currentUser.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "fromUsername" to currentUser.username.trim().ifBlank { "usuario" }.take(30),
                "fromAvatarUrl" to currentUser.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 },
                "fromSinpeBank" to if (exposePublicSinpe) {
                    currentUser.sinpeBank.trim().take(60).takeIf { it.isNotBlank() }
                } else {
                    null
                },
                "toUid" to target.uid,
                "toName" to target.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "toUsername" to target.username.trim().ifBlank { "usuario" }.take(30),
                "toAvatarUrl" to target.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 },
                "participantUids" to sortedParticipants,
                "status" to "pending",
                "note" to note?.trim()?.take(200)?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(reqId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chat_requests/$reqId")
            Result.failure(e)
        }
    }

    suspend fun acceptChatRequest(request: ChatRequest, currentUser: PublicUser): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (request.toUid != uid) {
            return Result.failure(IllegalStateException("Solo el destinatario puede aceptar esta solicitud."))
        }
        return try {
            val chat = getOrCreateDirectChatModel(
                currentUser = currentUser,
                peerUid = request.fromUid,
                peerName = request.fromName,
                peerAvatarUrl = request.fromAvatarUrl
            ).getOrThrow()

            val sinpeRef = db.collection("sinpe_profiles").document(uid)
            val (sinpeSnap, privSnap, peerSinpe) = coroutineScope {
                val sinpeDef = async { runCatching { sinpeRef.get().await() }.getOrNull() }
                val privDef = async { runCatching { db.collection("users_private").document(uid).get().await() }.getOrNull() }
                val peerSinpeDef = async {
                    runCatching {
                        db.collection("sinpe_profiles").document(request.fromUid).get().await()
                            .toObject(SinpeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                Triple(sinpeDef.await(), privDef.await(), peerSinpeDef.await())
            }

            val batch = db.batch()
            batch.update(
                db.collection("chat_requests").document(request.id),
                mapOf(
                    "status" to "accepted",
                    "chatId" to chat.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Grant requester access to acceptor's /sinpe_profiles/{uid} when visibility allows contacts
            if (sinpeSnap != null && sinpeSnap.exists()) {
                batch.update(
                    sinpeRef,
                    mapOf(
                        "approvedUids" to FieldValue.arrayUnion(request.fromUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val visibility = SinpeVisibility.fromKey(
                    privSnap?.getString("sinpeVisibility") ?: currentUser.sinpeVisibility
                ).key
                val bank = (
                    privSnap?.getString("sinpeBank")?.takeIf { it.isNotBlank() }
                        ?: currentUser.sinpeBank.takeIf { it.isNotBlank() }
                        ?: ""
                    ).take(60)
                val phone = UserRepository.normalizeCrPhone(privSnap?.getString("phone"))
                    ?.let { UserRepository.formatCrPhone(it) }
                val createSinpe = mapOf<String, Any?>(
                    "userId" to uid,
                    "visibility" to visibility,
                    "sinpeBank" to bank,
                    "sinpePhone" to phone,
                    "approvedUids" to listOf(request.fromUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(sinpeRef, createSinpe)
            }

            // Save requester to local user's contacts atomically in the same batch
            val peerBank = peerSinpe?.sinpeBank?.takeIf { it.isNotBlank() }
                ?: request.fromSinpeBank?.takeIf { it.isNotBlank() }
            val peerPhone = peerSinpe?.sinpePhone?.takeIf { it.isNotBlank() }
            val safeContactName = request.fromName.trim().ifBlank { "Contacto VYB" }.take(60)
            val safeContactUsername = request.fromUsername.trim().ifBlank { "vyb_user" }
                .let { if (it.length < 3) it.padEnd(3, '_') else it }
                .take(30)
            val contactPayload = mapOf<String, Any?>(
                "contactUid" to request.fromUid,
                "displayName" to safeContactName,
                "username" to safeContactUsername,
                "avatarUrl" to request.fromAvatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 },
                "sinpeBank" to peerBank?.take(60),
                "sinpePhone" to peerPhone?.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(
                db.collection("users").document(uid).collection("contacts").document(request.fromUid),
                contactPayload
            )
            batch.commit().await()

            Result.success(chat.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chat_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectChatRequest(requestId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            db.collection("chat_requests").document(requestId).update(
                mapOf(
                    "status" to "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chat_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun deleteChatRequest(requestId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            db.collection("chat_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chat_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun deleteChat(chatId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val chatRef = db.collection("chats").document(chatId)
        return try {
            val allParticipantsDeleted = db.runTransaction { tx ->
                val snap = tx.get(chatRef)
                if (!snap.exists()) return@runTransaction false

                val participants = (snap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val existingHidden = (snap.get("hiddenForUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val updatedHidden = (existingHidden + uid).distinct()

                val rawCleared = (snap.get("clearedBeforeAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedCleared = rawCleared.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedCleared[uid] = FieldValue.serverTimestamp()

                val rawCounts = (snap.get("unreadCounts") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedUnreads = rawCounts.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val count = (v as? Number)?.toLong() ?: 0L
                        key to count
                    }
                    .toMap()
                    .toMutableMap()
                updatedUnreads[uid] = 0L

                tx.update(
                    chatRef,
                    mapOf(
                        "hiddenForUids" to updatedHidden,
                        "clearedBeforeAt" to updatedCleared,
                        "unreadCounts" to updatedUnreads,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                participants.isNotEmpty() && participants.all { it in updatedHidden }
            }.await()

            if (allParticipantsDeleted) {
                for (page in 0 until 50) {
                    val msgSnaps = chatRef.collection("messages")
                        .whereArrayContains("participantUids", uid)
                        .limit(100L)
                        .get()
                        .await()
                    if (msgSnaps.isEmpty) break

                    val ownedMediaIds = msgSnaps.documents.mapNotNull { doc ->
                        val senderId = doc.getString("senderId")
                        val mediaId = doc.getString("mediaId")?.takeIf { it.isNotBlank() }
                        if (senderId == uid && mediaId != null) mediaId else null
                    }.distinct()

                    ownedMediaIds.forEach { medId ->
                        runCatching { feedRepository.deleteChunkedMedia(medId) }
                    }

                    val batch = db.batch()
                    msgSnaps.documents.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()

                    if (msgSnaps.size() < 100) break
                }

                chatRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun getOrCreateDirectChat(
        currentUser: PublicUser,
        peerUid: String,
        peerName: String,
        peerAvatarUrl: String?
    ): Result<String> = getOrCreateDirectChatModel(currentUser, peerUid, peerName, peerAvatarUrl).map { it.id }

    suspend fun getOrCreateDirectChatModel(
        currentUser: PublicUser,
        peerUid: String,
        peerName: String,
        peerAvatarUrl: String?
    ): Result<Chat> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (peerUid == uid) {
            return Result.failure(IllegalStateException("No puedes iniciar un chat contigo mismo."))
        }
        val sortedIds = listOf(uid, peerUid).sorted()
        val deterministicChatId = deterministicDirectChatId(uid, peerUid)
        return try {
            val docRef = db.collection("chats").document(deterministicChatId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: Chat(
                        id = deterministicChatId,
                        participantUids = sortedIds,
                        participantNames = mapOf(uid to currentUser.displayName, peerUid to peerName),
                        chatType = "direct",
                        createdBy = uid
                    )
                if (uid in existing.hiddenForUids) {
                    val newHidden = existing.hiddenForUids.filter { it != uid }
                    docRef.update(
                        mapOf(
                            "hiddenForUids" to newHidden,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    return Result.success(existing.copy(hiddenForUids = newHidden))
                }
                return Result.success(existing)
            }

            val names = mapOf(
                uid to currentUser.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                peerUid to peerName.trim().ifBlank { "Contacto VYB" }.take(60)
            )
            val avatars = buildMap {
                currentUser.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 }?.let { put(uid, it) }
                peerAvatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 }?.let { put(peerUid, it) }
            }
            val initialUnreads = mapOf(uid to 0L, peerUid to 0L)
            val chatPayload = mapOf<String, Any?>(
                "participantUids" to sortedIds,
                "participantNames" to names,
                "participantAvatars" to avatars,
                "chatType" to "direct",
                "lastMessageText" to "Conversación iniciada",
                "unreadCounts" to initialUnreads,
                "createdBy" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(chatPayload).await()

            Result.success(
                Chat(
                    id = deterministicChatId,
                    participantUids = sortedIds,
                    participantNames = names,
                    participantAvatars = avatars,
                    chatType = "direct",
                    lastMessageText = "Conversación iniciada",
                    unreadCounts = initialUnreads,
                    createdBy = uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/$deterministicChatId")
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(
        currentUser: PublicUser,
        title: String,
        peers: List<Triple<String, String, String?>>
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val allUids = (listOf(uid) + peers.map { it.first }).distinct().take(50)
            require(allUids.size >= 2) { "Selecciona al menos un participante." }
            val names = buildMap {
                put(uid, currentUser.displayName.trim().ifBlank { "Usuario VYB" }.take(60))
                peers.forEach { put(it.first, it.second.trim().ifBlank { "Miembro" }.take(60)) }
            }
            val avatars = buildMap {
                currentUser.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 }?.let { put(uid, it) }
                peers.forEach { (id, _, av) ->
                    av?.takeIf { it.isNotBlank() && it.length <= 200000 }?.let { put(id, it) }
                }
            }
            val unreads = allUids.associateWith { 0L }
            val docRef = db.collection("chats").document()
            val payload = mapOf<String, Any?>(
                "participantUids" to allUids,
                "participantNames" to names,
                "participantAvatars" to avatars,
                "chatType" to "group",
                "title" to title.trim().ifBlank { "Grupo VYB" }.take(80),
                "lastMessageText" to "Grupo creado",
                "unreadCounts" to unreads,
                "createdBy" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats")
            Result.failure(e)
        }
    }

    suspend fun addGroupParticipants(
        chatId: String,
        peers: List<Triple<String, String, String?>>
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (peers.isEmpty()) return Result.success(Unit)
        val chatRef = db.collection("chats").document(chatId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(chatRef)
                if (!snap.exists()) throw IllegalStateException("El grupo ya no existe.")
                val existingUids = (snap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val mergedUids = (existingUids + peers.map { it.first }).distinct().take(50)

                val existingNames = (snap.get("participantNames") as? Map<*, *>)
                    ?.entries
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v as? String ?: return@mapNotNull null
                        key to value
                    }
                    ?.toMap()
                    ?.toMutableMap()
                    ?: mutableMapOf()
                peers.forEach { (peerUid, peerName, _) ->
                    if (peerUid in mergedUids) {
                        existingNames[peerUid] = peerName.trim().ifBlank { "Miembro" }.take(60)
                    }
                }

                val existingAvatars = (snap.get("participantAvatars") as? Map<*, *>)
                    ?.entries
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v as? String ?: return@mapNotNull null
                        key to value
                    }
                    ?.toMap()
                    ?.toMutableMap()
                    ?: mutableMapOf()
                peers.forEach { (peerUid, _, avatar) ->
                    if (peerUid in mergedUids && !avatar.isNullOrBlank() && avatar.length <= 200000) {
                        existingAvatars[peerUid] = avatar
                    }
                }

                val existingUnreads = (snap.get("unreadCounts") as? Map<*, *>)
                    ?.entries
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val count = (v as? Number)?.toLong() ?: 0L
                        key to count
                    }
                    ?.toMap()
                    ?.toMutableMap()
                    ?: mutableMapOf()
                mergedUids.forEach { participant ->
                    if (!existingUnreads.containsKey(participant)) {
                        existingUnreads[participant] = 0L
                    }
                }

                tx.update(
                    chatRef,
                    mapOf(
                        "participantUids" to mergedUids,
                        "participantNames" to existingNames,
                        "participantAvatars" to existingAvatars,
                        "unreadCounts" to existingUnreads,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    fun observeChatLiveLocations(chatId: String, uid: String): Flow<List<LiveLocationShare>> =
        db.collection("chats").document(chatId).collection("live_locations")
            .whereArrayContains("participantUids", uid)
            .whereEqualTo("active", true)
            .limit(15L)
            .snapshots()
            .map { snap ->
                val nowMs = System.currentTimeMillis()
                snap.toObjects(LiveLocationShare::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { share ->
                        share.active &&
                            share.userId.isNotBlank() &&
                            (share.expiresAt == null || share.expiresAt.toDate().time > nowMs - 15_000L)
                    }
                    .sortedBy { it.displayName.lowercase() }
            }

    suspend fun startLiveLocationShare(
        chat: Chat,
        sender: PublicUser,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double?,
        durationMin: Int
    ): Result<Timestamp> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val safeLat = latitude.coerceIn(-90.0, 90.0)
        val safeLng = longitude.coerceIn(-180.0, 180.0)
        val safeDurationMin = durationMin.coerceIn(5, 480)
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + safeDurationMin * 60_000L))
        val chatRef = db.collection("chats").document(chat.id)
        val liveRef = chatRef.collection("live_locations").document(uid)

        return try {
            db.runTransaction { tx ->
                val chatSnap = tx.get(chatRef)
                if (!chatSnap.exists()) {
                    throw IllegalStateException("La conversación ya no existe.")
                }
                val participants = (chatSnap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.takeIf { it.isNotEmpty() }
                    ?: chat.participantUids
                if (uid !in participants) {
                    throw IllegalStateException("No eres participante de esta conversación.")
                }
                val existingLive = (chatSnap.get("liveLocationUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.distinct()
                    .orEmpty()

                if (uid !in existingLive && existingLive.size >= VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS) {
                    throw IllegalStateException(
                        "Este grupo ya alcanzó el límite de ${VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS} personas compartiendo ubicación en tiempo real."
                    )
                }
                val updatedLive = (existingLive + uid).distinct()
                tx.update(
                    chatRef,
                    mapOf(
                        "liveLocationUids" to updatedLive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "chatId" to chat.id,
                    "participantUids" to participants,
                    "displayName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                    "avatarUrl" to sender.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 },
                    "latitude" to safeLat,
                    "longitude" to safeLng,
                    "accuracyMeters" to accuracyMeters?.coerceIn(0.0, 50000.0),
                    "active" to true,
                    "expiresAt" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(liveRef, payload)
                null
            }.await()
            Result.success(expiresAt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/${chat.id}/live_locations/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateLiveLocationCoordinates(
        chat: Chat,
        sender: PublicUser,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double?,
        expiresAt: Timestamp
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val safeLat = latitude.coerceIn(-90.0, 90.0)
        val safeLng = longitude.coerceIn(-180.0, 180.0)
        val liveRef = db.collection("chats").document(chat.id)
            .collection("live_locations").document(uid)
        return try {
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "chatId" to chat.id,
                "participantUids" to chat.participantUids.ifEmpty { listOf(uid) },
                "displayName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "avatarUrl" to sender.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 },
                "latitude" to safeLat,
                "longitude" to safeLng,
                "accuracyMeters" to accuracyMeters?.coerceIn(0.0, 50000.0),
                "active" to true,
                "expiresAt" to expiresAt,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            liveRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/live_locations/$uid")
            Result.failure(e)
        }
    }

    suspend fun stopLiveLocationShare(chatId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val chatRef = db.collection("chats").document(chatId)
        val liveRef = chatRef.collection("live_locations").document(uid)
        return try {
            db.runTransaction { tx ->
                val chatSnap = tx.get(chatRef)
                if (chatSnap.exists()) {
                    val existingLive = (chatSnap.get("liveLocationUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    if (uid in existingLive) {
                        tx.update(
                            chatRef,
                            mapOf(
                                "liveLocationUids" to existingLive.filterNot { it == uid },
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                tx.delete(liveRef)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId/live_locations/$uid")
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(chatId: String, actorName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val chatRef = db.collection("chats").document(chatId)
        val liveRef = chatRef.collection("live_locations").document(uid)
        return try {
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(chatRef)
                if (!snap.exists()) return@runTransaction "missing"
                val chatType = snap.getString("chatType") ?: "direct"
                if (chatType != "group") {
                    throw IllegalStateException("Solo puedes salir de chats grupales.")
                }
                val createdBy = snap.getString("createdBy") ?: ""
                val existingUids = (snap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val remainingUids = existingUids.filterNot { it == uid }
                if (remainingUids.isEmpty()) {
                    return@runTransaction if (createdBy == uid) "delete_group" else "hide_group"
                }

                val updatedNames = ((snap.get("participantNames") as? Map<*, *>) ?: emptyMap<String, Any>())
                    .entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v as? String ?: return@mapNotNull null
                        if (key == uid) null else key to value
                    }
                    .toMap()

                val updatedAvatars = ((snap.get("participantAvatars") as? Map<*, *>) ?: emptyMap<String, Any>())
                    .entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v as? String ?: return@mapNotNull null
                        if (key == uid) null else key to value
                    }
                    .toMap()

                val updatedUnreads = ((snap.get("unreadCounts") as? Map<*, *>) ?: emptyMap<String, Any>())
                    .entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = (v as? Number)?.toLong() ?: 0L
                        if (key == uid) null else key to value
                    }
                    .toMap()

                val existingLive = (snap.get("liveLocationUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                    .filterNot { it == uid }

                val cleanActor = actorName.trim().ifBlank { "Un integrante" }.take(40)
                val updates = mutableMapOf<String, Any>(
                    "participantUids" to remainingUids,
                    "participantNames" to updatedNames,
                    "participantAvatars" to updatedAvatars,
                    "unreadCounts" to updatedUnreads,
                    "liveLocationUids" to existingLive,
                    "lastMessageText" to "$cleanActor salió del grupo",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(chatRef, updates)
                tx.delete(liveRef)
                "left"
            }.await()

            when (outcome) {
                "delete_group" -> return deleteGroup(chatId)
                "hide_group" -> return deleteChat(chatId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(chatId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val chatRef = db.collection("chats").document(chatId)
        return try {
            val snap = chatRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val createdBy = snap.getString("createdBy") ?: ""
            val chatType = snap.getString("chatType") ?: "direct"
            require(chatType == "group") { "Esta acción solo aplica a grupos." }
            require(createdBy == uid) { "Solo la persona creadora puede eliminar el grupo para todos." }

            val liveSnaps = runCatching {
                chatRef.collection("live_locations")
                    .whereArrayContains("participantUids", uid)
                    .limit(20L)
                    .get()
                    .await()
            }.getOrNull()
            if (liveSnaps != null && !liveSnaps.isEmpty) {
                val liveBatch = db.batch()
                liveSnaps.documents.forEach { liveBatch.delete(it.reference) }
                liveBatch.commit().await()
            }

            for (page in 0 until 50) {
                val msgSnaps = chatRef.collection("messages")
                    .whereArrayContains("participantUids", uid)
                    .limit(100L)
                    .get()
                    .await()
                if (msgSnaps.isEmpty) break

                val ownedMediaIds = msgSnaps.documents.mapNotNull { doc ->
                    val senderId = doc.getString("senderId")
                    val mediaId = doc.getString("mediaId")?.takeIf { it.isNotBlank() }
                    if (senderId == uid && mediaId != null) mediaId else null
                }.distinct()

                ownedMediaIds.forEach { medId ->
                    runCatching { feedRepository.deleteChunkedMedia(medId) }
                }

                val batch = db.batch()
                msgSnaps.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()

                if (msgSnaps.size() < 100) break
            }

            chatRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId")
            Result.failure(e)
        }
    }

    private fun isTimestampBefore(earlier: Timestamp?, later: Timestamp?): Boolean {
        if (later == null) return false
        if (earlier == null) return true
        return earlier.seconds < later.seconds ||
            (earlier.seconds == later.seconds && earlier.nanoseconds < later.nanoseconds)
    }

    suspend fun acknowledgeChatDelivered(
        chatId: String,
        messageIds: List<String> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (chatId.isBlank()) return Result.success(Unit)
        val chatRef = db.collection("chats").document(chatId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(chatRef)
                if (!snap.exists()) return@runTransaction null
                val participants = (snap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?: emptyList()
                if (uid !in participants) return@runTransaction null
                val lastSender = snap.getString("lastMessageSenderId")
                val lastMsgAt = snap.getTimestamp("lastMessageAt")
                val rawDeliveredAt = (snap.get("lastDeliveredAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val currentDeliveredTs = rawDeliveredAt[uid] as? Timestamp
                if (lastSender != uid && isTimestampBefore(currentDeliveredTs, lastMsgAt)) {
                    val updatedDeliveredAt = rawDeliveredAt.entries
                        .mapNotNull { (k, v) ->
                            val key = k as? String ?: return@mapNotNull null
                            val value = v ?: return@mapNotNull null
                            key to value
                        }
                        .toMap()
                        .toMutableMap()
                    updatedDeliveredAt[uid] = FieldValue.serverTimestamp()
                    tx.update(
                        chatRef,
                        mapOf(
                            "lastDeliveredAt" to updatedDeliveredAt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            val targetMsgIds = if (messageIds.isNotEmpty()) {
                messageIds.filter { it.isNotBlank() }.distinct().take(30)
            } else {
                val recentSnaps = chatRef.collection("messages")
                    .whereArrayContains("participantUids", uid)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(15L)
                    .get()
                    .await()
                recentSnaps.documents.mapNotNull { doc ->
                    val senderId = doc.getString("senderId")
                    val deleted = doc.getBoolean("deletedForEveryone") == true
                    val delivered = (doc.get("deliveredTo") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    if (!deleted && senderId != uid && uid !in delivered) doc.id else null
                }
            }

            if (targetMsgIds.isNotEmpty()) {
                val batch = db.batch()
                targetMsgIds.forEach { msgId ->
                    batch.update(
                        chatRef.collection("messages").document(msgId),
                        mapOf(
                            "deliveredTo" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                runCatching { batch.commit().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun acknowledgeMessagesRead(
        chatId: String,
        messageIds: List<String>,
        sendReadReceipt: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanIds = messageIds.filter { it.isNotBlank() }.distinct().take(30)
        if (chatId.isBlank() || cleanIds.isEmpty()) return Result.success(Unit)
        val msgsCol = db.collection("chats").document(chatId).collection("messages")
        return try {
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "deliveredTo" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (sendReadReceipt) {
                updates["readBy"] = FieldValue.arrayUnion(uid)
            }
            cleanIds.forEach { msgId ->
                batch.update(msgsCol.document(msgId), updates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markChatRead(chat: Chat, sendReadReceipt: Boolean = true): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val hasUnread = (chat.unreadCounts[uid] ?: 0L) > 0L
        val lastMsgAt = chat.lastMessageAt
        val myLastDelivered = chat.lastDeliveredAt[uid]
        val myLastRead = chat.lastReadAt[uid]
        val needsDeliveryTimestamp = chat.lastMessageSenderId != uid && isTimestampBefore(myLastDelivered, lastMsgAt)
        val needsReadTimestamp = sendReadReceipt &&
            chat.lastMessageSenderId != uid &&
            isTimestampBefore(myLastRead, lastMsgAt)

        if (!hasUnread && !needsReadTimestamp && !needsDeliveryTimestamp) return Result.success(Unit)
        val chatRef = db.collection("chats").document(chat.id)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(chatRef)
                if (!snap.exists()) return@runTransaction null
                val rawCounts = (snap.get("unreadCounts") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedCounts = rawCounts.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val num = (v as? Number)?.toLong() ?: 0L
                        key to num
                    }
                    .toMap()
                    .toMutableMap()
                updatedCounts[uid] = 0L

                val rawDeliveredAt = (snap.get("lastDeliveredAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedDeliveredAt = rawDeliveredAt.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedDeliveredAt[uid] = FieldValue.serverTimestamp()

                val updates = mutableMapOf<String, Any>(
                    "unreadCounts" to updatedCounts,
                    "lastDeliveredAt" to updatedDeliveredAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (sendReadReceipt) {
                    val rawReadAt = (snap.get("lastReadAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                    val updatedReadAt = rawReadAt.entries
                        .mapNotNull { (k, v) ->
                            val key = k as? String ?: return@mapNotNull null
                            val value = v ?: return@mapNotNull null
                            key to value
                        }
                        .toMap()
                        .toMutableMap()
                    updatedReadAt[uid] = FieldValue.serverTimestamp()
                    updates["lastReadAt"] = updatedReadAt
                }

                tx.update(chatRef, updates)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun sendTextMessage(
        chat: Chat,
        sender: PublicUser,
        text: String,
        bombDurationSec: Int? = null,
        unlockConfig: MessageUnlockConfig? = null,
        replyToMessage: ChatMessage? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val clean = text.trim().take(4000)
            require(clean.isNotBlank()) { "El mensaje no puede estar vacío." }
            val safeBomb = bombDurationSec?.takeIf { it > 0 }?.coerceIn(1, 3600)
            val effectiveUnlock = unlockConfig?.takeIf { it.type != MessageUnlockType.NONE }?.copy(isUnlocked = false)
            val disappearingSec = chat.disappearingDurationSec.takeIf {
                it in setOf(86_400L, 604_800L, 7_776_000L)
            }
            val msgData = buildMap<String, Any?> {
                put("chatId", chat.id)
                put("participantUids", chat.participantUids)
                put("senderId", uid)
                put("senderName", sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60))
                put("messageType", "text")
                put("text", clean)
                if (safeBomb != null) put("bombDurationSec", safeBomb.toLong())
                if (effectiveUnlock != null) put("unlockConfig", effectiveUnlock.toFirestoreMap())
                if (disappearingSec != null) {
                    put("expiresAt", Timestamp(java.util.Date(System.currentTimeMillis() + disappearingSec * 1000L)))
                }
                if (replyToMessage != null && replyToMessage.id.isNotBlank()) {
                    put("replyToMessageId", replyToMessage.id.take(128))
                    put("replyToSenderName", replyToMessage.senderName.trim().ifBlank { "Contacto" }.take(60))
                    val replySnippet = buildReplyPreviewSnippet(replyToMessage)
                    put("replyToPreview", replySnippet.take(240))
                    put("replyToType", replyToMessage.messageType.take(30))
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val maskedPreview = MessageUnlockEvaluator.maskedChatPreview(effectiveUnlock)
            val preview = when {
                maskedPreview != null -> maskedPreview
                safeBomb != null -> "💣 Mensaje temporal (${safeBomb}s)"
                else -> clean.take(300)
            }
            commitMessageAndUpdateChat(chat.id, uid, preview, msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    private fun buildReplyPreviewSnippet(target: ChatMessage): String {
        if (target.deletedForEveryone == true) return "Mensaje eliminado"
        val cleanText = target.text.trim()
        return when (target.messageType) {
            "media" -> when (target.mediaType) {
                "audio" -> "🎤 Nota de voz"
                "video" -> if (cleanText.isNotBlank()) "🎬 $cleanText" else "🎬 Video"
                else -> if (cleanText.isNotBlank()) "📷 $cleanText" else "📷 Foto"
            }
            "sinpe" -> "💸 SINPE ₡${target.sinpeAmount ?: 0}"
            "bill_split" -> "🧾 ${target.billSplitTitle ?: "Cuenta dividida"}"
            "poll" -> "📊 ${target.pollQuestion ?: "Encuesta"}"
            "location" -> "📍 ${target.locationLabel ?: "Ubicación"}"
            "document" -> "📄 ${target.documentName ?: "Documento"}"
            "contact" -> "👤 ${target.sharedContactName ?: "Contacto"}"
            else -> cleanText.ifBlank { "Mensaje" }
        }.take(240)
    }

    /**
     * Automatically inserts a deduplicated call-log event message into the direct or group chat
     * corresponding to [session]. Uses a deterministic messageId (`call_log_<callId>`) inside a
     * transaction so concurrent hang-ups on both devices never create duplicate records.
     */
    suspend fun recordCallLogMessage(
        callId: String,
        session: CallSession,
        outcome: CallLogOutcome,
        durationSeconds: Long,
        actorDisplayName: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (callId.isBlank()) return Result.success(Unit)
        val isVideo = session.callType.equals("video", ignoreCase = true)
        val safeDuration = durationSeconds.coerceAtLeast(0L)

        val resolvedChatId = if (session.groupCall) {
            session.chatId?.takeIf { it.isNotBlank() } ?: return Result.success(Unit)
        } else {
            val peerUid = if (session.callerId == uid) session.calleeId else session.callerId
            if (peerUid.isBlank() || peerUid == uid) return Result.success(Unit)
            val dmId = deterministicDirectChatId(uid, peerUid)
            val existingSnap = runCatching { db.collection("chats").document(dmId).get().await() }.getOrNull()
            if (existingSnap == null || !existingSnap.exists()) {
                val myName = actorDisplayName?.takeIf { it.isNotBlank() }
                    ?: if (session.callerId == uid) session.callerName else session.calleeName
                val myAvatar = if (session.callerId == uid) session.callerAvatar else session.calleeAvatar
                val peerName = if (session.callerId == uid) session.calleeName else session.callerName
                val peerAvatar = if (session.callerId == uid) session.calleeAvatar else session.callerAvatar
                val created = getOrCreateDirectChatModel(
                    currentUser = PublicUser(
                        id = uid,
                        userId = uid,
                        displayName = myName.ifBlank { "Usuario VYB" },
                        avatarUrl = myAvatar
                    ),
                    peerUid = peerUid,
                    peerName = peerName.ifBlank { "Contacto VYB" },
                    peerAvatarUrl = peerAvatar
                )
                if (created.isFailure) return Result.failure(created.exceptionOrNull() ?: IllegalStateException("No se pudo crear chat para el registro de llamada."))
            }
            dmId
        }

        val encodedText = CallLogMessageCodec.encode(
            isVideo = isVideo,
            outcome = outcome,
            durationSeconds = safeDuration,
            callerUid = session.callerId
        )
        val preview = CallLogMessageCodec.buildChatPreview(
            isVideo = isVideo,
            outcome = outcome,
            durationSeconds = safeDuration
        )
        val msgId = CallLogMessageCodec.deterministicMessageId(callId)
        val senderName = (actorDisplayName?.takeIf { it.isNotBlank() }
            ?: if (session.callerId == uid) session.callerName else session.calleeName)
            .trim()
            .ifBlank { "Usuario VYB" }
            .take(60)

        return try {
            val chatRef = db.collection("chats").document(resolvedChatId)
            val msgRef = chatRef.collection("messages").document(msgId)

            db.runTransaction { tx ->
                val existingMsg = tx.get(msgRef)
                if (existingMsg.exists()) return@runTransaction null
                val chatSnap = tx.get(chatRef)
                if (!chatSnap.exists()) return@runTransaction null

                val liveParticipants = (chatSnap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.takeIf { it.isNotEmpty() }
                    ?: session.participantUids.ifEmpty { listOf(uid) }
                if (uid !in liveParticipants) return@runTransaction null

                val msgData = mapOf<String, Any>(
                    "chatId" to resolvedChatId,
                    "participantUids" to liveParticipants,
                    "senderId" to uid,
                    "senderName" to senderName,
                    "messageType" to "text",
                    "text" to encodedText,
                    "deliveredTo" to listOf(uid),
                    "readBy" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                val rawCounts = (chatSnap.get("unreadCounts") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedCounts = liveParticipants.associateWith { participant ->
                    if (participant == uid) 0L
                    else ((rawCounts[participant] as? Number)?.toLong() ?: 0L) + 1L
                }

                val rawReadAt = (chatSnap.get("lastReadAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedReadAt = rawReadAt.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedReadAt[uid] = FieldValue.serverTimestamp()

                val rawDeliveredAt = (chatSnap.get("lastDeliveredAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedDeliveredAt = rawDeliveredAt.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedDeliveredAt[uid] = FieldValue.serverTimestamp()

                tx.set(msgRef, msgData)
                tx.update(
                    chatRef,
                    mapOf(
                        "lastMessageText" to preview.take(300),
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "unreadCounts" to updatedCounts,
                        "lastDeliveredAt" to updatedDeliveredAt,
                        "lastReadAt" to updatedReadAt,
                        "hiddenForUids" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$resolvedChatId/messages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun sendMediaMessage(
        chat: Chat,
        sender: PublicUser,
        payload: EncodedMediaPayload,
        caption: String?,
        bombDurationSec: Int? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val mediaId = feedRepository.uploadChunkedMedia(
                payload = payload,
                scope = "chat",
                allowedUids = chat.participantUids
            ).getOrThrow()
            val label = caption?.trim()?.takeIf { it.isNotBlank() }
                ?: when {
                    payload.isVideo -> "Video adjunto"
                    payload.isHd -> "Foto HD"
                    else -> "Foto adjunta"
                }
            val safeBomb = bombDurationSec?.takeIf { it > 0 }?.coerceIn(1, 3600)
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "media",
                "text" to label.take(4000),
                "mediaId" to mediaId,
                "mediaType" to if (payload.isVideo) "video" else "image",
                "mediaPreviewData" to payload.previewDataUri?.takeIf { it.length <= 300000 },
                "mediaAspectRatio" to payload.aspectRatio,
                "bombDurationSec" to safeBomb?.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val preview = if (safeBomb != null) "💣 $label (${safeBomb}s)" else label.take(300)
            commitMessageAndUpdateChat(chat.id, uid, preview, msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendGifMessage(
        chat: Chat,
        sender: PublicUser,
        gifUrl: String,
        aspectRatio: Double = 1.0,
        title: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val cleanUrl = gifUrl.trim()
        if (cleanUrl.isBlank() || cleanUrl.length > 300_000) {
            return Result.failure(IllegalArgumentException("URL de GIF no válida"))
        }
        return try {
            val safeAspect = aspectRatio.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(0.4, 3.0) ?: 1.0
            val label = title?.trim()?.takeIf { it.isNotBlank() }?.take(120) ?: "GIF"
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "media",
                "text" to label,
                "mediaType" to "image",
                "mediaPreviewData" to cleanUrl,
                "mediaAspectRatio" to safeAspect,
                "documentName" to com.example.core.StickerCreatorEngine.TAG_GIF,
                "documentMimeType" to "image/gif",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commitMessageAndUpdateChat(chat.id, uid, "GIF", msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendLocalGifMessage(
        chat: Chat,
        sender: PublicUser,
        payload: EncodedMediaPayload
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val mediaId = feedRepository.uploadChunkedMedia(
                payload = payload,
                scope = "chat",
                allowedUids = chat.participantUids
            ).getOrThrow()
            val safeAspect = payload.aspectRatio.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(0.4, 3.0) ?: 1.0
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "media",
                "text" to "GIF",
                "mediaId" to mediaId,
                "mediaType" to "image",
                "mediaPreviewData" to payload.previewDataUri?.takeIf { it.length <= 300_000 },
                "mediaAspectRatio" to safeAspect,
                "documentName" to com.example.core.StickerCreatorEngine.TAG_GIF,
                "documentMimeType" to payload.mimeType.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commitMessageAndUpdateChat(chat.id, uid, "GIF", msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendStickerMessage(
        chat: Chat,
        sender: PublicUser,
        payload: EncodedMediaPayload,
        isVideo: Boolean,
        hasSound: Boolean,
        durationSec: Int = 1,
        label: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val mediaId = feedRepository.uploadChunkedMedia(
                payload = payload,
                scope = "chat",
                allowedUids = chat.participantUids
            ).getOrThrow()
            val subtypeTag = when {
                isVideo && hasSound -> com.example.core.StickerCreatorEngine.TAG_STICKER_VIDEO_SOUND
                isVideo -> com.example.core.StickerCreatorEngine.TAG_STICKER_VIDEO_MUTED
                else -> com.example.core.StickerCreatorEngine.TAG_STICKER_IMAGE
            }
            val cleanLabel = label?.trim()?.takeIf { it.isNotBlank() }?.take(120)
                ?: if (isVideo && hasSound) "Sticker con sonido" else "Sticker"
            val safeAspect = payload.aspectRatio.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(0.4, 3.0) ?: 1.0
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "media",
                "text" to cleanLabel,
                "mediaId" to mediaId,
                "mediaType" to if (isVideo) "video" else "image",
                "mediaPreviewData" to payload.previewDataUri?.takeIf { it.length <= 300_000 },
                "mediaAspectRatio" to safeAspect,
                "audioDurationSec" to if (isVideo) durationSec.coerceIn(1, 300).toLong() else null,
                "documentName" to subtypeTag,
                "documentMimeType" to payload.mimeType.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val preview = if (isVideo && hasSound) "🔊 Sticker con sonido" else "Sticker"
            commitMessageAndUpdateChat(chat.id, uid, preview, msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendAudioMessage(
        chat: Chat,
        sender: PublicUser,
        payload: EncodedMediaPayload,
        durationSec: Int,
        bombDurationSec: Int? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val safeDuration = durationSec.coerceIn(1, 300)
            val mediaId = feedRepository.uploadChunkedMedia(
                payload = payload,
                scope = "chat",
                allowedUids = chat.participantUids
            ).getOrThrow()

            val formatted = formatVoiceDuration(safeDuration)
            val label = "Nota de voz ($formatted)"
            val safeBomb = bombDurationSec?.takeIf { it > 0 }?.coerceIn(1, 3600)
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "media",
                "text" to label,
                "mediaId" to mediaId,
                "mediaType" to "audio",
                "audioDurationSec" to safeDuration.toLong(),
                "bombDurationSec" to safeBomb?.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val preview = if (safeBomb != null) "💣 🎤 $label (${safeBomb}s)" else "🎤 $label"
            commitMessageAndUpdateChat(chat.id, uid, preview, msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendDocumentMessage(
        chat: Chat,
        sender: PublicUser,
        payload: EncodedDocumentPayload
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val mediaPayload = EncodedMediaPayload(
                mimeType = payload.mimeType,
                previewDataUri = null,
                fullBytes = payload.fullBytes,
                aspectRatio = 1.0,
                isVideo = false,
                isAudio = false
            )
            val mediaId = feedRepository.uploadChunkedMedia(
                payload = mediaPayload,
                scope = "chat",
                allowedUids = chat.participantUids
            ).getOrThrow()

            val cleanName = payload.fileName.trim().ifBlank { "Documento_VYB" }.take(200)
            val cleanMime = payload.mimeType.trim().ifBlank { "application/octet-stream" }.take(100)
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "document",
                "text" to cleanName,
                "mediaId" to mediaId,
                "documentName" to cleanName,
                "documentMimeType" to cleanMime,
                "documentSizeBytes" to payload.sizeBytes.coerceAtLeast(1L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commitMessageAndUpdateChat(chat.id, uid, "📄 $cleanName".take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendLocationMessage(
        chat: Chat,
        sender: PublicUser,
        latitude: Double,
        longitude: Double,
        label: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val safeLat = latitude.coerceIn(-90.0, 90.0)
            val safeLng = longitude.coerceIn(-180.0, 180.0)
            val cleanLabel = label.trim().ifBlank { "Ubicación actual" }.take(140)
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "location",
                "text" to "Ubicación: $cleanLabel",
                "locationLat" to safeLat,
                "locationLng" to safeLng,
                "locationLabel" to cleanLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commitMessageAndUpdateChat(chat.id, uid, "📍 $cleanLabel".take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendContactMessage(
        chat: Chat,
        sender: PublicUser,
        contact: SavedContact
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val contactUid = contact.contactUid.trim().take(128)
            require(contactUid.isNotBlank()) { "El contacto no tiene identificador válido." }
            val contactName = contact.displayName.trim().ifBlank { "Contacto VYB" }.take(60)
            val contactUsername = contact.username.trim().ifBlank { "usuario" }.take(30)
            val contactAvatar = contact.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200000 }
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "contact",
                "text" to "Contacto compartido: $contactName (@$contactUsername)",
                "sharedContactUid" to contactUid,
                "sharedContactName" to contactName,
                "sharedContactUsername" to contactUsername,
                "sharedContactAvatarUrl" to contactAvatar,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commitMessageAndUpdateChat(chat.id, uid, "👤 Contacto: $contactName".take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendPollMessage(
        chat: Chat,
        sender: PublicUser,
        question: String,
        options: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val cleanQuestion = question.trim().take(240)
            require(cleanQuestion.isNotBlank()) { "Escribe una pregunta para la encuesta." }
            val cleanOptions = options.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(6)
            require(cleanOptions.size >= 2) { "Agrega al menos 2 opciones válidas." }
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "poll",
                "text" to "Encuesta: $cleanQuestion",
                "pollQuestion" to cleanQuestion,
                "pollOptions" to cleanOptions,
                "pollVotes" to emptyMap<String, List<String>>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitMessageAndUpdateChat(chat.id, uid, "📊 $cleanQuestion".take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun votePollOption(
        chatId: String,
        messageId: String,
        optionIndex: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (optionIndex !in 0..5) {
            return Result.failure(IllegalArgumentException("Opción de encuesta no válida."))
        }
        val msgRef = db.collection("chats").document(chatId).collection("messages").document(messageId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (!snap.exists() || snap.getBoolean("deletedForEveryone") == true) {
                    return@runTransaction null
                }
                val optionsList = (snap.get("pollOptions") as? List<*>) ?: emptyList<Any>()
                if (optionIndex >= optionsList.size) {
                    throw IllegalArgumentException("Opción fuera de rango.")
                }

                val rawVotes = (snap.get("pollVotes") as? Map<*, *>) ?: emptyMap<String, Any>()
                val nextVotes = mutableMapOf<String, MutableList<String>>()
                rawVotes.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val voters = (v as? List<*>)?.mapNotNull { it as? String }?.toMutableList()
                        ?: mutableListOf()
                    if (voters.isNotEmpty()) {
                        nextVotes[key] = voters
                    }
                }

                val targetKey = optionIndex.toString()
                val alreadyVotedThisOption = nextVotes[targetKey]?.contains(uid) == true

                // Single choice: remove prior vote from any other option first
                val keysToRemove = mutableListOf<String>()
                nextVotes.forEach { (key, voters) ->
                    if (key != targetKey && voters.remove(uid) && voters.isEmpty()) {
                        keysToRemove.add(key)
                    }
                }
                keysToRemove.forEach { nextVotes.remove(it) }

                if (alreadyVotedThisOption) {
                    val list = nextVotes[targetKey]
                    if (list != null) {
                        list.remove(uid)
                        if (list.isEmpty()) nextVotes.remove(targetKey)
                    }
                } else {
                    val list = nextVotes.getOrPut(targetKey) { mutableListOf() }
                    if (uid !in list) list.add(uid)
                }

                val immutableVotes = nextVotes.mapValues { it.value.toList() }
                tx.update(
                    msgRef,
                    mapOf(
                        "pollVotes" to immutableVotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun editTextMessage(chatId: String, message: ChatMessage, newText: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val clean = newText.trim().take(4000)
            require(clean.isNotBlank()) { "El mensaje editado no puede quedar vacío." }
            require(message.senderId == uid) { "Solo puedes editar tus propios mensajes." }
            require(message.messageType == "text" && message.deletedForEveryone != true && message.bombDurationSec == null) {
                "Este mensaje no se puede editar."
            }
            val createdSec = message.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)
            val nowSec = System.currentTimeMillis() / 1000L
            require(nowSec - createdSec <= 3600L) { "El límite de 1 hora para editar este mensaje ya venció." }

            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document(message.id)
            msgRef.update(
                mapOf(
                    "text" to clean,
                    "editedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            try {
                val chatSnap = chatRef.get().await()
                val lastSender = chatSnap.getString("lastMessageSenderId")
                val lastTs = chatSnap.getTimestamp("lastMessageAt")
                val isLikelyLast = lastSender == uid && (
                    lastTs == null || message.createdAt == null ||
                        kotlin.math.abs(lastTs.seconds - message.createdAt.seconds) <= 2L
                    )
                if (isLikelyLast) {
                    val maskedPreview = MessageUnlockEvaluator.maskedChatPreview(
                        message.unlockConfig?.takeIf { !it.isUnlocked }
                    )
                    chatRef.update(
                        mapOf(
                            "lastMessageText" to (maskedPreview ?: clean.take(300)),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun transformUnreadMessageUnlockConfig(
        chatId: String,
        message: ChatMessage,
        unlockConfig: MessageUnlockConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            require(message.senderId == uid) { "Solo puedes transformar tus propios mensajes." }
            require(message.messageType == "text") { "Solo los mensajes de texto pueden transformarse." }
            require(message.deletedForEveryone != true) { "Este mensaje fue eliminado." }
            require(message.bombDurationSec == null) { "No se puede transformar un mensaje temporal." }
            require(message.readBy.none { it != uid }) { "Este mensaje ya fue leído por el destinatario." }
            val normalized = unlockConfig.copy(isUnlocked = false)
            require(normalized.type != MessageUnlockType.NONE) { "Selecciona un modo de transformación válido." }

            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document(message.id)
            msgRef.update(
                mapOf(
                    "unlockConfig" to normalized.toFirestoreMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            try {
                val chatSnap = chatRef.get().await()
                val lastSender = chatSnap.getString("lastMessageSenderId")
                val lastTs = chatSnap.getTimestamp("lastMessageAt")
                val isLikelyLast = lastSender == uid && (
                    lastTs == null || message.createdAt == null ||
                        kotlin.math.abs(lastTs.seconds - message.createdAt.seconds) <= 2L
                    )
                val masked = MessageUnlockEvaluator.maskedChatPreview(normalized)
                if (isLikelyLast && masked != null) {
                    chatRef.update(
                        mapOf(
                            "lastMessageText" to masked,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun unlockLockedMessage(
        chatId: String,
        message: ChatMessage
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val currentCfg = message.unlockConfig
                ?: return Result.failure(IllegalStateException("Este mensaje no tiene llave activa."))
            if (currentCfg.isUnlocked) return Result.success(Unit)
            require(message.senderId != uid) { "Solo el receptor puede abrir definitivamente este mensaje." }
            val unlockedMap = currentCfg.copy(isUnlocked = true).toFirestoreMap()
            val msgRef = db.collection("chats").document(chatId).collection("messages").document(message.id)
            msgRef.update(
                mapOf(
                    "unlockConfig" to unlockedMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForEveryone(chatId: String, message: ChatMessage): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            require(message.senderId == uid) { "Solo puedes eliminar tus propios mensajes para todos." }
            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document(message.id)
            msgRef.update(
                mapOf(
                    "deletedForEveryone" to true,
                    "text" to "",
                    "mediaId" to FieldValue.delete(),
                    "mediaType" to FieldValue.delete(),
                    "mediaPreviewData" to FieldValue.delete(),
                    "mediaAspectRatio" to FieldValue.delete(),
                    "audioDurationSec" to FieldValue.delete(),
                    "documentName" to FieldValue.delete(),
                    "documentMimeType" to FieldValue.delete(),
                    "documentSizeBytes" to FieldValue.delete(),
                    "locationLat" to FieldValue.delete(),
                    "locationLng" to FieldValue.delete(),
                    "locationLabel" to FieldValue.delete(),
                    "sharedContactUid" to FieldValue.delete(),
                    "sharedContactName" to FieldValue.delete(),
                    "sharedContactUsername" to FieldValue.delete(),
                    "sharedContactAvatarUrl" to FieldValue.delete(),
                    "pollQuestion" to FieldValue.delete(),
                    "pollOptions" to FieldValue.delete(),
                    "pollVotes" to FieldValue.delete(),
                    "aiSummaryTopic" to FieldValue.delete(),
                    "aiSummaryMain" to FieldValue.delete(),
                    "aiSummaryDecisions" to FieldValue.delete(),
                    "aiSummaryTasks" to FieldValue.delete(),
                    "bombDurationSec" to FieldValue.delete(),
                    "bombTriggeredAt" to FieldValue.delete(),
                    "unlockConfig" to FieldValue.delete(),
                    "editedAt" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            try {
                val chatSnap = chatRef.get().await()
                val lastSender = chatSnap.getString("lastMessageSenderId")
                val lastTs = chatSnap.getTimestamp("lastMessageAt")
                val isLikelyLast = lastSender == uid && (
                    lastTs == null || message.createdAt == null ||
                        kotlin.math.abs(lastTs.seconds - message.createdAt.seconds) <= 2L
                    )
                if (isLikelyLast) {
                    chatRef.update(
                        mapOf(
                            "lastMessageText" to "Mensaje eliminado",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun triggerBombMessage(chatId: String, messageId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val msgRef = db.collection("chats").document(chatId).collection("messages").document(messageId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (!snap.exists()) return@runTransaction null
                val senderId = snap.getString("senderId")
                val bombDur = snap.getLong("bombDurationSec")
                val alreadyTriggered = snap.get("bombTriggeredAt") != null
                val deleted = snap.getBoolean("deletedForEveryone") == true
                if (senderId != null && senderId != uid && bombDur != null && !alreadyTriggered && !deleted) {
                    tx.update(
                        msgRef,
                        mapOf(
                            "bombTriggeredAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun explodeBombMessage(chatId: String, message: ChatMessage): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val chatRef = db.collection("chats").document(chatId)
        val msgRef = chatRef.collection("messages").document(message.id)
        com.example.core.BitmapMemoryCache.evictAllForMedia(
            dataUri = message.mediaPreviewData,
            mediaId = message.mediaId,
            cacheDir = null
        )
        return try {
            msgRef.delete().await()
            val mediaId = message.mediaId
            if (!mediaId.isNullOrBlank()) {
                runCatching { feedRepository.deleteChunkedMedia(mediaId) }
            }
            try {
                val chatSnap = chatRef.get().await()
                val lastSender = chatSnap.getString("lastMessageSenderId")
                val lastTs = chatSnap.getTimestamp("lastMessageAt")
                val isLikelyLast = lastSender == message.senderId && (
                    lastTs == null || message.createdAt == null ||
                        kotlin.math.abs(lastTs.seconds - message.createdAt.seconds) <= 2L
                    )
                if (isLikelyLast) {
                    val remainingSnaps = chatRef.collection("messages")
                        .whereArrayContains("participantUids", uid)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(5L)
                        .get()
                        .await()
                    val previousMsg = remainingSnaps.documents
                        .mapNotNull { doc ->
                            runCatching {
                                doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            }.getOrNull()
                        }
                        .firstOrNull { it.id != message.id && it.messageType != "bomb_destroyed_ghost" }

                    val updates = if (previousMsg != null) {
                        buildMap<String, Any> {
                            put("lastMessageText", formatRemainingMessagePreview(previousMsg).take(300))
                            put("lastMessageSenderId", previousMsg.senderId.take(128))
                            previousMsg.createdAt?.let { put("lastMessageAt", it) }
                            put("updatedAt", FieldValue.serverTimestamp())
                        }
                    } else {
                        mapOf(
                            "lastMessageText" to "",
                            "lastMessageSenderId" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    }
                    chatRef.update(updates).await()
                }
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    private fun formatRemainingMessagePreview(msg: ChatMessage): String {
        if (msg.deletedForEveryone == true) return "Mensaje eliminado"
        return when (msg.messageType) {
            "media" -> if (msg.mediaType == "video") {
                msg.text.trim().ifBlank { "🎬 Vídeo" }
            } else {
                msg.text.trim().ifBlank { "📷 Foto" }
            }
            "audio" -> "🎙️ Nota de voz"
            "document" -> "📄 ${msg.documentName?.trim()?.ifBlank { null } ?: "Documento"}"
            "location" -> "📍 ${msg.locationLabel?.trim()?.ifBlank { null } ?: "Ubicación"}"
            "contact" -> "👤 ${msg.sharedContactName?.trim()?.ifBlank { null } ?: "Contacto"}"
            "poll" -> "📊 ${msg.pollQuestion?.trim()?.ifBlank { null } ?: "Encuesta"}"
            "sinpe" -> "💸 Cuenta compartida"
            "bill_split" -> "🧾 ${msg.billSplitTitle?.trim()?.ifBlank { null } ?: "Dividir cuenta"}"
            "buzz" -> msg.text.trim().ifBlank { "⚡ Bip" }
            else -> msg.text.trim()
        }
    }

    suspend fun sendSinpeCardMessage(
        chat: Chat,
        sender: PublicUser,
        senderPhone: String?,
        totalAmount: Long,
        splitCount: Int,
        reason: String,
        senderBank: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val safeTotal = totalAmount.coerceAtLeast(1L)
            val safeSplit = splitCount.coerceIn(1, 50)
            val perPerson = ((safeTotal + safeSplit - 1) / safeSplit).coerceAtLeast(1L)
            val cleanReason = reason.trim().ifBlank { "Cuenta compartida" }.take(200)
            val summaryText = "Cuenta compartida: ₡$safeTotal · $cleanReason"
            val resolvedBank = senderBank?.trim()?.takeIf { it.isNotBlank() }
                ?: sender.sinpeBank.trim().takeIf { it.isNotBlank() }
                ?: ""

            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "sinpe",
                "text" to summaryText,
                "sinpeAmount" to safeTotal,
                "sinpePerPerson" to perPerson,
                "sinpeReason" to cleanReason,
                "sinpeRecipientUid" to uid,
                "sinpeRecipientName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "sinpeRecipientPhone" to (UserRepository.formatCrPhone(senderPhone) ?: "No configurado").take(20),
                "sinpeRecipientBank" to resolvedBank.take(60),
                "sinpeSplitCount" to safeSplit.toLong(),
                "sinpeStatus" to "pending",
                "sinpePaidByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            commitMessageAndUpdateChat(chat.id, uid, summaryText.take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun authorizeSinpePayment(chatId: String, message: ChatMessage): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val msgRef = db.collection("chats").document(chatId)
            .collection("messages").document(message.id)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (!snap.exists()) {
                    throw IllegalStateException("La cuenta compartida ya no existe.")
                }
                val currentStatus = snap.getString("sinpeStatus") ?: "pending"
                if (currentStatus == "completed") {
                    return@runTransaction null
                }
                val existingPaid = (snap.get("sinpePaidByUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val updatedPaid = (existingPaid + uid).distinct()
                val expectedPayers = ((snap.getLong("sinpeSplitCount") ?: message.sinpeSplitCount ?: 1L).toInt())
                    .coerceAtLeast(1)
                val recipientUid = snap.getString("sinpeRecipientUid") ?: message.sinpeRecipientUid
                val participants = (snap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?: message.participantUids
                val isRecipient = recipientUid == uid
                val newStatus = if (
                    isRecipient ||
                    updatedPaid.size >= expectedPayers ||
                    participants.size <= 2
                ) {
                    "completed"
                } else {
                    "pending"
                }
                tx.update(
                    msgRef,
                    mapOf(
                        "sinpeStatus" to newStatus,
                        "sinpePaidByUids" to updatedPaid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun sendBillSplitMessage(
        chat: Chat,
        sender: PublicUser,
        title: String,
        subtotalColones: Long,
        includeServiceTenPercent: Boolean,
        splitCount: Int,
        itemBreakdown: List<String> = emptyList(),
        receiptPreviewData: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val safeSubtotal = subtotalColones.coerceAtLeast(1L)
            val serviceAmount = if (includeServiceTenPercent) (safeSubtotal * 10L) / 100L else 0L
            val grandTotal = safeSubtotal + serviceAmount
            val safeSplit = splitCount.coerceIn(1, 50)
            val perPerson = ((grandTotal + safeSplit - 1) / safeSplit).coerceAtLeast(1L)
            val cleanTitle = title.trim().ifBlank { "Cuenta compartida" }.take(200)
            val cleanItems = itemBreakdown
                .map { it.trim().take(120) }
                .filter { it.isNotBlank() }
                .take(30)
            val safeReceipt = receiptPreviewData?.takeIf { it.isNotBlank() && it.length <= 250_000 }
            val summaryText = "Dividir cuenta: ₡$grandTotal · $cleanTitle (₡$perPerson c/u)"

            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "bill_split",
                "text" to summaryText,
                "billSplitTotal" to grandTotal,
                "billSplitPerPerson" to perPerson,
                "billSplitTitle" to cleanTitle,
                "billSplitIncludeService" to includeServiceTenPercent,
                "billSplitServiceAmount" to serviceAmount,
                "billSplitItems" to cleanItems.takeIf { it.isNotEmpty() },
                "billSplitCount" to safeSplit.toLong(),
                "billSplitStatus" to "pending",
                "billSplitSettledUids" to emptyList<String>(),
                "billSplitReceiptPreview" to safeReceipt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            commitMessageAndUpdateChat(chat.id, uid, summaryText.take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun toggleBillSplitSettled(chatId: String, message: ChatMessage): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val msgRef = db.collection("chats").document(chatId)
            .collection("messages").document(message.id)
        return try {
            var nowSettled = false
            db.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Esta cuenta dividida ya no existe.")
                }
                val isLegacy = snap.getString("messageType") == "sinpe"
                if (isLegacy) {
                    val existingPaid = (snap.get("sinpePaidByUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val updatedPaid = (existingPaid + uid).distinct()
                    val expectedCount = ((snap.getLong("sinpeSplitCount") ?: message.sinpeSplitCount ?: 1L).toInt())
                        .coerceAtLeast(1)
                    val newStatus = if (updatedPaid.size >= expectedCount) "completed" else "pending"
                    nowSettled = true
                    tx.update(
                        msgRef,
                        mapOf(
                            "sinpeStatus" to newStatus,
                            "sinpePaidByUids" to updatedPaid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val existingSettled = (snap.get("billSplitSettledUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val updatedSettled = if (uid in existingSettled) {
                        nowSettled = false
                        existingSettled.filterNot { it == uid }
                    } else {
                        nowSettled = true
                        (existingSettled + uid).distinct()
                    }
                    val expectedCount = ((snap.getLong("billSplitCount") ?: message.billSplitCount ?: 1L).toInt())
                        .coerceAtLeast(1)
                    val newStatus = if (updatedSettled.size >= expectedCount) "completed" else "pending"
                    tx.update(
                        msgRef,
                        mapOf(
                            "billSplitStatus" to newStatus,
                            "billSplitSettledUids" to updatedSettled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(nowSettled)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun shareAiSummaryMessage(
        chat: Chat,
        sender: PublicUser,
        summary: StructuredChatSummary
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val cleanTopic = summary.topic.trim().take(100)
            val summaryLabel = if (cleanTopic.isNotBlank()) {
                "Resumen del chat · $cleanTopic"
            } else {
                "Resumen del chat"
            }
            val msgData = mapOf<String, Any?>(
                "chatId" to chat.id,
                "participantUids" to chat.participantUids,
                "senderId" to uid,
                "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                "messageType" to "ai_summary",
                "text" to summaryLabel.take(300),
                "aiSummaryTopic" to cleanTopic.takeIf { it.isNotBlank() },
                "aiSummaryMain" to summary.mainPoint.take(1500),
                "aiSummaryDecisions" to summary.decisions.take(30),
                "aiSummaryTasks" to summary.pendingTasks.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            commitMessageAndUpdateChat(chat.id, uid, summaryLabel.take(300), msgData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendBuzzMessage(
        chat: Chat,
        sender: PublicUser
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val chatRef = db.collection("chats").document(chat.id)
        val msgRef = chatRef.collection("messages").document()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("America/Costa_Rica")
        }.format(Date())
        return try {
            db.runTransaction { tx ->
                val chatSnap = tx.get(chatRef)
                if (!chatSnap.exists()) {
                    throw IllegalStateException("La conversación ya no existe o fue eliminada.")
                }

                val liveParticipants = (chatSnap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.takeIf { it.isNotEmpty() }
                    ?: chat.participantUids.ifEmpty { listOf(uid) }

                val rawBuzzCounts = (chatSnap.get("buzzCounts") as? Map<*, *>) ?: emptyMap<String, Any>()
                val rawBuzzDates = (chatSnap.get("buzzDates") as? Map<*, *>) ?: emptyMap<String, Any>()
                val oldDate = (rawBuzzDates[uid] as? String) ?: ""
                val oldCount = if (oldDate == today) {
                    (rawBuzzCounts[uid] as? Number)?.toLong() ?: 0L
                } else {
                    0L
                }
                if (oldCount >= 3L) {
                    throw IllegalStateException("Ya usaste tus 3 bips de hoy en este chat.")
                }
                val nextCount = oldCount + 1L

                val updatedBuzzCounts = rawBuzzCounts.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val num = (v as? Number)?.toLong() ?: return@mapNotNull null
                        key to num
                    }
                    .toMap()
                    .toMutableMap()
                updatedBuzzCounts[uid] = nextCount

                val updatedBuzzDates = rawBuzzDates.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v as? String ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedBuzzDates[uid] = today

                val rawCounts = (chatSnap.get("unreadCounts") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedCounts = liveParticipants.associateWith { participant ->
                    if (participant == uid) 0L
                    else ((rawCounts[participant] as? Number)?.toLong() ?: 0L) + 1L
                }

                val rawReadAt = (chatSnap.get("lastReadAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedReadAt = rawReadAt.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedReadAt[uid] = FieldValue.serverTimestamp()

                val rawDeliveredAt = (chatSnap.get("lastDeliveredAt") as? Map<*, *>) ?: emptyMap<String, Any>()
                val updatedDeliveredAt = rawDeliveredAt.entries
                    .mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val value = v ?: return@mapNotNull null
                        key to value
                    }
                    .toMap()
                    .toMutableMap()
                updatedDeliveredAt[uid] = FieldValue.serverTimestamp()

                val msgData = mapOf(
                    "chatId" to chat.id,
                    "participantUids" to liveParticipants,
                    "senderId" to uid,
                    "senderName" to sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60),
                    "messageType" to "buzz",
                    "text" to "Bip",
                    "deliveredTo" to listOf(uid),
                    "readBy" to listOf(uid),
                    "buzzProcessedBy" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(msgRef, msgData)
                tx.update(
                    chatRef,
                    mapOf(
                        "buzzCounts" to updatedBuzzCounts,
                        "buzzDates" to updatedBuzzDates,
                        "lastMessageText" to "Bip",
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "unreadCounts" to updatedCounts,
                        "lastDeliveredAt" to updatedDeliveredAt,
                        "lastReadAt" to updatedReadAt,
                        "hiddenForUids" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun markBuzzMessagesProcessed(
        chatId: String,
        messageIds: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val cleanIds = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        return try {
            cleanIds.chunked(40).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msgId ->
                    val ref = db.collection("chats").document(chatId)
                        .collection("messages").document(msgId)
                    batch.update(
                        ref,
                        mapOf(
                            "buzzProcessedBy" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages")
            Result.failure(e)
        }
    }

    private suspend fun commitMessageAndUpdateChat(
        chatId: String,
        senderUid: String,
        lastPreview: String,
        msgData: Map<String, Any?>
    ) {
        val chatRef = db.collection("chats").document(chatId)
        val msgRef = chatRef.collection("messages").document()
        val baseCleanMsg = msgData.mapNotNull { (k, v) -> v?.let { k to it } }.toMap().toMutableMap()

        val rawParticipants = (baseCleanMsg["participantUids"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val liveParticipants = buildList {
            rawParticipants.forEach { if (it !in this) add(it) }
            if (senderUid !in this) add(senderUid)
        }

        baseCleanMsg["participantUids"] = liveParticipants
        baseCleanMsg["deliveredTo"] = listOf(senderUid)
        baseCleanMsg["readBy"] = listOf(senderUid)

        val batch = db.batch()
        batch.set(msgRef, baseCleanMsg)

        val moreChatUpdates = mutableListOf<Any>(
            FieldPath.of("lastMessageSenderId"), senderUid,
            FieldPath.of("lastMessageAt"), FieldValue.serverTimestamp(),
            FieldPath.of("lastDeliveredAt", senderUid), FieldValue.serverTimestamp(),
            FieldPath.of("lastReadAt", senderUid), FieldValue.serverTimestamp(),
            FieldPath.of("typingStatus", senderUid), "idle",
            FieldPath.of("typingUpdatedAt", senderUid), FieldValue.serverTimestamp(),
            FieldPath.of("hiddenForUids"), emptyList<String>(),
            FieldPath.of("updatedAt"), FieldValue.serverTimestamp()
        )
        liveParticipants.forEach { participant ->
            moreChatUpdates.add(FieldPath.of("unreadCounts", participant))
            moreChatUpdates.add(if (participant == senderUid) 0L else FieldValue.increment(1L))
        }
        batch.update(
            chatRef,
            FieldPath.of("lastMessageText"),
            lastPreview.take(300),
            *moreChatUpdates.toTypedArray()
        )
        batch.commit().await()
    }

    suspend fun updateTypingStatus(chatId: String, status: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (chatId.isBlank()) return Result.failure(IllegalArgumentException("Chat inválido"))
        val safeStatus = when (status) {
            "typing", "recording", "idle" -> status
            else -> "idle"
        }
        return try {
            db.collection("chats").document(chatId).update(
                FieldPath.of("typingStatus", uid), safeStatus,
                FieldPath.of("typingUpdatedAt", uid), FieldValue.serverTimestamp(),
                FieldPath.of("updatedAt"), FieldValue.serverTimestamp()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun forwardMessage(
        sourceMessage: ChatMessage,
        targetChat: Chat,
        sender: PublicUser
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (sourceMessage.deletedForEveryone == true) {
            return Result.failure(IllegalArgumentException("No se puede reenviar un mensaje eliminado."))
        }
        if (sourceMessage.bombDurationSec != null || sourceMessage.unlockConfig?.isActiveLocked() == true) {
            return Result.failure(IllegalArgumentException("No se pueden reenviar mensajes temporales o bloqueados."))
        }
        val senderName = sender.displayName.trim().ifBlank { "Usuario VYB" }.take(60)
        return try {
            val targetParticipants = targetChat.participantUids.ifEmpty { listOf(uid) }
            val reuploadedMediaId: String? = sourceMessage.mediaId?.takeIf { it.isNotBlank() }?.let { srcId ->
                val downloaded = feedRepository.downloadChunkedMedia(srcId).getOrThrow()
                val payload = EncodedMediaPayload(
                    mimeType = downloaded.first,
                    previewDataUri = sourceMessage.mediaPreviewData,
                    fullBytes = downloaded.second,
                    aspectRatio = sourceMessage.mediaAspectRatio ?: 1.0,
                    isVideo = sourceMessage.mediaType == "video",
                    isAudio = sourceMessage.mediaType == "audio"
                )
                feedRepository.uploadChunkedMedia(
                    payload = payload,
                    scope = "chat",
                    allowedUids = targetParticipants
                ).getOrThrow()
            }

            val baseData = mutableMapOf<String, Any?>(
                "chatId" to targetChat.id,
                "participantUids" to targetParticipants,
                "senderId" to uid,
                "senderName" to senderName,
                "forwarded" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val preview: String = when (sourceMessage.messageType) {
                "media" -> {
                    val mType = sourceMessage.mediaType?.takeIf { it in setOf("image", "video", "audio") } ?: "image"
                    val label = sourceMessage.text.ifBlank {
                        when (mType) {
                            "video" -> "Video adjunto"
                            "audio" -> "Nota de voz"
                            else -> "Foto adjunta"
                        }
                    }.take(4000)
                    baseData["messageType"] = "media"
                    baseData["text"] = label
                    baseData["mediaId"] = reuploadedMediaId
                    baseData["mediaType"] = mType
                    baseData["mediaPreviewData"] = sourceMessage.mediaPreviewData?.takeIf { it.length <= 300000 }
                    baseData["mediaAspectRatio"] = sourceMessage.mediaAspectRatio?.takeIf { it > 0.0 && it <= 5.0 }
                    baseData["audioDurationSec"] = sourceMessage.audioDurationSec?.coerceIn(1L, 300L)
                    "↪ $label"
                }
                "document" -> {
                    val docName = (sourceMessage.documentName ?: "Documento").take(200)
                    baseData["messageType"] = "document"
                    baseData["text"] = sourceMessage.text.ifBlank { docName }.take(4000)
                    baseData["mediaId"] = reuploadedMediaId
                    baseData["documentName"] = docName
                    baseData["documentMimeType"] = (sourceMessage.documentMimeType ?: "application/octet-stream").take(100)
                    baseData["documentSizeBytes"] = sourceMessage.documentSizeBytes?.coerceIn(1L, 15728640L)
                    "↪ Documento: $docName"
                }
                "location" -> {
                    val lat = sourceMessage.locationLat ?: return Result.failure(IllegalArgumentException("Ubicación inválida."))
                    val lng = sourceMessage.locationLng ?: return Result.failure(IllegalArgumentException("Ubicación inválida."))
                    val label = (sourceMessage.locationLabel ?: "Ubicación compartida").take(140)
                    baseData["messageType"] = "location"
                    baseData["text"] = sourceMessage.text.ifBlank { label }.take(4000)
                    baseData["locationLat"] = lat
                    baseData["locationLng"] = lng
                    baseData["locationLabel"] = label
                    "↪ Ubicación: $label"
                }
                "contact" -> {
                    val cUid = sourceMessage.sharedContactUid?.takeIf { it.isNotBlank() }
                        ?: return Result.failure(IllegalArgumentException("Contacto inválido."))
                    val cName = (sourceMessage.sharedContactName ?: "Contacto VYB").take(60)
                    val cUser = (sourceMessage.sharedContactUsername ?: "usuario").take(30)
                    baseData["messageType"] = "contact"
                    baseData["text"] = sourceMessage.text.ifBlank { "Contacto: $cName" }.take(4000)
                    baseData["sharedContactUid"] = cUid
                    baseData["sharedContactName"] = cName
                    baseData["sharedContactUsername"] = cUser
                    baseData["sharedContactAvatarUrl"] = sourceMessage.sharedContactAvatarUrl?.takeIf { it.length <= 200000 }
                    "↪ Contacto: $cName"
                }
                "poll" -> {
                    val q = sourceMessage.pollQuestion?.takeIf { it.isNotBlank() }?.take(240)
                        ?: return Result.failure(IllegalArgumentException("Encuesta inválida."))
                    val opts = sourceMessage.pollOptions?.take(6)?.takeIf { it.size >= 2 }
                        ?: return Result.failure(IllegalArgumentException("Encuesta sin opciones."))
                    baseData["messageType"] = "poll"
                    baseData["text"] = q
                    baseData["pollQuestion"] = q
                    baseData["pollOptions"] = opts
                    baseData["pollVotes"] = emptyMap<String, List<String>>()
                    "↪ Encuesta: $q"
                }
                else -> {
                    val plainText = sourceMessage.text.trim().take(4000)
                    if (plainText.isBlank()) {
                        return Result.failure(IllegalArgumentException("Este mensaje no se puede reenviar."))
                    }
                    baseData["messageType"] = "text"
                    baseData["text"] = plainText
                    "↪ $plainText"
                }
            }

            commitMessageAndUpdateChat(targetChat.id, uid, preview.take(300), baseData)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${targetChat.id}/messages")
            Result.failure(e)
        }
    }

    fun observeStarredMessages(uid: String, pageSize: Long = 200L): Flow<List<StarredMessage>> =
        db.collection("users").document(uid).collection("starred_messages")
            .orderBy("starredAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(1L, 200L))
            .snapshots()
            .map { snap ->
                snap.toObjects(StarredMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.starredAt ?: Timestamp(0, 0) }
            }

    suspend fun starMessage(uid: String, item: StarredMessage): Result<Unit> {
        val cleanUid = uid.trim()
        val cleanMsgId = item.messageId.trim()
        val cleanChatId = item.chatId.trim()
        if (cleanUid.isBlank() || cleanMsgId.isBlank() || cleanChatId.isBlank()) {
            return Result.failure(IllegalArgumentException("Datos del mensaje inválidos."))
        }
        val allowedTypes = setOf(
            "text", "media", "document", "location", "contact",
            "poll", "sinpe", "bill_split", "ai_summary", "buzz"
        )
        val safeType = item.messageType.trim().lowercase(Locale.ROOT).takeIf { it in allowedTypes } ?: "text"
        val payload = hashMapOf<String, Any>(
            "messageId" to cleanMsgId.take(128),
            "chatId" to cleanChatId.take(128),
            "chatTitle" to item.chatTitle.trim().ifBlank { "Chat" }.take(80),
            "senderId" to item.senderId.trim().ifBlank { cleanUid }.take(128),
            "senderName" to item.senderName.trim().ifBlank { "Usuario" }.take(60),
            "previewText" to item.previewText.trim().ifBlank { "Mensaje" }.take(300),
            "messageType" to safeType,
            "messageCreatedAtMs" to item.messageCreatedAtMs.coerceIn(0L, 9_999_999_999_999L),
            "starredAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("users").document(cleanUid)
                .collection("starred_messages").document(cleanMsgId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$cleanUid/starred_messages/$cleanMsgId")
            Result.failure(e)
        }
    }

    suspend fun unstarMessage(uid: String, messageId: String): Result<Unit> {
        val cleanUid = uid.trim()
        val cleanMsgId = messageId.trim()
        if (cleanUid.isBlank() || cleanMsgId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identificador inválido."))
        }
        return try {
            db.collection("users").document(cleanUid)
                .collection("starred_messages").document(cleanMsgId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$cleanUid/starred_messages/$cleanMsgId")
            Result.failure(e)
        }
    }

    suspend fun pinMessage(chatId: String, message: ChatMessage): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (chatId.isBlank() || message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Mensaje inválido para fijar."))
        }
        return try {
            val preview = buildReplyPreviewSnippet(message).take(200)
            val senderName = message.senderName.trim().ifBlank { "Contacto" }.take(60)
            db.collection("chats").document(chatId)
                .update(
                    mapOf(
                        "pinnedMessageId" to message.id.take(128),
                        "pinnedMessagePreview" to preview,
                        "pinnedMessageSenderName" to senderName,
                        "pinnedByUid" to uid,
                        "pinnedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun unpinMessage(chatId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (chatId.isBlank()) return Result.failure(IllegalArgumentException("Chat inválido."))
        return try {
            db.collection("chats").document(chatId)
                .update(
                    mapOf(
                        "pinnedMessageId" to FieldValue.delete(),
                        "pinnedMessagePreview" to FieldValue.delete(),
                        "pinnedMessageSenderName" to FieldValue.delete(),
                        "pinnedByUid" to FieldValue.delete(),
                        "pinnedAt" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun setDisappearingDuration(chatId: String, durationSec: Long): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val safeDuration = if (durationSec in setOf(0L, 86_400L, 604_800L, 7_776_000L)) durationSec else 0L
        return try {
            db.collection("chats").document(chatId)
                .update(
                    mapOf(
                        "disappearingDurationSec" to safeDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun updateGroupControls(
        chatId: String,
        groupDescription: String? = null,
        onlyAdminsCanSend: Boolean? = null,
        adminUids: List<String>? = null,
        inviteCode: String? = null
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (chatId.isBlank()) return Result.failure(IllegalArgumentException("Chat inválido."))
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (groupDescription != null) {
                updates["groupDescription"] = groupDescription.trim().take(300)
            }
            if (onlyAdminsCanSend != null) {
                updates["onlyAdminsCanSend"] = onlyAdminsCanSend
            }
            if (adminUids != null) {
                updates["adminUids"] = adminUids.filter { it.isNotBlank() }.distinct().take(50)
            }
            if (inviteCode != null) {
                updates["inviteCode"] = inviteCode.trim().take(32)
            }
            db.collection("chats").document(chatId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    fun generateGroupInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val part1 = (1..4).map { alphabet.random() }.joinToString("")
        val part2 = (1..4).map { alphabet.random() }.joinToString("")
        return "VYB-$part1-$part2"
    }
}
