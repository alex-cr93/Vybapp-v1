package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PreferencesStore
import com.example.data.model.RegistrationUiModel
import com.example.data.model.SinpeVisibility
import com.example.data.model.UsernameAvailability
import com.example.data.model.VybConstants
import com.example.data.repository.UserRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegistrationViewModel(
    private val userRepository: UserRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistrationUiModel())
    val uiState: StateFlow<RegistrationUiModel> = _uiState.asStateFlow()

    private var seeded = false
    private var availabilityJob: Job? = null

    fun seedInitialAccount(
        displayName: String,
        email: String?,
        phone: String?,
        avatarUrl: String?,
        hasExistingPasswordProvider: Boolean = userRepository.hasEmailPasswordProvider()
    ) {
        if (seeded) return
        seeded = true
        val fallbackName = displayName.trim().ifBlank {
            email?.substringBefore("@")?.replace('.', ' ')?.replace('_', ' ')?.trim().orEmpty()
        }
        val suggestedUsername = UserRepository.normalizeUsername(fallbackName).take(18)
        val (parsedCountry, localDigits) = com.example.core.CountryPhoneHelper.parseToCountryAndLocal(phone)
        _uiState.update {
            it.copy(
                displayName = fallbackName.take(60),
                username = suggestedUsername,
                phoneCountry = parsedCountry,
                phoneDigits = localDigits,
                email = email?.trim()?.lowercase()?.takeIf { e -> e.isNotBlank() },
                avatarUrl = avatarUrl,
                quickStatus = VybConstants.QUICK_STATUSES.first(),
                hasExistingPasswordProvider = hasExistingPasswordProvider
            )
        }
        if (suggestedUsername.length >= 3) {
            scheduleUsernameCheck(suggestedUsername)
        }
    }

    fun updateDisplayName(raw: String) {
        _uiState.update { it.copy(displayName = raw.take(60), errorMessage = null) }
    }

    fun updateUsername(raw: String) {
        val clean = UserRepository.normalizeUsername(raw).take(30)
        val immediateStatus = when {
            clean.isEmpty() -> UsernameAvailability.IDLE
            clean.length < 3 -> UsernameAvailability.INVALID
            else -> UsernameAvailability.CHECKING
        }
        _uiState.update {
            it.copy(
                username = clean,
                usernameAvailability = immediateStatus,
                errorMessage = null
            )
        }
        if (clean.length >= 3) {
            scheduleUsernameCheck(clean)
        } else {
            availabilityJob?.cancel()
        }
    }

    private fun scheduleUsernameCheck(cleanUsername: String) {
        availabilityJob?.cancel()
        availabilityJob = viewModelScope.launch {
            delay(320L)
            val available = userRepository.checkUsernameAvailable(cleanUsername, currentUserId)
            _uiState.update { state ->
                if (state.username == cleanUsername) {
                    state.copy(
                        usernameAvailability = if (available) {
                            UsernameAvailability.AVAILABLE
                        } else {
                            UsernameAvailability.TAKEN
                        }
                    )
                } else {
                    state
                }
            }
        }
    }

    fun updatePhoneCountry(country: com.example.core.CountryDialCode) {
        _uiState.update { state ->
            state.copy(
                phoneCountry = country,
                phoneDigits = state.phoneDigits.filter { it.isDigit() }.take(country.maxLocalDigits),
                errorMessage = null
            )
        }
    }

    fun updatePhoneDigits(raw: String) {
        val maxLen = _uiState.value.phoneCountry.maxLocalDigits
        val digits = raw.filter { it.isDigit() }.take(maxLen)
        _uiState.update { it.copy(phoneDigits = digits, errorMessage = null) }
    }

    fun submitRegistration(context: Context, isVerified: Boolean) {
        val state = _uiState.value
        if (!state.isIdentityValid) {
            _uiState.update {
                it.copy(
                    errorMessage = when {
                        state.displayName.trim().isEmpty() -> "Ingresa tu nombre visible."
                        state.cleanUsername.length < 3 -> "El @usuario debe tener al menos 3 caracteres."
                        state.usernameAvailability == UsernameAvailability.TAKEN -> "Ese @usuario ya está en uso."
                        else -> "Revisa tu nombre y @usuario antes de continuar."
                    }
                )
            }
            return
        }
        if (!state.isPhoneValid) {
            val country = state.phoneCountry
            _uiState.update {
                it.copy(
                    errorMessage = "Ingresa un número válido para ${country.name} (${country.dialCode})."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val hasPasswordAuth = state.hasExistingPasswordProvider || userRepository.hasEmailPasswordProvider()
            val authEmail = if (hasPasswordAuth) {
                userRepository.getEmailPasswordProviderEmail()
                    ?: state.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            } else {
                state.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            }

            val savedLoginId = state.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                ?: "@${state.cleanUsername}"
            runCatching {
                PreferencesStore(context.applicationContext).setLastLoginIdentifier(savedLoginId)
            }

            val result = userRepository.saveFullProfile(
                displayName = state.displayName,
                rawUsername = state.cleanUsername,
                sinpeBank = "",
                rawPhone = state.normalizedPhoneE164,
                email = state.email,
                quickStatus = state.quickStatus,
                locationLabel = null,
                bio = null,
                avatarUrl = state.avatarUrl,
                isVerified = isVerified,
                hasPasswordAuth = hasPasswordAuth,
                authEmail = authEmail,
                sinpeVisibility = SinpeVisibility.CONTACTS_ONLY.key
            )
            if (result.isSuccess) {
                runCatching { userRepository.syncLinkedProvidersToFirestore() }
                _uiState.update { it.copy(isSaving = false) }
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo completar tu registro en la nube."
                    )
                }
            }
        }
    }
}
