package com.example.core

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@Serializable
data class QueuedTextMessage(
    val localId: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatar: String? = null,
    val text: String,
    val bombDurationSec: Int? = null,
    val createdAtMillis: Long,
    val status: String = STATUS_PENDING,
    val attemptCount: Int = 0
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_SENDING = "sending"
        const val STATUS_FAILED = "failed"
    }
}

class OfflineMessageOutboxStore(
    private val storageFile: File
) {
    constructor(context: Context, userId: String) : this(
        File(
            context.applicationContext.filesDir,
            "vyb_offline_outbox_${userId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "default" }}.json"
        )
    )

    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadAll(): List<QueuedTextMessage> = synchronized(lock) {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val rawStored = storageFile.readText()
            if (rawStored.isBlank()) return@runCatching emptyList()
            val decrypted = VybCryptoVault.decryptLocalString(rawStored)
            if (decrypted.isBlank()) emptyList()
            else json.decodeFromString<List<QueuedTextMessage>>(decrypted)
                .sortedBy { it.createdAtMillis }
        }.getOrDefault(emptyList())
    }

    fun saveAll(items: List<QueuedTextMessage>) = synchronized(lock) {
        runCatching {
            storageFile.parentFile?.mkdirs()
            val encoded = json.encodeToString(items.sortedBy { it.createdAtMillis })
            val secured = VybCryptoVault.encryptLocalString(encoded)
            val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmpFile.writeText(secured)
            if (!tmpFile.renameTo(storageFile)) {
                storageFile.writeText(secured)
                tmpFile.delete()
            }
        }
    }

    fun clearAll() = synchronized(lock) {
        runCatching {
            if (storageFile.exists()) storageFile.delete()
        }
    }

    fun enqueue(item: QueuedTextMessage): List<QueuedTextMessage> = synchronized(lock) {
        val current = loadAll().filterNot { it.localId == item.localId }
        val updated = (current + item).sortedBy { it.createdAtMillis }
        saveAll(updated)
        updated
    }

    fun updateStatus(
        localId: String,
        status: String,
        incrementAttempt: Boolean = false
    ): List<QueuedTextMessage> = synchronized(lock) {
        val updated = loadAll().map { item ->
            if (item.localId == localId) {
                item.copy(
                    status = status,
                    attemptCount = if (incrementAttempt) item.attemptCount + 1 else item.attemptCount
                )
            } else {
                item
            }
        }
        saveAll(updated)
        updated
    }

    fun remove(localId: String): List<QueuedTextMessage> = synchronized(lock) {
        val updated = loadAll().filterNot { it.localId == localId }
        saveAll(updated)
        updated
    }

    companion object {
        fun isNetworkOrTransientFailure(error: Throwable?): Boolean {
            if (error == null) return false
            val chain = generateSequence(error) { it.cause }
            for (t in chain) {
                if (t is FirebaseFirestoreException) {
                    return t.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                        t.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ||
                        t.code == FirebaseFirestoreException.Code.ABORTED ||
                        t.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED
                }
                if (t is UnknownHostException || t is SocketTimeoutException || t is IOException) {
                    return true
                }
                val msg = t.message?.lowercase().orEmpty()
                if (msg.contains("offline") ||
                    msg.contains("unavailable") ||
                    msg.contains("network") ||
                    msg.contains("unable to resolve host") ||
                    msg.contains("timeout")
                ) {
                    return true
                }
            }
            return false
        }
    }
}
