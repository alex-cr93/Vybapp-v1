package com.example.data.model

import com.example.core.CountryDialCode
import com.example.core.CountryPhoneHelper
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
    val phoneCountry: CountryDialCode = CountryPhoneHelper.DEFAULT_COUNTRY,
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

    val normalizedPhoneE164: String?
        get() = CountryPhoneHelper.buildE164(phoneCountry, phoneDigits)

    /**
     * Returns 8 local digits for Costa Rica (+506) for SINPE/backward compatibility,
     * or the full E.164 string (e.g. +525512345678) for international countries.
     */
    val normalizedPhone: String?
        get() = if (phoneCountry.iso == "CR") {
            UserRepository.normalizeCrPhone(phoneDigits)
        } else {
            normalizedPhoneE164
        }

    val formattedPhonePreview: String?
        get() = CountryPhoneHelper.formatForDisplay(normalizedPhoneE164)

    val isIdentityValid: Boolean
        get() = displayName.trim().isNotEmpty() &&
            cleanUsername.length in 3..30 &&
            usernameAvailability != UsernameAvailability.TAKEN &&
            usernameAvailability != UsernameAvailability.INVALID

    val isPhoneValid: Boolean
        get() = phoneDigits.isBlank() || normalizedPhoneE164 != null

    val isFormValid: Boolean
        get() = isIdentityValid && isPhoneValid && usernameAvailability != UsernameAvailability.CHECKING
}
