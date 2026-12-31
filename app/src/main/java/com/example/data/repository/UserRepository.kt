package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.R
import com.example.core.AuthCredentialHelper
import com.example.core.EncodedMediaPayload
import com.example.core.MediaUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.DirectoryEntry
import com.example.data.model.LiveLocationScope
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.SinpeProfile
import com.example.data.model.SinpeVisibility
import com.google.firebase.Firebase
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import java.security.MessageDigest
import java.text.Normalizer
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión para acceder a VYB.")
    }

    fun observePublicProfile(uid: String): Flow<PublicUser?> = flow {
        val activeUid = requireUserId()
        require(uid.isNotBlank()) { "El ID de usuario es obligatorio." }
        val path = "users_public/$uid"
        emitAll(
            db.collection("users_public").document(uid)
                .snapshots()
                .filter { snap -> snap.exists() || !snap.metadata.isFromCache }
                .map { snap -> snap.toObject(PublicUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePrivateProfile(uid: String): Flow<PrivateUser?> = flow {
        val activeUid = requireUserId()
        require(uid.isNotBlank()) { "El ID de usuario es obligatorio." }
        val path = "users_private/$uid"
        emitAll(
            db.collection("users_private").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeContacts(uid: String): Flow<List<SavedContact>> = flow {
        val activeUid = requireUserId()
        require(uid.isNotBlank()) { "El ID de usuario es obligatorio." }
        val path = "users/$uid/contacts"
        emitAll(
            db.collection("users").document(uid).collection("contacts")
                .orderBy("displayName", Query.Direction.ASCENDING)
                .limit(200L)
                .snapshots()
                .map { snap ->
                    deduplicateContacts(
                        snap.toObjects(SavedContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getPublicUser(uid: String): PublicUser? {
        if (uid.isBlank()) return null
        return try {
            requireUserId()
            db.collection("users_public").document(uid).get().await()
                .toObject(PublicUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users_public/$uid")
            null
        }
    }

    suspend fun getPrivateUser(uid: String): PrivateUser? {
        if (uid.isBlank()) return null
        return try {
            requireUserId()
            db.collection("users_private").document(uid).get().await()
                .toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users_private/$uid")
            null
        }
    }

    suspend fun checkUsernameAvailable(username: String, currentUid: String): Boolean {
        val clean = normalizeUsername(username)
        if (clean.length < 3) return false
        return try {
            requireUserId()
            val doc = db.collection("directory_lookup").document("user_$clean").get().await()
            !doc.exists() || doc.getString("uid") == currentUid
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "directory_lookup/user_$clean")
            true
        }
    }

    suspend fun getSinpeProfile(uid: String): SinpeProfile? {
        if (uid.isBlank()) return null
        return try {
            requireUserId()
            db.collection("sinpe_profiles").document(uid).get().await()
                .toObject(SinpeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun observeSinpeProfile(uid: String): Flow<SinpeProfile?> = flow {
        requireUserId()
        require(uid.isNotBlank()) { "El ID de usuario es obligatorio." }
        emitAll(
            db.collection("sinpe_profiles").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SinpeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    suspend fun saveFullProfile(
        displayName: String,
        rawUsername: String,
        sinpeBank: String,
        rawPhone: String?,
        email: String?,
        quickStatus: String,
        locationLabel: String?,
        bio: String?,
        avatarUrl: String?,
        isVerified: Boolean,
        hasPasswordAuth: Boolean? = null,
        authEmail: String? = null,
        sinpeVisibility: String? = null,
        coverPhotoUrl: String? = null
    ): Result<Unit> {
        val cleanUser = normalizeUsername(rawUsername)
        val trimmedPhoneInput = rawPhone?.trim().orEmpty()
        val cleanPhone = com.example.core.CountryPhoneHelper.toCanonicalLookupKey(rawPhone)
        val cleanStatus = com.example.ui.components.normalizeQuickStatusForStorage(quickStatus)
        val cleanBank = sinpeBank.trim().take(60)
        val cleanEmail = email?.trim()?.lowercase()?.take(120)?.takeIf { it.isNotBlank() }
        var publicPath = "users_public/unauthenticated"
        return try {
            val uid = requireUserId()
            publicPath = "users_public/$uid"
            require(displayName.trim().isNotEmpty()) { "El nombre visible es obligatorio." }
            require(cleanUser.length in 3..30) { "El @usuario debe tener entre 3 y 30 caracteres (letras, números o _)." }
            require(trimmedPhoneInput.isEmpty() || cleanPhone != null) {
                "Ingresa un número de teléfono válido con su código de país."
            }
            require(cleanEmail == null || (cleanEmail.contains("@") && cleanEmail.contains(".") && !cleanEmail.contains(" "))) {
                "Ingresa un correo electrónico válido."
            }

            val (existingPublic, existingPrivate, existingSinpe, usernameDoc) = coroutineScope {
                val pubDef = async { db.collection("users_public").document(uid).get().await() }
                val privDef = async { db.collection("users_private").document(uid).get().await() }
                val sinpeDef = async { runCatching { db.collection("sinpe_profiles").document(uid).get().await() }.getOrNull() }
                val userLookupDef = async { db.collection("directory_lookup").document("user_$cleanUser").get().await() }
                Quad(pubDef.await(), privDef.await(), sinpeDef.await(), userLookupDef.await())
            }

            if (usernameDoc.exists() && usernameDoc.getString("uid") != uid) {
                return Result.failure(IllegalStateException("Ese @usuario ya está en uso."))
            }

            val cleanVisibility = SinpeVisibility.fromKey(
                sinpeVisibility
                    ?: existingPrivate.getString("sinpeVisibility")
                    ?: existingSinpe?.getString("visibility")
                    ?: existingPublic.getString("sinpeVisibility")
            ).key
            val exposePublicSinpe = cleanVisibility == SinpeVisibility.EVERYONE.key

            val oldUsername = existingPublic.getString("username")
            val oldPhone = existingPrivate.getString("phone")?.let { com.example.core.CountryPhoneHelper.toCanonicalLookupKey(it) }
            val oldEmail = existingPrivate.getString("email")?.trim()?.lowercase()
            val providerPasswordEmail = getEmailPasswordProviderEmail()
            val effectiveAuthEmail = (authEmail ?: providerPasswordEmail ?: existingPrivate.getString("authEmail"))
                ?.trim()?.lowercase()?.take(160)?.takeIf { it.isNotBlank() }
            val effectiveHasPasswordAuth = hasPasswordAuth ?: if (hasEmailPasswordProvider()) true else null
            val formattedPhone = com.example.core.CountryPhoneHelper.formatForDisplay(rawPhone)

            // Prefetch remaining directory_lookup and auth_aliases docs concurrently before a single atomic batch commit
            val dirKeysToFetch = buildList {
                if (!oldUsername.isNullOrBlank() && oldUsername != cleanUser) add("user_$oldUsername")
                if (!oldPhone.isNullOrBlank() && oldPhone != cleanPhone) add("phone_$oldPhone")
                if (cleanPhone != null) add("phone_$cleanPhone")
            }.distinct()

            val aliasHashesToDelete = buildList {
                if (!effectiveAuthEmail.isNullOrBlank()) {
                    if (!oldUsername.isNullOrBlank() && oldUsername != cleanUser) add(sha256Hex("username:$oldUsername"))
                    if (!oldPhone.isNullOrBlank() && oldPhone != cleanPhone) add(sha256Hex("phone:$oldPhone"))
                    if (!oldEmail.isNullOrBlank() && oldEmail != cleanEmail) add(sha256Hex("email:$oldEmail"))
                }
            }.distinct()

            val aliasEntriesToUpsert = buildList {
                if (!effectiveAuthEmail.isNullOrBlank()) {
                    if (cleanUser.length >= 3) add(sha256Hex("username:$cleanUser") to "username")
                    if (!cleanPhone.isNullOrBlank()) add(sha256Hex("phone:$cleanPhone") to "phone")
                    if (!cleanEmail.isNullOrBlank()) add(sha256Hex("email:$cleanEmail") to "email")
                    if (!effectiveAuthEmail.equals(cleanEmail, ignoreCase = true) && !effectiveAuthEmail.endsWith("@vyb.cr")) {
                        add(sha256Hex("email:${effectiveAuthEmail.lowercase()}") to "email")
                    }
                }
            }.distinctBy { it.first }

            val allAliasHashesToFetch = (aliasHashesToDelete + aliasEntriesToUpsert.map { it.first }).distinct()

            val (dirSnaps, aliasSnaps) = coroutineScope {
                val dirMapDef = async {
                    dirKeysToFetch.map { key ->
                        async { key to runCatching { db.collection("directory_lookup").document(key).get().await() }.getOrNull() }
                    }.awaitAll().toMap()
                }
                val aliasMapDef = async {
                    allAliasHashesToFetch.map { hash ->
                        async { hash to runCatching { db.collection("auth_aliases").document(hash).get().await() }.getOrNull() }
                    }.awaitAll().toMap()
                }
                dirMapDef.await() to aliasMapDef.await()
            }

            val batch = db.batch()
            val safeAvatarUrl = avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200_000 }
            val safeCoverUrl = coverPhotoUrl?.takeIf { it.isNotBlank() && it.length <= 300_000 }
            val publicRef = db.collection("users_public").document(uid)
            if (existingPublic.exists()) {
                val publicUpdates = mutableMapOf<String, Any>(
                    "displayName" to displayName.trim().take(60),
                    "username" to cleanUser,
                    "quickStatus" to cleanStatus,
                    "sinpeVisibility" to cleanVisibility,
                    "verified" to isVerified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                safeAvatarUrl?.let { publicUpdates["avatarUrl"] = it }
                safeCoverUrl?.let { publicUpdates["coverPhotoUrl"] = it }
                val trimmedLoc = locationLabel?.trim()?.take(80)
                if (!trimmedLoc.isNullOrBlank()) {
                    publicUpdates["locationLabel"] = trimmedLoc
                } else if (locationLabel != null && existingPublic.contains("locationLabel")) {
                    publicUpdates["locationLabel"] = FieldValue.delete()
                }
                val trimmedBio = bio?.trim()?.take(240)
                if (!trimmedBio.isNullOrBlank()) {
                    publicUpdates["bio"] = trimmedBio
                } else if (bio != null && existingPublic.contains("bio")) {
                    publicUpdates["bio"] = FieldValue.delete()
                }
                if (exposePublicSinpe) {
                    publicUpdates["sinpeBank"] = cleanBank
                } else if (existingPublic.contains("sinpeBank")) {
                    publicUpdates["sinpeBank"] = FieldValue.delete()
                }
                batch.update(publicRef, publicUpdates)
            } else {
                val publicCreate = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName.trim().take(60),
                    "username" to cleanUser,
                    "avatarUrl" to safeAvatarUrl,
                    "coverPhotoUrl" to safeCoverUrl,
                    "quickStatus" to cleanStatus,
                    "locationLabel" to locationLabel?.trim()?.take(80)?.takeIf { it.isNotBlank() },
                    "bio" to bio?.trim()?.take(240)?.takeIf { it.isNotBlank() },
                    "sinpeBank" to if (exposePublicSinpe) cleanBank else null,
                    "sinpeVisibility" to cleanVisibility,
                    "verified" to isVerified,
                    "postsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(publicRef, publicCreate)
            }

            val privateRef = db.collection("users_private").document(uid)
            if (existingPrivate.exists()) {
                val privUpdates = mutableMapOf<String, Any>(
                    "sinpeBank" to cleanBank,
                    "sinpeVisibility" to cleanVisibility,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) privUpdates["email"] = cleanEmail
                if (formattedPhone != null) {
                    privUpdates["phone"] = formattedPhone
                } else if (trimmedPhoneInput.isEmpty() && oldPhone != null) {
                    privUpdates["phone"] = FieldValue.delete()
                }
                if (effectiveHasPasswordAuth != null) privUpdates["hasPasswordAuth"] = effectiveHasPasswordAuth
                if (effectiveAuthEmail != null) privUpdates["authEmail"] = effectiveAuthEmail
                batch.update(privateRef, privUpdates)
            } else {
                val privCreate = mapOf<String, Any?>(
                    "userId" to uid,
                    "email" to cleanEmail,
                    "phone" to formattedPhone,
                    "sinpeBank" to cleanBank,
                    "sinpeVisibility" to cleanVisibility,
                    "blockedUids" to emptyList<String>(),
                    "blockedPhones" to emptyList<String>(),
                    "liveLocationScope" to LiveLocationScope.CONTACTS_ONLY.key,
                    "liveLocationDurationMin" to 60L,
                    "liveLocationShowDistance" to true,
                    "hasPasswordAuth" to effectiveHasPasswordAuth,
                    "authEmail" to effectiveAuthEmail,
                    "readReceipts" to true,
                    "showOnlineStatus" to true,
                    "soundEnabled" to true,
                    "callAlertsEnabled" to true,
                    "sinpeAlertsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(privateRef, privCreate)
            }

            addSinpeProfileToBatch(
                batch = batch,
                uid = uid,
                visibility = cleanVisibility,
                sinpeBank = cleanBank,
                formattedPhone = formattedPhone,
                existingSinpe = existingSinpe
            )

            // Update directory_lookup for username
            if (!oldUsername.isNullOrBlank() && oldUsername != cleanUser) {
                val oldUserSnap = dirSnaps["user_$oldUsername"]
                if (oldUserSnap != null && oldUserSnap.exists() && oldUserSnap.getString("uid") == uid) {
                    batch.delete(db.collection("directory_lookup").document("user_$oldUsername"))
                }
            }
            addDirectoryKeyToBatch(
                batch = batch,
                key = "user_$cleanUser",
                existingSnap = usernameDoc,
                uid = uid,
                displayName = displayName.trim().take(60),
                username = cleanUser,
                avatarUrl = avatarUrl,
                sinpeBank = cleanBank,
                sinpeVisibility = cleanVisibility,
                phone = formattedPhone,
                entryType = "username"
            )

            // Update directory_lookup for +506 phone
            if (!oldPhone.isNullOrBlank() && oldPhone != cleanPhone) {
                val oldPhoneSnap = dirSnaps["phone_$oldPhone"]
                if (oldPhoneSnap != null && oldPhoneSnap.exists() && oldPhoneSnap.getString("uid") == uid) {
                    batch.delete(db.collection("directory_lookup").document("phone_$oldPhone"))
                }
            }
            if (cleanPhone != null) {
                addDirectoryKeyToBatch(
                    batch = batch,
                    key = "phone_$cleanPhone",
                    existingSnap = dirSnaps["phone_$cleanPhone"],
                    uid = uid,
                    displayName = displayName.trim().take(60),
                    username = cleanUser,
                    avatarUrl = avatarUrl,
                    sinpeBank = cleanBank,
                    sinpeVisibility = cleanVisibility,
                    phone = formattedPhone,
                    entryType = "phone"
                )
            }

            // Sync SHA-256 auth_aliases for cross-device login if authEmail is set
            if (!effectiveAuthEmail.isNullOrBlank()) {
                val upsertHashSet = aliasEntriesToUpsert.map { it.first }.toSet()
                aliasHashesToDelete.filter { it !in upsertHashSet }.forEach { hash ->
                    val oldAliasSnap = aliasSnaps[hash]
                    if (oldAliasSnap != null && oldAliasSnap.exists() && oldAliasSnap.getString("uid") == uid) {
                        batch.delete(db.collection("auth_aliases").document(hash))
                    }
                }
                aliasEntriesToUpsert.forEach { (hash, entryType) ->
                    addAuthAliasToBatch(
                        batch = batch,
                        aliasHash = hash,
                        existingSnap = aliasSnaps[hash],
                        uid = uid,
                        authEmail = effectiveAuthEmail,
                        entryType = entryType
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, publicPath)
            Result.failure(e)
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun addSinpeProfileToBatch(
        batch: WriteBatch,
        uid: String,
        visibility: String,
        sinpeBank: String,
        formattedPhone: String?,
        existingSinpe: DocumentSnapshot?
    ) {
        val sinpeRef = db.collection("sinpe_profiles").document(uid)
        if (existingSinpe != null && existingSinpe.exists()) {
            val updates = mutableMapOf<String, Any>(
                "visibility" to visibility,
                "sinpeBank" to sinpeBank,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!formattedPhone.isNullOrBlank()) {
                updates["sinpePhone"] = formattedPhone
            } else if (existingSinpe.contains("sinpePhone")) {
                updates["sinpePhone"] = FieldValue.delete()
            }
            batch.update(sinpeRef, updates)
        } else {
            val create = mapOf<String, Any?>(
                "userId" to uid,
                "visibility" to visibility,
                "sinpeBank" to sinpeBank,
                "sinpePhone" to formattedPhone?.takeIf { it.isNotBlank() },
                "approvedUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(sinpeRef, create)
        }
    }

    private fun addDirectoryKeyToBatch(
        batch: WriteBatch,
        key: String,
        existingSnap: DocumentSnapshot?,
        uid: String,
        displayName: String,
        username: String,
        avatarUrl: String?,
        sinpeBank: String,
        sinpeVisibility: String,
        phone: String?,
        entryType: String
    ) {
        val exposePublic = sinpeVisibility == SinpeVisibility.EVERYONE.key
        val docRef = db.collection("directory_lookup").document(key)
        if (existingSnap != null && existingSnap.exists() && existingSnap.getString("uid") == uid) {
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName,
                "username" to username,
                "sinpeVisibility" to sinpeVisibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            avatarUrl?.takeIf { it.isNotBlank() }?.let { updates["avatarUrl"] = it }
            if (exposePublic) {
                updates["sinpeBank"] = sinpeBank
                if (!phone.isNullOrBlank()) {
                    updates["phone"] = phone
                } else if (existingSnap.contains("phone")) {
                    updates["phone"] = FieldValue.delete()
                }
            } else {
                if (existingSnap.contains("sinpeBank")) updates["sinpeBank"] = FieldValue.delete()
                if (existingSnap.contains("phone")) updates["phone"] = FieldValue.delete()
            }
            batch.update(docRef, updates)
        } else if (existingSnap == null || !existingSnap.exists()) {
            val create = mapOf<String, Any?>(
                "uid" to uid,
                "displayName" to displayName,
                "username" to username,
                "avatarUrl" to avatarUrl?.takeIf { it.isNotBlank() },
                "sinpeBank" to if (exposePublic) sinpeBank else null,
                "sinpeVisibility" to sinpeVisibility,
                "phone" to if (exposePublic) phone else null,
                "entryType" to entryType,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(docRef, create)
        }
    }

    private fun addAuthAliasToBatch(
        batch: WriteBatch,
        aliasHash: String,
        existingSnap: DocumentSnapshot?,
        uid: String,
        authEmail: String,
        entryType: String
    ) {
        val docRef = db.collection("auth_aliases").document(aliasHash)
        if (existingSnap != null && existingSnap.exists() && existingSnap.getString("uid") == uid) {
            batch.update(
                docRef,
                mapOf(
                    "authEmail" to authEmail.take(160),
                    "entryType" to entryType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else if (existingSnap == null || !existingSnap.exists()) {
            batch.set(
                docRef,
                mapOf(
                    "uid" to uid,
                    "authEmail" to authEmail.take(160),
                    "entryType" to entryType,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun updateSinpeVisibility(visibility: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val cleanVisibility = SinpeVisibility.fromKey(visibility).key
        val exposePublic = cleanVisibility == SinpeVisibility.EVERYONE.key
        return try {
            val (pubSnap, privSnap, sinpeSnap) = coroutineScope {
                val pubDef = async { db.collection("users_public").document(uid).get().await() }
                val privDef = async { db.collection("users_private").document(uid).get().await() }
                val sinpeDef = async { runCatching { db.collection("sinpe_profiles").document(uid).get().await() }.getOrNull() }
                Triple(pubDef.await(), privDef.await(), sinpeDef.await())
            }

            val resolvedBank = (
                privSnap.getString("sinpeBank")?.takeIf { it.isNotBlank() }
                    ?: sinpeSnap?.getString("sinpeBank")?.takeIf { it.isNotBlank() }
                    ?: pubSnap.getString("sinpeBank")?.takeIf { it.isNotBlank() }
                    ?: ""
                ).take(60)
            val rawPhone = privSnap.getString("phone") ?: sinpeSnap?.getString("sinpePhone")
            val formattedPhone = normalizeCrPhone(rawPhone)?.let { formatCrPhone(it) }

            val username = pubSnap.getString("username")?.trim().orEmpty()
            val displayName = pubSnap.getString("displayName")?.trim().orEmpty().ifBlank { "Usuario VYB" }
            val avatarUrl = pubSnap.getString("avatarUrl")
            val phone8 = normalizeCrPhone(rawPhone)

            val (userDirSnap, phoneDirSnap) = coroutineScope {
                val userDef = async {
                    if (username.length >= 3) {
                        runCatching { db.collection("directory_lookup").document("user_$username").get().await() }.getOrNull()
                    } else null
                }
                val phoneDef = async {
                    if (phone8 != null && username.length >= 3) {
                        runCatching { db.collection("directory_lookup").document("phone_$phone8").get().await() }.getOrNull()
                    } else null
                }
                userDef.await() to phoneDef.await()
            }

            val batch = db.batch()
            if (privSnap.exists()) {
                batch.update(
                    db.collection("users_private").document(uid),
                    mapOf(
                        "sinpeVisibility" to cleanVisibility,
                        "sinpeBank" to resolvedBank,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (pubSnap.exists()) {
                val pubUpdates = mutableMapOf<String, Any>(
                    "sinpeVisibility" to cleanVisibility,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (exposePublic) {
                    pubUpdates["sinpeBank"] = resolvedBank
                } else if (pubSnap.contains("sinpeBank")) {
                    pubUpdates["sinpeBank"] = FieldValue.delete()
                }
                batch.update(db.collection("users_public").document(uid), pubUpdates)
            }

            addSinpeProfileToBatch(
                batch = batch,
                uid = uid,
                visibility = cleanVisibility,
                sinpeBank = resolvedBank,
                formattedPhone = formattedPhone,
                existingSinpe = sinpeSnap
            )

            if (username.length >= 3) {
                addDirectoryKeyToBatch(
                    batch = batch,
                    key = "user_$username",
                    existingSnap = userDirSnap,
                    uid = uid,
                    displayName = displayName,
                    username = username,
                    avatarUrl = avatarUrl,
                    sinpeBank = resolvedBank,
                    sinpeVisibility = cleanVisibility,
                    phone = formattedPhone,
                    entryType = "username"
                )
            }
            if (phone8 != null && username.length >= 3) {
                addDirectoryKeyToBatch(
                    batch = batch,
                    key = "phone_$phone8",
                    existingSnap = phoneDirSnap,
                    uid = uid,
                    displayName = displayName,
                    username = username,
                    avatarUrl = avatarUrl,
                    sinpeBank = resolvedBank,
                    sinpeVisibility = cleanVisibility,
                    phone = formattedPhone,
                    entryType = "phone"
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sinpe_profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun authorizePeerForSinpe(peerUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (peerUid.isBlank() || peerUid == uid) return Result.success(Unit)
        return try {
            val sinpeRef = db.collection("sinpe_profiles").document(uid)
            val snap = sinpeRef.get().await()
            if (snap.exists()) {
                sinpeRef.update(
                    mapOf(
                        "approvedUids" to FieldValue.arrayUnion(peerUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val privSnap = db.collection("users_private").document(uid).get().await()
                val pubSnap = db.collection("users_public").document(uid).get().await()
                val visibility = SinpeVisibility.fromKey(
                    privSnap.getString("sinpeVisibility") ?: pubSnap.getString("sinpeVisibility")
                ).key
                val bank = (
                    privSnap.getString("sinpeBank")?.takeIf { it.isNotBlank() }
                        ?: pubSnap.getString("sinpeBank")?.takeIf { it.isNotBlank() }
                        ?: ""
                    ).take(60)
                val phone = normalizeCrPhone(privSnap.getString("phone"))?.let { formatCrPhone(it) }
                val create = mapOf<String, Any?>(
                    "userId" to uid,
                    "visibility" to visibility,
                    "sinpeBank" to bank,
                    "sinpePhone" to phone,
                    "approvedUids" to listOf(peerUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                sinpeRef.set(create).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun revokePeerForSinpe(peerUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (peerUid.isBlank() || peerUid == uid) return Result.success(Unit)
        return try {
            val sinpeRef = db.collection("sinpe_profiles").document(uid)
            val snap = sinpeRef.get().await()
            if (snap.exists()) {
                sinpeRef.update(
                    mapOf(
                        "approvedUids" to FieldValue.arrayRemove(peerUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun toggleSavedPost(postId: String, save: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (postId.isBlank()) return Result.success(Unit)
        val privRef = db.collection("users_private").document(uid)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(privRef)
                if (!snap.exists()) return@runTransaction null
                val existing = (snap.get("savedPostIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                val updated = if (save) {
                    (listOf(postId) + existing.filterNot { it == postId }).take(500)
                } else {
                    existing.filterNot { it == postId }
                }
                tx.update(
                    privRef,
                    mapOf(
                        "savedPostIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    fun hasEmailPasswordProvider(): Boolean {
        val user = auth.currentUser ?: return false
        return user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
    }

    fun getEmailPasswordProviderEmail(): String? {
        val user = auth.currentUser ?: return null
        return user.providerData
            .firstOrNull { it.providerId == EmailAuthProvider.PROVIDER_ID }
            ?.email
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotBlank() }
    }

    suspend fun linkPasswordCredential(
        password: String,
        contactEmail: String? = null,
        existingAuthEmail: String? = null,
        currentPassword: String? = null
    ): Result<String> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Debes iniciar sesión primero para definir tu contraseña."))
            runCatching { user.reload().await() }
            val cleanPassword = AuthCredentialHelper.sanitizePassword(password)
            val passwordError = AuthCredentialHelper.validatePassword(cleanPassword)
            if (passwordError != null) {
                return Result.failure(IllegalArgumentException(passwordError))
            }

            val providerEmail = getEmailPasswordProviderEmail()
            val resolvedAuthEmail = (
                providerEmail
                    ?: existingAuthEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: contactEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: "u_${user.uid.lowercase().take(24)}@vyb.cr"
                ).take(160)

            val hasEmailProvider = user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
            val cleanCurrentPassword = currentPassword?.let { AuthCredentialHelper.sanitizePassword(it) }
                ?.takeIf { it.isNotEmpty() }

            if (hasEmailProvider) {
                val reauthEmail = providerEmail
                    ?: user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: resolvedAuthEmail
                if (cleanCurrentPassword != null) {
                    val reauthCredential = EmailAuthProvider.getCredential(reauthEmail, cleanCurrentPassword)
                    user.reauthenticate(reauthCredential).await()
                }
                user.updatePassword(cleanPassword).await()
            } else {
                val credential = EmailAuthProvider.getCredential(resolvedAuthEmail, cleanPassword)
                user.linkWithCredential(credential).await()
            }
            runCatching { user.reload().await() }
            val finalAuthEmail = getEmailPasswordProviderEmail() ?: resolvedAuthEmail
            Result.success(finalAuthEmail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            if (e.errorCode == "ERROR_PROVIDER_ALREADY_LINKED") {
                val cleanPassword = AuthCredentialHelper.sanitizePassword(password)
                val cleanCurrentPassword = currentPassword?.let { AuthCredentialHelper.sanitizePassword(it) }
                    ?.takeIf { it.isNotEmpty() }
                return try {
                    val currentUser = auth.currentUser
                        ?: return Result.failure(IllegalStateException("Debes iniciar sesión primero."))
                    runCatching { currentUser.reload().await() }
                    val fallbackEmail = (
                        getEmailPasswordProviderEmail()
                            ?: existingAuthEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                            ?: currentUser.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                            ?: contactEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                            ?: "u_${currentUser.uid.lowercase().take(24)}@vyb.cr"
                        ).take(160)
                    if (cleanCurrentPassword != null) {
                        val reauthCred = EmailAuthProvider.getCredential(fallbackEmail, cleanCurrentPassword)
                        currentUser.reauthenticate(reauthCred).await()
                    }
                    currentUser.updatePassword(cleanPassword).await()
                    runCatching { currentUser.reload().await() }
                    Result.success(getEmailPasswordProviderEmail() ?: fallbackEmail)
                } catch (inner: CancellationException) {
                    throw inner
                } catch (inner: Exception) {
                    Result.failure(
                        IllegalStateException(
                            AuthCredentialHelper.mapFirebaseAuthError(
                                inner,
                                "No se pudo actualizar la contraseña."
                            )
                        )
                    )
                }
            }
            val friendly = AuthCredentialHelper.mapFirebaseAuthError(
                e,
                "No se pudo configurar la contraseña."
            )
            Result.failure(IllegalStateException(friendly))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthCredentialHelper.mapFirebaseAuthError(
                        e,
                        "No se pudo configurar la contraseña."
                    )
                )
            )
        }
    }

    suspend fun updatePasswordAndSyncAliases(
        newPassword: String,
        username: String,
        phone: String?,
        contactEmail: String?,
        existingAuthEmail: String?,
        currentPassword: String? = null
    ): Result<String> {
        val cleanNewPassword = AuthCredentialHelper.sanitizePassword(newPassword)
        val validationError = AuthCredentialHelper.validatePassword(cleanNewPassword, "La nueva contraseña")
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }
        val cleanCurrentPassword = currentPassword?.let { AuthCredentialHelper.sanitizePassword(it) }
            ?.takeIf { it.isNotEmpty() }
        if (hasEmailPasswordProvider() && cleanCurrentPassword == null) {
            return Result.failure(
                IllegalArgumentException("Ingresa tu contraseña actual para confirmar el cambio por seguridad.")
            )
        }

        val linkResult = linkPasswordCredential(
            password = cleanNewPassword,
            contactEmail = contactEmail,
            existingAuthEmail = existingAuthEmail,
            currentPassword = cleanCurrentPassword
        )
        val authEmail = linkResult.getOrElse { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val privRef = db.collection("users_private").document(uid)
            val snap = privRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "hasPasswordAuth" to true,
                    "authEmail" to authEmail,
                    "linkedProviders" to getLinkedProviderIds(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!authEmail.endsWith("@vyb.cr", ignoreCase = true) && snap.getString("email").isNullOrBlank()) {
                    updates["email"] = authEmail.take(120)
                }
                privRef.update(updates).await()
            }
            syncAuthAliases(
                uid = uid,
                authEmail = authEmail,
                username = normalizeUsername(username),
                oldUsername = null,
                phone8 = normalizeCrPhone(phone),
                oldPhone8 = null,
                contactEmail = contactEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() },
                oldContactEmail = null
            )
            runCatching { syncLinkedProvidersToFirestore() }
            Result.success(authEmail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "auth_aliases")
            Result.failure(e)
        }
    }

    suspend fun resolveCandidateAuthEmailsForIdentifier(rawIdentifier: String): Result<List<String>> {
        val parsed = classifyLoginIdentifier(rawIdentifier)
            ?: return Result.success(emptyList())
        return when (parsed.kind) {
            LoginIdentifierKind.EMAIL -> {
                val aliasEmail = runCatching {
                    val hash = sha256Hex("email:${parsed.normalizedKey}")
                    val snap = db.collection("auth_aliases").document(hash).get().await()
                    snap.getString("authEmail")?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                }.getOrNull()
                Result.success(
                    buildCandidateAuthEmails(
                        directEmail = parsed.normalizedKey,
                        aliasEmail = aliasEmail
                    )
                )
            }
            LoginIdentifierKind.PHONE, LoginIdentifierKind.USERNAME -> {
                val aliasPrefix = if (parsed.kind == LoginIdentifierKind.PHONE) "phone" else "username"
                try {
                    val hash = sha256Hex("$aliasPrefix:${parsed.normalizedKey}")
                    val snap = db.collection("auth_aliases").document(hash).get().await()
                    val mapped = snap.getString("authEmail")?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    Result.success(listOfNotNull(mapped))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.GET, "auth_aliases")
                    Result.failure(e)
                }
            }
        }
    }

    suspend fun resolveAuthEmailForIdentifier(rawIdentifier: String): Result<String?> {
        return resolveCandidateAuthEmailsForIdentifier(rawIdentifier).map { it.firstOrNull() }
    }

    private suspend fun syncAuthAliases(
        uid: String,
        authEmail: String,
        username: String,
        oldUsername: String?,
        phone8: String?,
        oldPhone8: String?,
        contactEmail: String?,
        oldContactEmail: String?
    ) {
        if (!oldUsername.isNullOrBlank() && oldUsername != username) {
            try {
                db.collection("auth_aliases").document(sha256Hex("username:$oldUsername")).delete().await()
            } catch (_: Exception) {}
        }
        if (username.length >= 3) {
            upsertAuthAlias(sha256Hex("username:$username"), uid, authEmail, "username")
        }

        if (!oldPhone8.isNullOrBlank() && oldPhone8 != phone8) {
            try {
                db.collection("auth_aliases").document(sha256Hex("phone:$oldPhone8")).delete().await()
            } catch (_: Exception) {}
        }
        if (!phone8.isNullOrBlank()) {
            upsertAuthAlias(sha256Hex("phone:$phone8"), uid, authEmail, "phone")
        }

        if (!oldContactEmail.isNullOrBlank() && oldContactEmail != contactEmail) {
            try {
                db.collection("auth_aliases").document(sha256Hex("email:$oldContactEmail")).delete().await()
            } catch (_: Exception) {}
        }
        val cleanContact = contactEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (!cleanContact.isNullOrBlank()) {
            upsertAuthAlias(sha256Hex("email:$cleanContact"), uid, authEmail, "email")
        }
        if (!authEmail.equals(cleanContact, ignoreCase = true) && !authEmail.endsWith("@vyb.cr")) {
            upsertAuthAlias(sha256Hex("email:${authEmail.lowercase()}"), uid, authEmail, "email")
        }
    }

    private suspend fun upsertAuthAlias(
        aliasHash: String,
        uid: String,
        authEmail: String,
        entryType: String
    ) {
        val docRef = db.collection("auth_aliases").document(aliasHash)
        val snap = docRef.get().await()
        if (snap.exists() && snap.getString("uid") == uid) {
            docRef.update(
                mapOf(
                    "authEmail" to authEmail,
                    "entryType" to entryType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else if (!snap.exists()) {
            docRef.set(
                mapOf(
                    "uid" to uid,
                    "authEmail" to authEmail,
                    "entryType" to entryType,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun upsertDirectoryKey(
        key: String,
        uid: String,
        displayName: String,
        username: String,
        avatarUrl: String?,
        sinpeBank: String,
        sinpeVisibility: String,
        phone: String?,
        entryType: String
    ) {
        val exposePublic = sinpeVisibility == SinpeVisibility.EVERYONE.key
        val docRef = db.collection("directory_lookup").document(key)
        val snap = docRef.get().await()
        if (snap.exists() && snap.getString("uid") == uid) {
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName,
                "username" to username,
                "sinpeVisibility" to sinpeVisibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            avatarUrl?.takeIf { it.isNotBlank() }?.let { updates["avatarUrl"] = it }
            if (exposePublic) {
                updates["sinpeBank"] = sinpeBank
                if (!phone.isNullOrBlank()) {
                    updates["phone"] = phone
                } else if (snap.contains("phone")) {
                    updates["phone"] = FieldValue.delete()
                }
            } else {
                if (snap.contains("sinpeBank")) updates["sinpeBank"] = FieldValue.delete()
                if (snap.contains("phone")) updates["phone"] = FieldValue.delete()
            }
            docRef.update(updates).await()
        } else if (!snap.exists()) {
            val create = mapOf<String, Any?>(
                "uid" to uid,
                "displayName" to displayName,
                "username" to username,
                "avatarUrl" to avatarUrl?.takeIf { it.isNotBlank() },
                "sinpeBank" to if (exposePublic) sinpeBank else null,
                "sinpeVisibility" to sinpeVisibility,
                "phone" to if (exposePublic) phone else null,
                "entryType" to entryType,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(create).await()
        }
    }

    suspend fun updateQuickStatus(status: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val cleanStatus = com.example.ui.components.normalizeQuickStatusForStorage(status)
        return try {
            db.collection("users_public").document(uid)
                .update(mapOf("quickStatus" to cleanStatus, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_public/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateCoverPhoto(coverPhotoUrl: String): Result<Unit> =
        updateCoverMedia(coverPhotoUrl = coverPhotoUrl, coverVideoMediaId = null)

    suspend fun updateCoverMedia(
        coverPhotoUrl: String?,
        coverVideoMediaId: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val safeCover = coverPhotoUrl?.takeIf { it.isNotBlank() && it.length <= 300_000 }
        val safeVideoId = coverVideoMediaId?.trim()?.takeIf { it.isNotBlank() && it.length <= 128 }
        if (safeCover == null && safeVideoId == null) {
            return Result.failure(IllegalArgumentException("Portada inválida o demasiado grande."))
        }
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeCover != null) {
                updates["coverPhotoUrl"] = safeCover
            }
            if (safeVideoId != null) {
                updates["coverVideoMediaId"] = safeVideoId
            } else {
                updates["coverVideoMediaId"] = FieldValue.delete()
            }
            db.collection("users_public").document(uid)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_public/$uid")
            Result.failure(e)
        }
    }

    suspend fun uploadPublicCoverVideo(
        payload: EncodedMediaPayload,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val mediaId = "cov_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        return try {
            val bytes = payload.fullBytes
            val chunkSize = MediaUtils.CHUNK_SIZE_BYTES
            val totalChunks = ((bytes.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)
            val meta = mapOf(
                "ownerId" to uid,
                "mimeType" to payload.mimeType.take(80).ifBlank { "video/mp4" },
                "totalChunks" to totalChunks,
                "totalBytes" to bytes.size,
                "scope" to "public",
                "allowedUids" to listOf(uid),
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
                    "scope" to "public",
                    "allowedUids" to listOf(uid),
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

    suspend fun deletePublicMediaBestEffort(mediaId: String?) {
        val cleanId = mediaId?.trim().orEmpty()
        if (cleanId.isBlank()) return
        try {
            val metaRef = db.collection("vybmedia_files").document(cleanId)
            val metaSnap = metaRef.get().await()
            if (!metaSnap.exists()) return
            val totalChunks = (metaSnap.getLong("totalChunks") ?: 0L).toInt().coerceIn(0, 60)
            val batch = db.batch()
            for (i in 0 until totalChunks) {
                batch.delete(metaRef.collection("chunks").document("chunk_$i"))
            }
            batch.delete(metaRef)
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    suspend fun updateProfileAppearance(
        backgroundPreset: String? = null,
        backgroundUrl: String? = null,
        clearBackgroundUrl: Boolean = false,
        gradientPreset: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            backgroundPreset?.trim()?.take(40)?.takeIf { it.isNotBlank() }?.let {
                updates["profileBackgroundPreset"] = it
            }
            if (clearBackgroundUrl) {
                updates["profileBackgroundUrl"] = FieldValue.delete()
            } else if (backgroundUrl != null) {
                val safeBg = backgroundUrl.takeIf { it.isNotBlank() && it.length <= 300_000 }
                    ?: return Result.failure(IllegalArgumentException("La imagen de fondo es demasiado grande."))
                updates["profileBackgroundUrl"] = safeBg
            }
            gradientPreset?.trim()?.take(40)?.takeIf { it.isNotBlank() }?.let {
                updates["profileGradientPreset"] = it
            }
            db.collection("users_public").document(uid)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_public/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateChatWallpaper(
        preset: String? = null,
        wallpaperUrl: String? = null,
        clearWallpaperUrl: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            preset?.trim()?.take(40)?.takeIf { it.isNotBlank() }?.let {
                updates["chatWallpaperPreset"] = it
            }
            if (clearWallpaperUrl) {
                updates["chatWallpaperUrl"] = FieldValue.delete()
            } else if (wallpaperUrl != null) {
                val safeWallpaper = wallpaperUrl.takeIf { it.isNotBlank() && it.length <= 300_000 }
                    ?: return Result.failure(IllegalArgumentException("La imagen de fondo del chat es demasiado grande."))
                updates["chatWallpaperUrl"] = safeWallpaper
            }
            db.collection("users_private").document(uid)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePresence(
        isOnline: Boolean,
        showOnlineStatus: Boolean,
        lastSeenVisibility: PrivacyVisibility = if (showOnlineStatus) PrivacyVisibility.EVERYONE else PrivacyVisibility.NOBODY,
        onlineStatusVisibility: PrivacyVisibility = if (showOnlineStatus) PrivacyVisibility.EVERYONE else PrivacyVisibility.NOBODY
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val allowOnline = onlineStatusVisibility != PrivacyVisibility.NOBODY
            val allowLastSeen = lastSeenVisibility != PrivacyVisibility.NOBODY
            val updates = buildMap<String, Any> {
                put("isOnline", isOnline && allowOnline)
                put("presenceVisible", allowOnline || allowLastSeen)
                put("onlineStatusVisibility", onlineStatusVisibility.key)
                put("lastSeenVisibility", lastSeenVisibility.key)
                put(
                    "lastSeenAt",
                    if (allowLastSeen) FieldValue.serverTimestamp() else FieldValue.delete()
                )
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users_public").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Presence is best-effort and may run before profile creation completes.
            Result.success(Unit)
        }
    }

    suspend fun updateGranularPrivacyVisibility(
        lastSeenVisibility: PrivacyVisibility,
        onlineStatusVisibility: PrivacyVisibility,
        storiesVisibility: PrivacyVisibility
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            val anyPresenceVisible =
                lastSeenVisibility != PrivacyVisibility.NOBODY || onlineStatusVisibility != PrivacyVisibility.NOBODY
            val batch = db.batch()
            batch.update(
                db.collection("users_private").document(uid),
                mapOf(
                    "lastSeenVisibility" to lastSeenVisibility.key,
                    "onlineStatusVisibility" to onlineStatusVisibility.key,
                    "storiesVisibility" to storiesVisibility.key,
                    "showOnlineStatus" to anyPresenceVisible,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val pubUpdates = buildMap<String, Any> {
                put("lastSeenVisibility", lastSeenVisibility.key)
                put("onlineStatusVisibility", onlineStatusVisibility.key)
                put("storiesVisibility", storiesVisibility.key)
                put("presenceVisible", anyPresenceVisible)
                put("isOnline", onlineStatusVisibility != PrivacyVisibility.NOBODY)
                put(
                    "lastSeenAt",
                    if (lastSeenVisibility != PrivacyVisibility.NOBODY) {
                        FieldValue.serverTimestamp()
                    } else {
                        FieldValue.delete()
                    }
                )
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(db.collection("users_public").document(uid), pubUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePrivacySettings(
        readReceipts: Boolean,
        showOnlineStatus: Boolean,
        soundEnabled: Boolean,
        callAlertsEnabled: Boolean,
        sinpeAlertsEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            db.collection("users_private").document(uid).update(
                mapOf(
                    "readReceipts" to readReceipts,
                    "showOnlineStatus" to showOnlineStatus,
                    "soundEnabled" to soundEnabled,
                    "callAlertsEnabled" to callAlertsEnabled,
                    "sinpeAlertsEnabled" to sinpeAlertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun syncLockedChatIds(lockedIds: Set<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val cleanIds = lockedIds
            .map { it.trim() }
            .filter { it.isNotBlank() && it.length <= 128 }
            .distinct()
            .take(200)
        return try {
            db.collection("users_private").document(uid).update(
                mapOf(
                    "lockedChatIds" to cleanIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun syncHideNotificationPreviews(hide: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        return try {
            db.collection("users_private").document(uid).update(
                mapOf(
                    "hideNotificationPreviews" to hide,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun saveFcmToken(token: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val clean = token.trim().take(512)
        if (clean.isBlank()) return Result.success(Unit)
        return try {
            val docRef = db.collection("users_private").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                if (snap.getString("fcmToken") != clean) {
                    docRef.update(
                        mapOf(
                            "fcmToken" to clean,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val now = FieldValue.serverTimestamp()
                val initialDoc = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fcmToken" to clean,
                    "readReceipts" to true,
                    "showOnlineStatus" to true,
                    "soundEnabled" to true,
                    "callAlertsEnabled" to true,
                    "sinpeAlertsEnabled" to true,
                    "createdAt" to now,
                    "updatedAt" to now
                )
                auth.currentUser?.email?.trim()?.takeIf { it.isNotBlank() }?.let {
                    initialDoc["email"] = it.take(120)
                }
                docRef.set(initialDoc).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateLiveLocationPrivacy(
        scope: LiveLocationScope,
        durationMin: Int,
        showDistance: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val safeDuration = durationMin.coerceIn(5, 480).toLong()
        return try {
            db.collection("users_private").document(uid).update(
                mapOf(
                    "liveLocationScope" to scope.key,
                    "liveLocationDurationMin" to safeDuration,
                    "liveLocationShowDistance" to showDistance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun toggleBlockUser(targetUid: String, block: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        if (targetUid.isBlank() || targetUid == uid) {
            return Result.failure(IllegalArgumentException("Usuario inválido."))
        }
        return try {
            val op = if (block) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            db.collection("users_private").document(uid).update(
                mapOf("blockedUids" to op, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun toggleBlockPhone(rawPhone: String, block: Boolean): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val digits = normalizeBlockedPhoneDigits(rawPhone)
            ?: return Result.failure(IllegalArgumentException("Ingresa un número válido de 8 dígitos (CR) o internacional."))
        val privRef = db.collection("users_private").document(uid)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(privRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Completa tu perfil antes de gestionar bloqueos.")
                }
                val existing = (snap.get("blockedPhones") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val updated = if (block) {
                    (existing + digits).distinct().take(200)
                } else {
                    existing.filterNot { it == digits }
                }
                tx.update(
                    privRef,
                    mapOf(
                        "blockedPhones" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(formatCrPhone(digits) ?: "+$digits")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users_private/$uid")
            Result.failure(e)
        }
    }

    suspend fun blockContactOrIdentifier(rawQuery: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Escribe un @usuario o un número de teléfono."))
        }

        val entry = lookupDirectoryExact(trimmed).getOrNull()
        if (entry != null) {
            if (entry.uid == uid) {
                return Result.failure(IllegalArgumentException("No puedes bloquearte a ti mismo."))
            }
            val blockRes = toggleBlockUser(entry.uid, block = true)
            return blockRes.map { "${entry.displayName} (@${entry.username}) bloqueado." }
        }

        val phoneDigits = normalizeBlockedPhoneDigits(trimmed)
        if (phoneDigits != null) {
            val formatted = formatCrPhone(phoneDigits) ?: "+$phoneDigits"
            return toggleBlockPhone(phoneDigits, block = true).map {
                "Número $formatted bloqueado."
            }
        }

        return Result.failure(
            IllegalArgumentException("No encontramos a @$trimmed. Para bloquear un número sin cuenta, ingresa los 8 dígitos.")
        )
    }

    suspend fun lookupDirectoryExact(query: String): Result<DirectoryEntry?> {
        return searchDirectoryUnified(query).map { it.firstOrNull() }
    }

    /**
     * Searches the global `directory_lookup` index using normalized phone and username/name
     * candidate keys in parallel while strictly honoring existing `allow get` Firestore rules.
     */
    suspend fun searchDirectoryUnified(query: String): Result<List<DirectoryEntry>> {
        return try {
            requireUserId()
            val candidateKeys = buildDirectorySearchKeys(query)
            if (candidateKeys.isEmpty()) return Result.success(emptyList())

            val found = coroutineScope {
                candidateKeys.map { key ->
                    async {
                        val snap = db.collection("directory_lookup").document(key).get().await()
                        snap.toObject(
                            DirectoryEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }.awaitAll()
            }.filterNotNull().distinctBy { it.uid }

            Result.success(found)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "directory_lookup")
            Result.failure(e)
        }
    }

    /**
     * Checks normalized device phone keys against `directory_lookup/phone_<key>` in bounded
     * concurrent batches so large phonebooks resolve rapidly without exceeding concurrency limits.
     */
    suspend fun matchDevicePhonesInDirectory(
        phoneKeys: List<String>
    ): Result<Map<String, DirectoryEntry>> {
        return try {
            requireUserId()
            val validKeys = phoneKeys
                .map { it.trim() }
                .filter { it.matches(PHONE_KEY_REGEX) }
                .distinct()
            if (validKeys.isEmpty()) return Result.success(emptyMap())

            val matched = linkedMapOf<String, DirectoryEntry>()
            for (batch in validKeys.chunked(15)) {
                val batchResults = coroutineScope {
                    batch.map { phoneKey ->
                        async {
                            val snap = runCatching {
                                db.collection("directory_lookup")
                                    .document("phone_$phoneKey")
                                    .get()
                                    .await()
                            }.getOrNull()
                            val entry = snap?.toObject(
                                DirectoryEntry::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            if (entry != null) phoneKey to entry else null
                        }
                    }.awaitAll()
                }
                batchResults.filterNotNull().forEach { (key, entry) ->
                    matched[key] = entry
                }
            }
            Result.success(matched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "directory_lookup")
            Result.failure(e)
        }
    }

    suspend fun saveContact(entry: DirectoryEntry): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val path = "users/$uid/contacts/${entry.uid}"
        return try {
            authorizePeerForSinpe(entry.uid)
            val peerSinpe = getSinpeProfile(entry.uid)
            val resolvedBank = peerSinpe?.sinpeBank?.takeIf { it.isNotBlank() }
                ?: entry.sinpeBank.takeIf { it.isNotBlank() }
            val resolvedPhone = peerSinpe?.sinpePhone?.takeIf { it.isNotBlank() }
                ?: entry.phone?.takeIf { it.isNotBlank() }
            val safeContactName = entry.displayName.trim().ifBlank { "Contacto VYB" }.take(60)
            val safeContactUsername = entry.username.trim().ifBlank { "vyb_user" }
                .let { if (it.length < 3) it.padEnd(3, '_') else it }
                .take(30)
            val safeContactAvatar = entry.avatarUrl?.takeIf { it.isNotBlank() && it.length <= 200_000 }
            val payload = mapOf<String, Any?>(
                "contactUid" to entry.uid,
                "displayName" to safeContactName,
                "username" to safeContactUsername,
                "avatarUrl" to safeContactAvatar,
                "sinpeBank" to resolvedBank?.trim()?.take(60),
                "sinpePhone" to resolvedPhone?.trim()?.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val contactsCol = db.collection("users").document(uid).collection("contacts")
            contactsCol.document(entry.uid).set(payload).await()
            val normalizedNewPhone = normalizeCrPhone(resolvedPhone)
            if (normalizedNewPhone != null) {
                runCatching {
                    val existingDocs = contactsCol.limit(200L).get().await().documents
                    val duplicates = existingDocs.filter { doc ->
                        val docContactUid = doc.getString("contactUid").orEmpty()
                        val docPhone = normalizeCrPhone(doc.getString("sinpePhone"))
                        doc.id != entry.uid && (docContactUid == entry.uid || docPhone == normalizedNewPhone)
                    }
                    if (duplicates.isNotEmpty()) {
                        val cleanupBatch = db.batch()
                        duplicates.forEach { cleanupBatch.delete(it.reference) }
                        cleanupBatch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeContact(contactUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val path = "users/$uid/contacts/$contactUid"
        return try {
            val sinpeRef = db.collection("sinpe_profiles").document(uid)
            val sinpeSnap = runCatching { sinpeRef.get().await() }.getOrNull()
            val batch = db.batch()
            batch.delete(db.collection("users").document(uid).collection("contacts").document(contactUid))
            if (sinpeSnap != null && sinpeSnap.exists() && contactUid.isNotBlank() && contactUid != uid) {
                batch.update(
                    sinpeRef,
                    mapOf(
                        "approvedUids" to FieldValue.arrayRemove(contactUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun getLinkedProviderIds(): List<String> {
        val user = auth.currentUser ?: return emptyList()
        return user.providerData
            .map { it.providerId }
            .filter { it != "firebase" && it.isNotBlank() }
            .distinct()
    }

    suspend fun syncLinkedProvidersToFirestore(): Result<List<String>> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Debes iniciar sesión."))
        val uid = user.uid
        return try {
            runCatching { user.reload().await() }
            val linked = getLinkedProviderIds()
            val hasPassword = EmailAuthProvider.PROVIDER_ID in linked
            val passwordProviderEmail = getEmailPasswordProviderEmail()
            val primaryEmail = user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() && !it.endsWith("@vyb.cr") }
            val effectiveEmail = passwordProviderEmail?.takeIf { !it.endsWith("@vyb.cr") } ?: primaryEmail
            val phone = user.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
            val formattedPhone = com.example.core.CountryPhoneHelper.formatForDisplay(phone)

            val privateRef = db.collection("users_private").document(uid)
            val (privateSnap, publicSnap) = coroutineScope {
                val privDef = async { privateRef.get().await() }
                val pubDef = async { runCatching { db.collection("users_public").document(uid).get().await() }.getOrNull() }
                privDef.await() to pubDef.await()
            }

            val effectiveAuthEmail = (
                passwordProviderEmail
                    ?: privateSnap.getString("authEmail")?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: primaryEmail
                )?.take(160)

            val aliasKeysToUpsert = buildList {
                if (hasPassword && !effectiveAuthEmail.isNullOrBlank()) {
                    val username = publicSnap?.getString("username")?.let { normalizeUsername(it) }.orEmpty()
                    if (username.length >= 3) {
                        add(sha256Hex("username:$username") to "username")
                    }
                    val candidateEmails = listOfNotNull(
                        effectiveAuthEmail.takeIf { !it.endsWith("@vyb.cr") },
                        primaryEmail,
                        privateSnap.getString("email")?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ).distinct()
                    candidateEmails.forEach { emailKey ->
                        add(sha256Hex("email:$emailKey") to "email")
                    }
                    val candidatePhones = listOfNotNull(
                        com.example.core.CountryPhoneHelper.toCanonicalLookupKey(phone),
                        com.example.core.CountryPhoneHelper.toCanonicalLookupKey(privateSnap.getString("phone")),
                        com.example.core.CountryPhoneHelper.toCanonicalLookupKey(privateSnap.getString("phoneNumber"))
                    ).distinct()
                    candidatePhones.forEach { phoneKey ->
                        add(sha256Hex("phone:$phoneKey") to "phone")
                    }
                }
            }.distinctBy { it.first }

            val aliasSnaps = if (aliasKeysToUpsert.isNotEmpty()) {
                coroutineScope {
                    aliasKeysToUpsert.map { (hash, _) ->
                        async { hash to runCatching { db.collection("auth_aliases").document(hash).get().await() }.getOrNull() }
                    }.awaitAll().toMap()
                }
            } else {
                emptyMap()
            }

            val batch = db.batch()
            // 1. Update single users/{uid} document with phoneNumber, email, and linkedProviders
            val identityDoc = mutableMapOf<String, Any>(
                "userId" to uid,
                "linkedProviders" to linked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!effectiveEmail.isNullOrBlank()) identityDoc["email"] = effectiveEmail.take(160)
            if (!phone.isNullOrBlank()) identityDoc["phoneNumber"] = phone.take(24)
            batch.set(db.collection("users").document(uid), identityDoc, SetOptions.merge())

            // 2. Keep users_private/{uid} aligned if it exists
            if (privateSnap.exists()) {
                val privateUpdates = mutableMapOf<String, Any>(
                    "linkedProviders" to linked,
                    "hasPasswordAuth" to hasPassword,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!effectiveEmail.isNullOrBlank()) {
                    privateUpdates["email"] = effectiveEmail.take(120)
                }
                if (hasPassword && !effectiveAuthEmail.isNullOrBlank()) {
                    privateUpdates["authEmail"] = effectiveAuthEmail
                }
                if (!phone.isNullOrBlank()) {
                    privateUpdates["phoneNumber"] = phone.take(20)
                    if (formattedPhone != null) {
                        privateUpdates["phone"] = formattedPhone.take(20)
                    }
                }
                batch.update(privateRef, privateUpdates)
            }

            // 3. Keep ALL auth_aliases (username, phone, email) aligned with the exact password provider email
            if (hasPassword && !effectiveAuthEmail.isNullOrBlank()) {
                aliasKeysToUpsert.forEach { (hash, entryType) ->
                    addAuthAliasToBatch(
                        batch = batch,
                        aliasHash = hash,
                        existingSnap = aliasSnaps[hash],
                        uid = uid,
                        authEmail = effectiveAuthEmail,
                        entryType = entryType
                    )
                }
            }

            batch.commit().await()
            Result.success(linked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun autoRepairAuthAliasesIfNeeded() {
        val user = auth.currentUser ?: return
        runCatching {
            user.reload().await()
            if (hasEmailPasswordProvider()) {
                syncLinkedProvidersToFirestore()
            }
        }
    }

    private suspend fun writeAuthAlias(
        uid: String,
        key: String,
        authEmail: String,
        entryType: String
    ) {
        val hash = sha256Hex(key)
        val ref = db.collection("auth_aliases").document(hash)
        runCatching {
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "uid" to uid,
                        "authEmail" to authEmail.take(160),
                        "entryType" to entryType,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (snap.getString("uid") == uid) {
                ref.update(
                    mapOf(
                        "authEmail" to authEmail.take(160),
                        "entryType" to entryType,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun linkCredentialToCurrentUser(credential: AuthCredential): Result<List<String>> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Debes iniciar sesión primero."))
        return try {
            user.linkWithCredential(credential).await()
            runCatching { user.reload().await() }
            runCatching { user.getIdToken(true).await() }
            syncLinkedProvidersToFirestore()
            Result.success(getLinkedProviderIds())
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(
                IllegalStateException("Esta cuenta de Google ya está vinculada a otro perfil de VYB. Inicia sesión con ella o elige otra cuenta.")
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthCredentialHelper.mapFirebaseAuthError(
                        e,
                        "No se pudo vincular este método de inicio de sesión."
                    )
                )
            )
        }
    }

    suspend fun linkEmailPasswordToCurrentUser(
        rawEmail: String,
        rawPassword: String
    ): Result<List<String>> {
        val email = AuthCredentialHelper.sanitizeEmail(rawEmail)
        val password = AuthCredentialHelper.sanitizePassword(rawPassword)
        val emailErr = AuthCredentialHelper.validateEmail(email)
        if (emailErr != null) return Result.failure(IllegalArgumentException(emailErr))
        val passErr = AuthCredentialHelper.validatePassword(password)
        if (passErr != null) return Result.failure(IllegalArgumentException(passErr))
        val credential = EmailAuthProvider.getCredential(email, password)
        return linkCredentialToCurrentUser(credential)
    }

    suspend fun linkGoogleIdTokenToCurrentUser(idToken: String): Result<List<String>> {
        if (idToken.isBlank()) {
            return Result.failure(IllegalArgumentException("Token de Google inválido."))
        }
        if (GoogleAuthProvider.PROVIDER_ID in getLinkedProviderIds()) {
            syncLinkedProvidersToFirestore()
            return Result.success(getLinkedProviderIds())
        }
        return linkCredentialToCurrentUser(GoogleAuthProvider.getCredential(idToken, null))
    }

    suspend fun linkPhoneCredentialToCurrentUser(credential: PhoneAuthCredential): Result<List<String>> {
        return linkCredentialToCurrentUser(credential)
    }

    suspend fun unlinkProviderFromCurrentUser(providerId: String): Result<List<String>> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Debes iniciar sesión primero."))
        val activeProviders = getLinkedProviderIds()
        if (providerId !in activeProviders) {
            return Result.failure(IllegalStateException("Este método no está vinculado a tu cuenta."))
        }
        if (activeProviders.size <= 1) {
            return Result.failure(
                IllegalStateException("Debes mantener al menos un método de inicio de sesión activo para no perder acceso a tu cuenta.")
            )
        }
        return try {
            user.unlink(providerId).await()
            runCatching { user.reload().await() }
            syncLinkedProvidersToFirestore()
            Result.success(getLinkedProviderIds())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthCredentialHelper.mapFirebaseAuthError(
                        e,
                        "No se pudo desvincular este método de acceso."
                    )
                )
            )
        }
    }

    /**
     * Submits an immutable abuse report to `/safety_reports/{reportId}` matching strict
     * zero-trust Firestore rules (`reporterUid == auth.uid`, `targetUid != auth.uid`).
     */
    suspend fun submitSafetyReport(
        targetUid: String,
        targetType: com.example.data.model.SafetyReportTargetType,
        reason: com.example.data.model.SafetyReportReason,
        targetId: String? = null,
        targetDisplayName: String? = null,
        details: String? = null
    ): Result<String> {
        val reporterUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión para enviar un reporte."))
        val cleanTargetUid = targetUid.trim()
        if (cleanTargetUid.isBlank()) {
            return Result.failure(IllegalArgumentException("No se pudo identificar el objetivo del reporte."))
        }
        if (cleanTargetUid == reporterUid) {
            return Result.failure(IllegalArgumentException("No puedes reportarte a ti mismo."))
        }

        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        val payload = linkedMapOf<String, Any>(
            "reporterUid" to reporterUid,
            "targetUid" to cleanTargetUid,
            "targetType" to targetType.wireValue,
            "reason" to reason.wireValue,
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp()
        )
        targetId?.trim()?.take(128)?.takeIf { it.isNotEmpty() }?.let { payload["targetId"] = it }
        targetDisplayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let { payload["targetDisplayName"] = it }
        details?.trim()?.take(400)?.takeIf { it.isNotEmpty() }?.let { payload["details"] = it }

        val path = "safety_reports/$reportId"
        return try {
            db.collection("safety_reports").document(reportId).set(payload).await()
            Result.success(reportId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(IllegalStateException("No se pudo enviar tu reporte. Intenta de nuevo."))
        }
    }

    /**
     * Checks server-managed RBAC registry `/admin_users/{uid}` (`active == true`).
     * Never throws to callers; returns `false` for non-admin or missing entries.
     */
    suspend fun isCurrentUserAdmin(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            val snap = db.collection("admin_users").document(uid).get().await()
            snap.exists() && snap.getBoolean("active") == true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Streams safety reports for verified admins (`limit 100`, newest first).
     */
    fun observeAllSafetyReports(): Flow<List<com.example.data.model.SafetyReportItem>> = callbackFlow {
        val registration = db.collection("safety_reports")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val reporterUid = doc.getString("reporterUid") ?: return@mapNotNull null
                    val targetUid = doc.getString("targetUid") ?: return@mapNotNull null
                    val targetTypeWire = doc.getString("targetType") ?: "user"
                    val reasonWire = doc.getString("reason") ?: "other"
                    val targetType = com.example.data.model.SafetyReportTargetType.entries
                        .firstOrNull { it.wireValue == targetTypeWire }
                        ?: com.example.data.model.SafetyReportTargetType.USER
                    val reason = com.example.data.model.SafetyReportReason.entries
                        .firstOrNull { it.wireValue == reasonWire }
                        ?: com.example.data.model.SafetyReportReason.OTHER
                    com.example.data.model.SafetyReportItem(
                        reportId = doc.id,
                        reporterUid = reporterUid,
                        targetUid = targetUid,
                        targetType = targetType,
                        targetId = doc.getString("targetId"),
                        targetDisplayName = doc.getString("targetDisplayName"),
                        reason = reason,
                        details = doc.getString("details"),
                        status = com.example.data.model.SafetyReportStatus.fromWireValue(doc.getString("status")),
                        moderatorNote = doc.getString("moderatorNote"),
                        reviewedBy = doc.getString("reviewedBy"),
                        createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Atomically updates a safety report's moderation status/note and appends an immutable
     * PII-free entry to `/admin_audit_logs/{logId}`.
     */
    suspend fun updateSafetyReportStatus(
        reportId: String,
        fromStatus: com.example.data.model.SafetyReportStatus,
        toStatus: com.example.data.model.SafetyReportStatus,
        moderatorNote: String
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión como administrador."))
        val cleanReportId = reportId.trim()
        if (cleanReportId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Reporte inválido."))
        }
        val cleanNote = moderatorNote.trim().take(500)
        val action = if (fromStatus != toStatus) "report_status_updated" else "report_note_updated"
        val auditId = "audit_${UUID.randomUUID().toString().replace("-", "").take(24)}"

        return try {
            val batch = db.batch()
            val reportRef = db.collection("safety_reports").document(cleanReportId)
            batch.update(
                reportRef,
                mapOf(
                    "status" to toStatus.wireValue,
                    "moderatorNote" to cleanNote,
                    "reviewedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val auditRef = db.collection("admin_audit_logs").document(auditId)
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to adminUid,
                    "action" to action,
                    "targetReportId" to cleanReportId,
                    "fromStatus" to fromStatus.wireValue,
                    "toStatus" to toStatus.wireValue,
                    "noteLength" to cleanNote.length,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "safety_reports/$cleanReportId")
            Result.failure(IllegalStateException("No se pudo guardar la revisión. Verifica tus permisos de administrador."))
        }
    }

    /**
     * Permanently deletes the authenticated user's VYB account after reauthentication.
     * Reauthenticates FIRST so Firestore records are never purged if verification fails.
     */
    suspend fun deleteCurrentAccount(
        reauthCredential: AuthCredential,
        publicUser: PublicUser?,
        privateUser: PrivateUser?
    ): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No hay una sesión activa."))
        val uid = user.uid
        return try {
            // 1. Mandatory fresh reauthentication before deleting any user data
            user.reauthenticate(reauthCredential).await()

            // 2. Clean up owned subcollections (best-effort)
            for (subcol in listOf("contacts", "starred_messages")) {
                runCatching {
                    val docs = db.collection("users").document(uid)
                        .collection(subcol)
                        .limit(200)
                        .get()
                        .await()
                        .documents
                    for (chunk in docs.chunked(400)) {
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }

            // 3. Clean up owned directory & login alias entries (best-effort)
            val usernameKey = normalizeUsername(publicUser?.username.orEmpty())
            val phoneLookupKeys = buildSet {
                privateUser?.phone?.let { com.example.core.CountryPhoneHelper.toCanonicalLookupKey(it)?.let(::add) }
                privateUser?.phoneNumber?.let { com.example.core.CountryPhoneHelper.toCanonicalLookupKey(it)?.let(::add) }
                user.phoneNumber?.let { com.example.core.CountryPhoneHelper.toCanonicalLookupKey(it)?.let(::add) }
            }
            val emailKeys = buildSet {
                privateUser?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let(::add)
                privateUser?.authEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let(::add)
                user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let(::add)
            }

            if (usernameKey.length >= 3) {
                runCatching { db.collection("directory_lookup").document("user_$usernameKey").delete().await() }
                runCatching { db.collection("auth_aliases").document(sha256Hex("username:$usernameKey")).delete().await() }
            }
            for (phoneKey in phoneLookupKeys) {
                runCatching { db.collection("directory_lookup").document("phone_$phoneKey").delete().await() }
                runCatching { db.collection("auth_aliases").document(sha256Hex("phone:$phoneKey")).delete().await() }
            }
            for (emailKey in emailKeys) {
                runCatching { db.collection("auth_aliases").document(sha256Hex("email:$emailKey")).delete().await() }
            }

            // 4. Delete core user profile & private docs
            runCatching { db.collection("sinpe_profiles").document(uid).delete().await() }
            runCatching { db.collection("users_private").document(uid).delete().await() }
            runCatching { db.collection("users_public").document(uid).delete().await() }
            runCatching { db.collection("users").document(uid).delete().await() }

            // 5. Permanently delete Firebase Authentication account
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    AuthCredentialHelper.mapFirebaseAuthError(
                        e,
                        "No se pudo eliminar la cuenta. Verifica tu identidad e intenta de nuevo."
                    )
                )
            )
        }
    }

    companion object {
        private val DIACRITICS_REGEX = Regex("\\p{Mn}+")
        private val PHONE_KEY_REGEX = Regex("^[0-9]{8,15}$")
        private val VALID_LOOKUP_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun stripAccents(raw: String): String {
            if (raw.isBlank()) return ""
            return Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replace(DIACRITICS_REGEX, "")
                .lowercase()
        }

        fun normalizeUsername(raw: String): String =
            stripAccents(raw).trim().removePrefix("@").replace(Regex("[^a-z0-9_]"), "")

        fun normalizeCrPhone(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            var digits = raw.filter { it.isDigit() }
            if (digits.startsWith("00") && digits.length > 10) {
                digits = digits.substring(2)
            }
            val eight = when {
                digits.length == 11 && digits.startsWith("506") -> digits.substring(3)
                digits.length == 8 -> digits
                else -> return null
            }
            return if (eight.length == 8) eight else null
        }

        /**
         * Normalizes any phone string ignoring spaces, dashes, parentheses, dots, `+`,
         * and country-code prefixes (`+506`, `00506`, `506`, etc.) into a canonical
         * comparison key. Costa Rican numbers always normalize to 8 local digits.
         */
        fun extractCanonicalPhoneKey(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val cr8 = normalizeCrPhone(raw)
            if (cr8 != null) return cr8
            var digits = raw.filter { it.isDigit() }
            if (digits.startsWith("00") && digits.length > 9) {
                digits = digits.substring(2)
            }
            return if (digits.length in 7..15) digits else null
        }

        /**
         * Builds normalized phone lookup keys (without the `phone_` prefix) for matching
         * against `directory_lookup/phone_<key>`.
         */
        fun buildPhoneLookupDigits(raw: String?): List<String> {
            val canonical = extractCanonicalPhoneKey(raw) ?: return emptyList()
            val out = linkedSetOf<String>()
            if (canonical.matches(PHONE_KEY_REGEX)) {
                out.add(canonical)
            }
            if (canonical.length > 8) {
                val tail8 = canonical.takeLast(8)
                if (tail8.matches(PHONE_KEY_REGEX)) {
                    out.add(tail8)
                }
            }
            return out.toList()
        }

        /**
         * Generates up to 5 safe `directory_lookup` document IDs for a search query by
         * phone number, `@username`, or display-name tokens (accent-insensitive).
         */
        fun buildDirectorySearchKeys(query: String): List<String> {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return emptyList()

            val keys = linkedSetOf<String>()
            val hasLetters = trimmed.any { it.isLetter() }
            val queryDigits = trimmed.filter { it.isDigit() }

            // 1. Phone candidates (handles "8888-8888", "88888888", "+506 8888 8888", "(506) 8888-8888", etc.)
            if (!trimmed.startsWith("@") && (!hasLetters || queryDigits.length >= 8)) {
                buildPhoneLookupDigits(trimmed).forEach { digits ->
                    keys.add("phone_$digits")
                }
            }

            // 2. Username / display-name candidates (accent-free)
            if (hasLetters || trimmed.startsWith("@")) {
                val cleaned = stripAccents(trimmed).removePrefix("@").trim()
                val compact = cleaned.replace(Regex("[^a-z0-9_]"), "").take(30)
                if (compact.length >= 3) {
                    keys.add("user_$compact")
                }
                val underscored = cleaned.replace(Regex("[^a-z0-9]+"), "_").trim('_').take(30)
                if (underscored.length >= 3) {
                    keys.add("user_$underscored")
                }
                val tokens = cleaned.split(Regex("[^a-z0-9_]+")).filter { it.length >= 3 }
                if (tokens.size >= 2) {
                    val joinedFirstTwo = "${tokens[0]}_${tokens[1]}".take(30)
                    keys.add("user_$joinedFirstTwo")
                    keys.add("user_${tokens[0].take(30)}")
                }
            }

            return keys
                .filter { it.matches(VALID_LOOKUP_ID_REGEX) }
                .take(5)
        }

        fun textMatchesQuery(candidate: String?, query: String): Boolean {
            if (candidate.isNullOrBlank()) return false
            val q = stripAccents(query.trim()).removePrefix("@")
            if (q.isBlank()) return true
            return stripAccents(candidate).contains(q)
        }

        fun phoneMatchesQuery(
            contactRawPhone: String?,
            contactCanonicalKey: String?,
            query: String
        ): Boolean {
            val qDigits = query.filter { it.isDigit() }
            if (qDigits.length < 2) return false

            val contactDigits = contactRawPhone.orEmpty().filter { it.isDigit() }
            val canonical = contactCanonicalKey ?: extractCanonicalPhoneKey(contactRawPhone).orEmpty()
            if (contactDigits.isEmpty() && canonical.isEmpty()) return false

            val qVariants = buildSet {
                add(qDigits)
                val qStripped00 = if (qDigits.startsWith("00") && qDigits.length > 4) qDigits.substring(2) else qDigits
                add(qStripped00)
                if (qStripped00.startsWith("506") && qStripped00.length >= 5) {
                    add(qStripped00.substring(3))
                }
                extractCanonicalPhoneKey(query)?.let { add(it) }
            }.filter { it.length >= 2 }

            val targetVariants = buildSet {
                if (contactDigits.isNotEmpty()) add(contactDigits)
                if (canonical.isNotEmpty()) add(canonical)
                if (canonical.length == 8) add("506$canonical")
                if (contactDigits.length > 8) add(contactDigits.takeLast(8))
            }

            return qVariants.any { qv -> targetVariants.any { tv -> tv.contains(qv) } }
        }

        fun normalizeBlockedPhoneDigits(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val cr = normalizeCrPhone(raw)
            if (cr != null) return cr
            val digits = raw.filter { it.isDigit() }
            return if (digits.length in 8..15) digits else null
        }

        fun formatCrPhone(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val eight = normalizeCrPhone(raw) ?: return raw.trim().takeIf { it.isNotBlank() }
            return "+506 ${eight.substring(0, 4)}-${eight.substring(4, 8)}"
        }

        fun sha256Hex(raw: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        /**
         * Deduplicates saved contacts by unique [SavedContact.contactUid] and normalized
         * Costa Rican +506 phone number, retaining the richest / most recent record.
         */
        fun deduplicateContacts(contacts: List<SavedContact>): List<SavedContact> {
            if (contacts.size <= 1) return contacts.sortedBy { it.displayName.lowercase() }

            fun contactScore(c: SavedContact): Long {
                var score = 0L
                if (c.contactUid.isNotBlank() && c.id == c.contactUid) score += 10_000L
                if (!c.sinpePhone.isNullOrBlank()) score += 500L
                if (c.sinpeBank.isNotBlank()) score += 300L
                if (!c.avatarUrl.isNullOrBlank()) score += 200L
                if (c.username.isNotBlank()) score += 100L
                return score
            }

            fun pickPreferred(a: SavedContact, b: SavedContact): SavedContact {
                val aUpdated = a.updatedAt?.seconds ?: 0L
                val bUpdated = b.updatedAt?.seconds ?: 0L
                val scoreDiff = contactScore(a) - contactScore(b)
                return when {
                    scoreDiff > 0L -> a
                    scoreDiff < 0L -> b
                    bUpdated > aUpdated -> b
                    else -> a
                }
            }

            // 1. Deduplicate by contactUid (falling back to document id)
            val byUid = linkedMapOf<String, SavedContact>()
            for (contact in contacts) {
                val uidKey = contact.contactUid.trim().ifBlank { contact.id.trim() }
                if (uidKey.isBlank()) continue
                val existing = byUid[uidKey]
                byUid[uidKey] = if (existing == null) contact else pickPreferred(existing, contact)
            }

            // 2. Deduplicate by normalized +506 phone number (when present)
            val byPhone = linkedMapOf<String, SavedContact>()
            val withoutPhone = mutableListOf<SavedContact>()
            for (contact in byUid.values) {
                val phoneKey = normalizeCrPhone(contact.sinpePhone)
                if (phoneKey == null) {
                    withoutPhone.add(contact)
                } else {
                    val existing = byPhone[phoneKey]
                    byPhone[phoneKey] = if (existing == null) contact else pickPreferred(existing, contact)
                }
            }

            return (byPhone.values + withoutPhone)
                .distinctBy { it.contactUid.trim().ifBlank { it.id.trim() } }
                .sortedBy { it.displayName.lowercase() }
        }

        enum class LoginIdentifierKind { EMAIL, PHONE, USERNAME }

        data class ParsedLoginIdentifier(
            val kind: LoginIdentifierKind,
            val normalizedKey: String
        )

        fun classifyLoginIdentifier(rawIdentifier: String): ParsedLoginIdentifier? {
            val trimmed = rawIdentifier.trim()
            if (trimmed.isBlank()) return null
            val isEmail = !trimmed.startsWith("@") && trimmed.contains("@") && trimmed.contains(".")
            if (isEmail) {
                return ParsedLoginIdentifier(LoginIdentifierKind.EMAIL, trimmed.lowercase())
            }
            val phoneKey = if (!trimmed.startsWith("@") && !trimmed.any { it.isLetter() }) {
                com.example.core.CountryPhoneHelper.toCanonicalLookupKey(trimmed)
            } else {
                null
            }
            if (phoneKey != null) {
                return ParsedLoginIdentifier(LoginIdentifierKind.PHONE, phoneKey)
            }
            val cleanUser = normalizeUsername(trimmed)
            if (cleanUser.length < 3) return null
            return ParsedLoginIdentifier(LoginIdentifierKind.USERNAME, cleanUser)
        }

        fun buildCandidateAuthEmails(
            directEmail: String?,
            aliasEmail: String?
        ): List<String> {
            return listOfNotNull(
                aliasEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() },
                directEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            ).distinct()
        }
    }
}
