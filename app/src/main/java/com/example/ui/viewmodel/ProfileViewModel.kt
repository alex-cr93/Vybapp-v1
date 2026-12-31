package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.AuthCredentialHelper
import com.example.core.LocationHelper
import com.example.core.MediaUtils
import com.example.core.PreferencesStore
import com.example.core.VybInstantAlertsService
import com.example.data.model.AiModelChoice
import com.example.data.model.LiveLocationScope
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PrivateLocationInfo
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SinpeVisibility
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.repository.UserRepository
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val TAG = "ProfileViewModel"

data class AccountLinkingUiState(
    val linkedProviders: Set<String> = emptySet(),
    val linkedEmail: String? = null,
    val linkedPhone: String? = null,
    val isBusy: Boolean = false,
    val pendingPhoneVerificationId: String? = null,
    val pendingPhoneNumber: String? = null
) {
    val hasPhone: Boolean get() = PhoneAuthProvider.PROVIDER_ID in linkedProviders
    val hasEmailPassword: Boolean get() = EmailAuthProvider.PROVIDER_ID in linkedProviders
    val hasGoogle: Boolean get() = GoogleAuthProvider.PROVIDER_ID in linkedProviders
    val canUnlinkAny: Boolean get() = linkedProviders.size > 1
}

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val preferencesStore: PreferencesStore,
    private val currentUserId: String
) : ViewModel() {

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _coverUploadProgress = MutableStateFlow<Float?>(null)
    val coverUploadProgress: StateFlow<Float?> = _coverUploadProgress.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _privateLocation = MutableStateFlow<PrivateLocationInfo?>(null)
    val privateLocation: StateFlow<PrivateLocationInfo?> = _privateLocation.asStateFlow()

    private val _blockedProfiles = MutableStateFlow<List<PublicUser>>(emptyList())
    val blockedProfiles: StateFlow<List<PublicUser>> = _blockedProfiles.asStateFlow()

    private val _accountLinkingState = MutableStateFlow(AccountLinkingUiState())
    val accountLinkingState: StateFlow<AccountLinkingUiState> = _accountLinkingState.asStateFlow()
    private var phoneLinkResendToken: PhoneAuthProvider.ForceResendingToken? = null

    private val _retryTrigger = MutableStateFlow(0)
    private val _optimisticPhonePatch = MutableStateFlow<Pair<Boolean, String?>?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val publicProfileState: StateFlow<UiState<PublicUser?>> =
        _retryTrigger
            .flatMapLatest {
                userRepository.observePublicProfile(currentUserId)
                    .map<PublicUser?, UiState<PublicUser?>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w(TAG, "Error observing public profile", root)
                        emit(UiState.Error(root.message ?: "Error al cargar el perfil."))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun retryProfileLoad() {
        _retryTrigger.value = _retryTrigger.value + 1
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val privateProfileState: StateFlow<PrivateUser?> =
        combine(
            _retryTrigger.flatMapLatest {
                userRepository.observePrivateProfile(currentUserId)
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        emit(null)
                    }
            },
            _optimisticPhonePatch
        ) { remotePrivate, phonePatch ->
            if (phonePatch != null && phonePatch.first) {
                (remotePrivate ?: PrivateUser(userId = currentUserId)).copy(phone = phonePatch.second)
            } else {
                remotePrivate
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val themeMode: StateFlow<ThemeMode> = preferencesStore.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.SYSTEM)

    val aiModelChoice: StateFlow<AiModelChoice> = preferencesStore.aiModel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AiModelChoice.LITE)

    val privateLocationEnabled: StateFlow<Boolean> = preferencesStore.privateLocationEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val instantBackgroundAlertsEnabled: StateFlow<Boolean> = preferencesStore.instantBackgroundAlertsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val blockedPhones: StateFlow<List<String>> = privateProfileState
        .map { it?.blockedPhones.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val moderationReports: StateFlow<List<com.example.data.model.SafetyReportItem>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) {
                    kotlinx.coroutines.flow.flowOf(emptyList())
                } else {
                    userRepository.observeAllSafetyReports()
                        .catch { emit(emptyList()) }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        refreshLinkedProviders()
        viewModelScope.launch {
            runCatching { userRepository.syncLinkedProvidersToFirestore() }
        }
        viewModelScope.launch {
            _isAdmin.value = runCatching { userRepository.isCurrentUserAdmin() }.getOrDefault(false)
        }
        viewModelScope.launch {
            privateProfileState.collect { priv ->
                val uids = priv?.blockedUids ?: emptyList()
                if (uids.isEmpty()) {
                    _blockedProfiles.value = emptyList()
                } else {
                    _blockedProfiles.value = uids.map { uid ->
                        userRepository.getPublicUser(uid)
                            ?: PublicUser(
                                id = uid,
                                userId = uid,
                                displayName = "Usuario VYB",
                                username = uid.take(10)
                            )
                    }
                }
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }

    fun setAiModelChoice(choice: AiModelChoice) {
        viewModelScope.launch { preferencesStore.setAiModel(choice) }
    }

    fun setInstantBackgroundAlertsEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setInstantBackgroundAlertsEnabled(enabled)
            VybInstantAlertsService.syncServiceState(
                context = context,
                enabled = enabled,
                isAppInForeground = true
            )
            _actionMessage.value = if (enabled) {
                "Conexión instantánea en segundo plano activada."
            } else {
                "Conexión instantánea en segundo plano en pausa."
            }
        }
    }

    fun refreshPrivateLocation(context: Context) {
        viewModelScope.launch {
            preferencesStore.setPrivateLocationEnabled(true)
            val res = LocationHelper(context).fetchPrivateLocation()
            if (res.isSuccess) {
                _privateLocation.value = res.getOrNull()
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo obtener la ubicación privada."
            }
        }
    }

    fun disablePrivateLocation() {
        viewModelScope.launch {
            preferencesStore.setPrivateLocationEnabled(false)
            _privateLocation.value = null
        }
    }

    fun saveProfile(
        displayName: String,
        username: String,
        sinpeBank: String,
        phone: String?,
        email: String?,
        quickStatus: String,
        locationLabel: String?,
        bio: String?,
        avatarUrl: String?,
        isVerified: Boolean,
        sinpeVisibility: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.saveFullProfile(
                displayName = displayName,
                rawUsername = username,
                sinpeBank = sinpeBank,
                rawPhone = phone,
                email = email,
                quickStatus = quickStatus,
                locationLabel = locationLabel,
                bio = bio,
                avatarUrl = avatarUrl,
                isVerified = isVerified,
                sinpeVisibility = sinpeVisibility
            )
            _isSaving.value = false
            if (res.isSuccess) {
                val formattedSavedPhone = UserRepository.formatCrPhone(phone)
                _optimisticPhonePatch.value = true to formattedSavedPhone
                _actionMessage.value = "Perfil actualizado correctamente."
                onSuccess()
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar el perfil."
            }
        }
    }

    fun uploadAvatar(context: Context, uri: Uri, currentPublic: PublicUser, currentPrivate: PrivateUser?, isVerified: Boolean) {
        viewModelScope.launch {
            _isSaving.value = true
            val dataUri = MediaUtils.compressAvatarDataUri(context, uri)
            if (dataUri == null) {
                _isSaving.value = false
                _actionMessage.value = "No se pudo procesar la foto de perfil."
                return@launch
            }
            val resolvedBank = currentPublic.sinpeBank.orEmpty()
            val resolvedVisibility = currentPrivate?.sinpeVisibility
                ?.takeIf { it.isNotBlank() }
                ?: SinpeVisibility.CONTACTS_ONLY.key
            val res = userRepository.saveFullProfile(
                displayName = currentPublic.displayName,
                rawUsername = currentPublic.username,
                sinpeBank = resolvedBank,
                rawPhone = currentPrivate?.phone,
                email = currentPrivate?.email,
                quickStatus = currentPublic.quickStatus,
                locationLabel = currentPublic.locationLabel,
                bio = currentPublic.bio,
                avatarUrl = dataUri,
                isVerified = isVerified,
                sinpeVisibility = resolvedVisibility
            )
            _isSaving.value = false
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo subir la foto."
            }
        }
    }

    fun uploadCoverPhoto(context: Context, uri: Uri, previousVideoMediaId: String? = null) {
        uploadCoverMedia(context = context, uri = uri, previousVideoMediaId = previousVideoMediaId)
    }

    fun uploadCoverMedia(
        context: Context,
        uri: Uri,
        previousVideoMediaId: String? = null,
        coverStartMs: Long = 0L
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _coverUploadProgress.value = 0.05f
            try {
                val info = MediaUtils.inspectMediaUri(context, uri)
                if (info.isVideo) {
                    val prepared = MediaUtils.prepareCoverVideoPayload(
                        context = context,
                        uri = uri,
                        startPositionMs = coverStartMs,
                        onProgress = { p -> _coverUploadProgress.value = (p * 0.65f).coerceIn(0.05f, 0.68f) }
                    )
                    if (prepared.isFailure) {
                        _actionMessage.value = prepared.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo optimizar tu Portada Live."
                        return@launch
                    }
                    val payload = prepared.getOrThrow()
                    val uploadRes = userRepository.uploadPublicCoverVideo(
                        payload = payload,
                        onProgress = { p -> _coverUploadProgress.value = 0.68f + p * 0.28f }
                    )
                    if (uploadRes.isFailure) {
                        _actionMessage.value = uploadRes.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo subir tu Portada Live."
                        return@launch
                    }
                    val newVideoId = uploadRes.getOrThrow()
                    val saveRes = userRepository.updateCoverMedia(
                        coverPhotoUrl = payload.previewDataUri,
                        coverVideoMediaId = newVideoId
                    )
                    if (saveRes.isSuccess) {
                        if (!previousVideoMediaId.isNullOrBlank() && previousVideoMediaId != newVideoId) {
                            userRepository.deletePublicMediaBestEffort(previousVideoMediaId)
                        }
                        _actionMessage.value = "Portada Live actualizada (bucle hasta 10 s)."
                    } else {
                        userRepository.deletePublicMediaBestEffort(newVideoId)
                        _actionMessage.value = saveRes.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo guardar tu Portada Live."
                    }
                } else {
                    _coverUploadProgress.value = 0.35f
                    val dataUri = MediaUtils.compressCoverPhotoDataUri(context, uri)
                    if (dataUri == null) {
                        _actionMessage.value = "No se pudo procesar tu Portada Live."
                        return@launch
                    }
                    _coverUploadProgress.value = 0.80f
                    val res = userRepository.updateCoverMedia(
                        coverPhotoUrl = dataUri,
                        coverVideoMediaId = null
                    )
                    if (res.isSuccess) {
                        if (!previousVideoMediaId.isNullOrBlank()) {
                            userRepository.deletePublicMediaBestEffort(previousVideoMediaId)
                        }
                        _actionMessage.value = "Portada Live actualizada correctamente."
                    } else {
                        _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo actualizar tu Portada Live."
                    }
                }
            } finally {
                _coverUploadProgress.value = null
                _isSaving.value = false
            }
        }
    }

    fun selectProfileBackgroundPreset(presetKey: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateProfileAppearance(
                backgroundPreset = presetKey,
                clearBackgroundUrl = true
            )
            _isSaving.value = false
            if (res.isSuccess) {
                _actionMessage.value = "Fondo de perfil actualizado."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo guardar el fondo de perfil."
            }
        }
    }

    fun uploadProfileBackgroundPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val dataUri = MediaUtils.compressProfileBackgroundDataUri(context, uri)
                if (dataUri == null) {
                    _actionMessage.value = "No se pudo procesar la imagen de fondo."
                    return@launch
                }
                val res = userRepository.updateProfileAppearance(
                    backgroundPreset = "custom",
                    backgroundUrl = dataUri
                )
                if (res.isSuccess) {
                    _actionMessage.value = "Fondo personalizado guardado en tu perfil."
                } else {
                    _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo guardar el fondo personalizado."
                }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun selectProfileGradientPreset(presetKey: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateProfileAppearance(gradientPreset = presetKey)
            _isSaving.value = false
            if (res.isSuccess) {
                _actionMessage.value = "Paleta de degradados aplicada."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo guardar la paleta de degradados."
            }
        }
    }

    fun resetProfileAppearance() {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateProfileAppearance(
                backgroundPreset = "default",
                clearBackgroundUrl = true,
                gradientPreset = "default"
            )
            _isSaving.value = false
            if (res.isSuccess) {
                _actionMessage.value = "Estilo clásico de VYB restaurado."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo restaurar el estilo del perfil."
            }
        }
    }

    fun selectChatWallpaperPreset(presetKey: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateChatWallpaper(
                preset = presetKey,
                clearWallpaperUrl = true
            )
            _isSaving.value = false
            if (res.isSuccess) {
                _actionMessage.value = "Fondo de chats actualizado."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo guardar el fondo de chats."
            }
        }
    }

    fun uploadChatWallpaperPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val dataUri = MediaUtils.compressProfileBackgroundDataUri(context, uri)
                if (dataUri == null) {
                    _actionMessage.value = "No se pudo procesar la foto para el fondo de chats."
                    return@launch
                }
                val res = userRepository.updateChatWallpaper(
                    preset = "custom",
                    wallpaperUrl = dataUri
                )
                if (res.isSuccess) {
                    _actionMessage.value = "Fondo personalizado aplicado a todos tus chats."
                } else {
                    _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo guardar el fondo de chats."
                }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateQuickStatus(status: String) {
        viewModelScope.launch {
            val trimmed = status.trim()
            val res = userRepository.updateQuickStatus(status)
            if (res.isSuccess) {
                _actionMessage.value = if (trimmed.isEmpty()) {
                    "Estado borrado."
                } else {
                    "Estado actualizado."
                }
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo actualizar tu estado."
            }
        }
    }

    fun updateSinpeVisibility(visibility: String) {
        viewModelScope.launch {
            val res = userRepository.updateSinpeVisibility(visibility)
            if (res.isSuccess) {
                val label = SinpeVisibility.fromKey(visibility).label
                _actionMessage.value = "Privacidad SINPE: $label."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo actualizar la privacidad SINPE."
            }
        }
    }

    fun updatePrivacySettings(
        readReceipts: Boolean,
        showOnlineStatus: Boolean,
        soundEnabled: Boolean,
        callAlertsEnabled: Boolean,
        sinpeAlertsEnabled: Boolean
    ) {
        viewModelScope.launch {
            userRepository.updatePrivacySettings(
                readReceipts = readReceipts,
                showOnlineStatus = showOnlineStatus,
                soundEnabled = soundEnabled,
                callAlertsEnabled = callAlertsEnabled,
                sinpeAlertsEnabled = sinpeAlertsEnabled
            )
        }
    }

    fun setHideNotificationPreviews(hide: Boolean) {
        viewModelScope.launch {
            preferencesStore.setHideNotificationPreviews(hide)
            userRepository.syncHideNotificationPreviews(hide)
        }
    }

    fun updateGranularPrivacyVisibility(
        lastSeenVisibility: PrivacyVisibility,
        onlineStatusVisibility: PrivacyVisibility,
        storiesVisibility: PrivacyVisibility
    ) {
        viewModelScope.launch {
            val res = userRepository.updateGranularPrivacyVisibility(
                lastSeenVisibility = lastSeenVisibility,
                onlineStatusVisibility = onlineStatusVisibility,
                storiesVisibility = storiesVisibility
            )
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo guardar tu configuración de privacidad."
            }
        }
    }

    fun updateLiveLocationPrivacy(
        scope: LiveLocationScope,
        durationMin: Int,
        showDistance: Boolean
    ) {
        viewModelScope.launch {
            val res = userRepository.updateLiveLocationPrivacy(
                scope = scope,
                durationMin = durationMin,
                showDistance = showDistance
            )
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo guardar la privacidad de ubicación."
            }
        }
    }

    fun unblockUser(uid: String) {
        viewModelScope.launch {
            val res = userRepository.toggleBlockUser(uid, block = false)
            if (res.isSuccess) {
                _actionMessage.value = "Contacto desbloqueado."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo desbloquear."
            }
        }
    }

    fun blockUser(uid: String, displayName: String? = null) {
        viewModelScope.launch {
            val res = userRepository.toggleBlockUser(uid, block = true)
            if (res.isSuccess) {
                _actionMessage.value = if (!displayName.isNullOrBlank()) {
                    "$displayName bloqueado."
                } else {
                    "Contacto bloqueado."
                }
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo bloquear."
            }
        }
    }

    fun unblockPhone(phone: String) {
        viewModelScope.launch {
            val res = userRepository.toggleBlockPhone(phone, block = false)
            if (res.isSuccess) {
                _actionMessage.value = "Número desbloqueado."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo desbloquear el número."
            }
        }
    }

    fun blockByIdentifier(
        query: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = userRepository.blockContactOrIdentifier(query)
            if (res.isSuccess) {
                val msg = res.getOrThrow()
                _actionMessage.value = msg
                onResult(true, msg)
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "No se pudo bloquear."
                _actionMessage.value = err
                onResult(false, err)
            }
        }
    }

    fun hasEmailPasswordProvider(): Boolean = userRepository.hasEmailPasswordProvider()

    fun updateAccountPassword(
        context: Context,
        currentPassword: String?,
        newPassword: String,
        currentPublic: PublicUser,
        currentPrivate: PrivateUser?,
        onSuccess: () -> Unit = {}
    ) {
        val cleanNew = AuthCredentialHelper.sanitizePassword(newPassword)
        val validationErr = AuthCredentialHelper.validatePassword(cleanNew, "La nueva contraseña")
        if (validationErr != null) {
            _actionMessage.value = validationErr
            return
        }
        val cleanCurrent = currentPassword?.let { AuthCredentialHelper.sanitizePassword(it) }
            ?.takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updatePasswordAndSyncAliases(
                newPassword = cleanNew,
                username = currentPublic.username,
                phone = currentPrivate?.phone,
                contactEmail = currentPrivate?.email,
                existingAuthEmail = currentPrivate?.authEmail,
                currentPassword = cleanCurrent
            )
            _isSaving.value = false
            if (res.isSuccess) {
                refreshLinkedProviders()
                val savedAuthEmail = res.getOrNull()
                val credentialId = savedAuthEmail?.takeIf { !it.endsWith("@vyb.cr", ignoreCase = true) }
                    ?: currentPrivate?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: "@${currentPublic.username}"
                runCatching { preferencesStore.setLastLoginIdentifier(credentialId) }
                _actionMessage.value =
                    "Contraseña actualizada en VYB. Ya puedes entrar con $credentialId o @${currentPublic.username}."
                onSuccess()
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo actualizar la contraseña."
            }
        }
    }

    fun refreshLinkedProviders() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        val providers = userRepository.getLinkedProviderIds().toSet()
        val passwordEmail = userRepository.getEmailPasswordProviderEmail()
            ?.takeIf { !it.endsWith("@vyb.cr", ignoreCase = true) }
        val fallbackEmail = user?.email?.takeIf { it.isNotBlank() && !it.endsWith("@vyb.cr", ignoreCase = true) }
        val email = passwordEmail ?: fallbackEmail
        val phone = UserRepository.formatCrPhone(user?.phoneNumber) ?: user?.phoneNumber
        _accountLinkingState.update {
            it.copy(
                linkedProviders = providers,
                linkedEmail = email,
                linkedPhone = phone
            )
        }
    }

    fun linkEmailPasswordProvider(
        context: Context,
        email: String,
        password: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _accountLinkingState.update { it.copy(isBusy = true) }
            val cleanEmail = AuthCredentialHelper.sanitizeEmail(email)
            val cleanPass = AuthCredentialHelper.sanitizePassword(password)
            val res = userRepository.linkEmailPasswordToCurrentUser(cleanEmail, cleanPass)
            _accountLinkingState.update { it.copy(isBusy = false) }
            if (res.isSuccess) {
                refreshLinkedProviders()
                runCatching { preferencesStore.setLastLoginIdentifier(cleanEmail) }
                _actionMessage.value = "Correo y contraseña vinculados a tu cuenta ($cleanEmail)."
                onSuccess()
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo vincular el correo y la contraseña."
            }
        }
    }

    fun linkGoogleProvider(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val clientId = runCatching { activity.getString(R.string.default_web_client_id) }.getOrNull()
        if (clientId.isNullOrBlank()) {
            _actionMessage.value = "Falta la configuración de Google Sign-In."
            return
        }
        viewModelScope.launch {
            _accountLinkingState.update { it.copy(isBusy = true) }
            try {
                val cm = CredentialManager.create(activity)
                val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val cred = cm.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val res = userRepository.linkGoogleIdTokenToCurrentUser(token)
                    _accountLinkingState.update { it.copy(isBusy = false) }
                    if (res.isSuccess) {
                        refreshLinkedProviders()
                        _actionMessage.value = "Cuenta de Google vinculada correctamente."
                    } else {
                        _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo vincular Google."
                    }
                } else {
                    _accountLinkingState.update { it.copy(isBusy = false) }
                    _actionMessage.value = "No se recibió una credencial válida de Google."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: GetCredentialCancellationException) {
                _accountLinkingState.update { it.copy(isBusy = false) }
            } catch (t: Throwable) {
                if (t is VirtualMachineError) throw t
                _accountLinkingState.update { it.copy(isBusy = false) }
                _actionMessage.value = AuthCredentialHelper.mapFirebaseAuthError(
                    t,
                    "No se pudo vincular tu cuenta de Google."
                )
            }
        }
    }

    fun sendPhoneLinkOtp(activity: Activity, rawDigits: String) {
        val digits = UserRepository.normalizeCrPhone(rawDigits)
        if (digits == null) {
            _actionMessage.value = "Ingresa un número válido de Costa Rica (+506) de 8 dígitos."
            return
        }
        val fullPhone = "+506$digits"
        _accountLinkingState.update { it.copy(isBusy = true) }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                viewModelScope.launch {
                    val res = userRepository.linkPhoneCredentialToCurrentUser(credential)
                    _accountLinkingState.update {
                        it.copy(isBusy = false, pendingPhoneVerificationId = null, pendingPhoneNumber = null)
                    }
                    if (res.isSuccess) {
                        refreshLinkedProviders()
                        _actionMessage.value = "Teléfono $fullPhone vinculado a tu cuenta."
                    } else {
                        _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo vincular el teléfono."
                    }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                _accountLinkingState.update { it.copy(isBusy = false) }
                _actionMessage.value = AuthCredentialHelper.mapFirebaseAuthError(
                    e,
                    "No se pudo enviar el SMS de verificación."
                )
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                phoneLinkResendToken = token
                _accountLinkingState.update {
                    it.copy(
                        isBusy = false,
                        pendingPhoneVerificationId = verificationId,
                        pendingPhoneNumber = fullPhone
                    )
                }
                _actionMessage.value = "Enviamos un código SMS de 6 dígitos al $fullPhone."
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(fullPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        phoneLinkResendToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    fun verifyAndLinkPhoneOtp(rawCode: String, onSuccess: () -> Unit = {}) {
        val verId = _accountLinkingState.value.pendingPhoneVerificationId
        val code = rawCode.filter { it.isDigit() }
        if (verId.isNullOrBlank() || code.length != 6) {
            _actionMessage.value = "Ingresa el código SMS de 6 dígitos."
            return
        }
        viewModelScope.launch {
            _accountLinkingState.update { it.copy(isBusy = true) }
            val credential = PhoneAuthProvider.getCredential(verId, code)
            val res = userRepository.linkPhoneCredentialToCurrentUser(credential)
            _accountLinkingState.update {
                it.copy(isBusy = false)
            }
            if (res.isSuccess) {
                _accountLinkingState.update {
                    it.copy(pendingPhoneVerificationId = null, pendingPhoneNumber = null)
                }
                refreshLinkedProviders()
                _actionMessage.value = "Teléfono vinculado a tu cuenta."
                onSuccess()
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Código incorrecto o expirado."
            }
        }
    }

    fun cancelPhoneLinkFlow() {
        _accountLinkingState.update {
            it.copy(pendingPhoneVerificationId = null, pendingPhoneNumber = null, isBusy = false)
        }
    }

    fun unlinkProvider(providerId: String) {
        viewModelScope.launch {
            _accountLinkingState.update { it.copy(isBusy = true) }
            val res = userRepository.unlinkProviderFromCurrentUser(providerId)
            _accountLinkingState.update { it.copy(isBusy = false) }
            if (res.isSuccess) {
                refreshLinkedProviders()
                _actionMessage.value = "Método de inicio de sesión desvinculado."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo desvincular este método."
            }
        }
    }

    fun submitSafetyReport(
        targetUid: String,
        targetType: com.example.data.model.SafetyReportTargetType,
        reason: com.example.data.model.SafetyReportReason,
        targetId: String? = null,
        targetDisplayName: String? = null,
        details: String? = null,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = userRepository.submitSafetyReport(
                targetUid = targetUid,
                targetType = targetType,
                reason = reason,
                targetId = targetId,
                targetDisplayName = targetDisplayName,
                details = details
            )
            if (res.isSuccess) {
                val msg = "Reporte enviado. Gracias por ayudar a mantener VYB seguro."
                _actionMessage.value = msg
                onResult(true, msg)
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar el reporte."
                _actionMessage.value = err
                onResult(false, err)
            }
        }
    }

    fun reviewSafetyReport(
        report: com.example.data.model.SafetyReportItem,
        nextStatus: com.example.data.model.SafetyReportStatus,
        moderatorNote: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (!_isAdmin.value) {
            onResult(false, "Acceso restringido a administradores.")
            return
        }
        viewModelScope.launch {
            val res = userRepository.updateSafetyReportStatus(
                reportId = report.reportId,
                fromStatus = report.status,
                toStatus = nextStatus,
                moderatorNote = moderatorNote
            )
            if (res.isSuccess) {
                val msg = "Revisión guardada y registrada en la bitácora."
                _actionMessage.value = msg
                onResult(true, msg)
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar la revisión."
                _actionMessage.value = err
                onResult(false, err)
            }
        }
    }

    fun deleteAccountWithPassword(
        context: Context,
        currentPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val cleanPassword = AuthCredentialHelper.sanitizePassword(currentPassword)
        if (cleanPassword.length < AuthCredentialHelper.MIN_PASSWORD_LENGTH) {
            onResult(false, "Ingresa tu contraseña actual para confirmar.")
            return
        }
        val authEmail = userRepository.getEmailPasswordProviderEmail()
            ?: privateProfileState.value?.authEmail
            ?: Firebase.auth.currentUser?.email
        if (authEmail.isNullOrBlank()) {
            onResult(false, "No encontramos un correo con contraseña vinculado. Usa verificación con Google.")
            return
        }
        viewModelScope.launch {
            val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(authEmail, cleanPassword)
            val publicUser = (publicProfileState.value as? UiState.Success)?.data
            val privateUser = privateProfileState.value
            val res = userRepository.deleteCurrentAccount(credential, publicUser, privateUser)
            if (res.isSuccess) {
                clearLocalSessionAfterDeletion(context)
                onResult(true, "Tu cuenta de VYB fue eliminada permanentemente.")
            } else {
                onResult(
                    false,
                    res.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo verificar tu contraseña o eliminar la cuenta."
                )
            }
        }
    }

    fun deleteAccountWithGoogle(
        activity: Activity,
        onResult: (Boolean, String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) return
        val clientId = try {
            activity.getString(com.example.R.string.default_web_client_id)
        } catch (_: Exception) {
            onResult(false, "Falta la configuración de Google Sign-In en el proyecto.")
            return
        }
        viewModelScope.launch {
            try {
                val credentialManager = CredentialManager.create(activity)
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val googleCred = GoogleAuthProvider.getCredential(token, null)
                    val publicUser = (publicProfileState.value as? UiState.Success)?.data
                    val privateUser = privateProfileState.value
                    val res = userRepository.deleteCurrentAccount(googleCred, publicUser, privateUser)
                    if (res.isSuccess) {
                        clearLocalSessionAfterDeletion(activity.applicationContext)
                        onResult(true, "Tu cuenta de VYB fue eliminada permanentemente.")
                    } else {
                        onResult(
                            false,
                            res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar tu cuenta."
                        )
                    }
                } else {
                    onResult(false, "No se recibió una credencial válida de Google.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                onResult(false, "Confirmación con Google cancelada.")
            } catch (t: Throwable) {
                onResult(
                    false,
                    AuthCredentialHelper.mapFirebaseAuthError(t, "No se pudo confirmar con Google.")
                )
            }
        }
    }

    private suspend fun clearLocalSessionAfterDeletion(context: Context) {
        runCatching { preferencesStore.setLastLoginIdentifier("") }
        runCatching { com.example.core.VybInstantAlertsService.stop(context) }
        runCatching {
            CredentialManager.create(context)
                .clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
        }
        runCatching { Firebase.auth.signOut() }
    }
}

