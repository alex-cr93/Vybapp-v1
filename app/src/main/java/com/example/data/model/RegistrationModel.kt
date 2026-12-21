package com.example.data.model

import com.example.data.repository.UserRepository

enum class UsernameAvailability {
    IDLE,
    CHECKING,
    AVAILABLE,
    TAKEN,
    INVALID
}

data class RegistrationUiModel(
    val displayName: String = "",
    val username: String = "",
    val usernameAvailability: UsernameAvailability = UsernameAvailability.IDLE,
    val phoneDigits: String = "",
    val email: String? = null,
    val quickStatus: String = VybConstants.QUICK_STATUSES.first(),
    val avatarUrl: String? = null,
    val hasExistingPasswordProvider: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val cleanUsername: String
        get() = UserRepository.normalizeUsername(username)

    val normalizedPhone: String?
        get() = UserRepository.normalizeCrPhone(phoneDigits)

    val isIdentityValid: Boolean
        get() = displayName.trim().isNotEmpty() &&
            cleanUsername.length in 3..30 &&
            usernameAvailability != UsernameAvailability.TAKEN &&
            usernameAvailability != UsernameAvailability.INVALID

    val isPhoneValid: Boolean
        get() = phoneDigits.isBlank() || normalizedPhone != null

    val isFormValid: Boolean
        get() = isIdentityValid && isPhoneValid && usernameAvailability != UsernameAvailability.CHECKING
}
