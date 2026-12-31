package com.example.core

import androidx.compose.runtime.Immutable

@Immutable
data class CountryDialCode(
    val iso: String,
    val name: String,
    val dialCode: String,
    val flag: String,
    val minLocalDigits: Int,
    val maxLocalDigits: Int,
    val placeholder: String
) {
    val dialDigits: String get() = dialCode.filter { it.isDigit() }
}

/**
 * International E.164 phone helper with Costa Rica (+506) as default while keeping
 * full backward compatibility with SINPE Móvil and Costa Rican 8-digit numbers.
 */
object CountryPhoneHelper {

    val DEFAULT_COUNTRY = CountryDialCode(
        iso = "CR",
        name = "Costa Rica",
        dialCode = "+506",
        flag = "🇨🇷",
        minLocalDigits = 8,
        maxLocalDigits = 8,
        placeholder = "8888-8888"
    )

    val COUNTRIES: List<CountryDialCode> = listOf(
        DEFAULT_COUNTRY,
        CountryDialCode("US", "Estados Unidos / Canadá", "+1", "🇺🇸", 10, 10, "415 555 0199"),
        CountryDialCode("MX", "México", "+52", "🇲🇽", 10, 10, "55 1234 5678"),
        CountryDialCode("PA", "Panamá", "+507", "🇵🇦", 7, 8, "6123-4567"),
        CountryDialCode("NI", "Nicaragua", "+505", "🇳🇮", 8, 8, "8123-4567"),
        CountryDialCode("GT", "Guatemala", "+502", "🇬🇹", 8, 8, "5123-4567"),
        CountryDialCode("HN", "Honduras", "+504", "🇭🇳", 8, 8, "9123-4567"),
        CountryDialCode("SV", "El Salvador", "+503", "🇸🇻", 8, 8, "7123-4567"),
        CountryDialCode("CO", "Colombia", "+57", "🇨🇴", 10, 10, "300 123 4567"),
        CountryDialCode("ES", "España", "+34", "🇪🇸", 9, 9, "612 345 678"),
        CountryDialCode("AR", "Argentina", "+54", "🇦🇷", 10, 11, "11 2345 6789"),
        CountryDialCode("CL", "Chile", "+56", "🇨🇱", 9, 9, "9 1234 5678"),
        CountryDialCode("PE", "Perú", "+51", "🇵🇪", 9, 9, "912 345 678"),
        CountryDialCode("EC", "Ecuador", "+593", "🇪🇨", 9, 9, "99 123 4567"),
        CountryDialCode("VE", "Venezuela", "+58", "🇻🇪", 10, 10, "412 123 4567"),
        CountryDialCode("BR", "Brasil", "+55", "🇧🇷", 10, 11, "11 91234 5678"),
        CountryDialCode("UY", "Uruguay", "+598", "🇺🇾", 8, 9, "91 234 567"),
        CountryDialCode("PY", "Paraguay", "+595", "🇵🇾", 9, 9, "981 123 456"),
        CountryDialCode("BO", "Bolivia", "+591", "🇧🇴", 8, 8, "7123 4567"),
        CountryDialCode("GB", "Reino Unido", "+44", "🇬🇧", 10, 10, "7700 900123"),
        CountryDialCode("DE", "Alemania", "+49", "🇩🇪", 10, 11, "151 2345 6789"),
        CountryDialCode("FR", "Francia", "+33", "🇫🇷", 9, 9, "6 12 34 56 78"),
        CountryDialCode("IT", "Italia", "+39", "🇮🇹", 9, 10, "312 345 6789")
    )

    private val COUNTRIES_BY_LONGEST_DIAL = COUNTRIES.sortedByDescending { it.dialDigits.length }

    fun findByIso(iso: String?): CountryDialCode {
        val clean = iso?.trim()?.uppercase().orEmpty()
        return COUNTRIES.firstOrNull { it.iso == clean } ?: DEFAULT_COUNTRY
    }

    fun findByDialCode(dialCode: String?): CountryDialCode {
        val cleanDigits = dialCode.orEmpty().filter { it.isDigit() }
        return COUNTRIES.firstOrNull { it.dialDigits == cleanDigits } ?: DEFAULT_COUNTRY
    }

    /**
     * Builds an ITU-T E.164 phone number (`+<dialDigits><localDigits>`) if the local number
     * satisfies the selected country's digit bounds and overall 7..15 E.164 digit range.
     */
    fun buildE164(country: CountryDialCode, localDigitsRaw: String): String? {
        val local = localDigitsRaw.filter { it.isDigit() }
        if (local.length !in country.minLocalDigits..country.maxLocalDigits) return null
        val combined = "${country.dialDigits}$local"
        if (combined.length !in 7..15) return null
        return "+$combined"
    }

    /**
     * Parses a raw phone string (e.g. `+506 8888-7777`, `+525512345678`, `88887777`) into the
     * matching [CountryDialCode] and local digit string.
     */
    fun parseToCountryAndLocal(raw: String?): Pair<CountryDialCode, String> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return DEFAULT_COUNTRY to ""
        var digits = trimmed.filter { it.isDigit() }
        if (digits.startsWith("00") && digits.length > 9) {
            digits = digits.substring(2)
        }
        val explicitInternational = trimmed.startsWith("+") || trimmed.startsWith("00")
        if (!explicitInternational && digits.length == 8) {
            return DEFAULT_COUNTRY to digits
        }
        for (country in COUNTRIES_BY_LONGEST_DIAL) {
            val codeDigits = country.dialDigits
            if (digits.startsWith(codeDigits)) {
                val local = digits.removePrefix(codeDigits)
                if (local.length in country.minLocalDigits..country.maxLocalDigits ||
                    (explicitInternational && local.isNotEmpty() && local.length <= country.maxLocalDigits)
                ) {
                    return country to local
                }
            }
        }
        if (digits.length == 8) {
            return DEFAULT_COUNTRY to digits
        }
        return DEFAULT_COUNTRY to digits.take(DEFAULT_COUNTRY.maxLocalDigits)
    }

    /**
     * Normalizes any valid Costa Rican or international phone into E.164 (`+<7..15 digits>`).
     * Returns null if invalid.
     */
    fun normalizeToE164(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        var digits = trimmed.filter { it.isDigit() }
        if (digits.startsWith("00") && digits.length > 9) {
            digits = digits.substring(2)
        }
        // 8 local digits without explicit country prefix -> Costa Rica (+506)
        if (!trimmed.startsWith("+") && !trimmed.startsWith("00") && digits.length == 8) {
            return "+506$digits"
        }
        // 11 digits starting with 506 -> Costa Rica (+506)
        if (digits.length == 11 && digits.startsWith("506")) {
            return "+$digits"
        }
        // Explicit international or full dial-code E.164 (7..15 digits total)
        if ((trimmed.startsWith("+") || trimmed.startsWith("00") || digits.length >= 10) &&
            digits.length in 7..15
        ) {
            // If it matches a known country, verify local length fits its range
            for (country in COUNTRIES_BY_LONGEST_DIAL) {
                if (digits.startsWith(country.dialDigits)) {
                    val local = digits.removePrefix(country.dialDigits)
                    if (local.length in country.minLocalDigits..country.maxLocalDigits) {
                        return "+$digits"
                    }
                    // If user typed +506 with wrong digit count (e.g. 5 digits), reject
                    if (country.iso == "CR" && local.length != 8) return null
                }
            }
            return "+$digits"
        }
        return null
    }

    /**
     * Returns the canonical lookup key used in `directory_lookup/phone_<key>` and
     * `auth_aliases` (`phone:<key>`):
     * - Costa Rica (`+506`): 8 local digits (preserves 100% backward compatibility)
     * - Other countries: full E.164 digits without `+` (7..15 digits)
     */
    fun toCanonicalLookupKey(raw: String?): String? {
        val e164 = normalizeToE164(raw) ?: return null
        val digits = e164.removePrefix("+")
        return if (digits.length == 11 && digits.startsWith("506")) {
            digits.substring(3)
        } else {
            digits
        }
    }

    /**
     * Formats any valid phone for storage and display (<= 20 chars for Firestore compatibility):
     * - Costa Rica: `+506 8888-8888`
     * - International: `+<dialCode> <localDigits>` (or compact E.164 if needed)
     */
    fun formatForDisplay(raw: String?): String? {
        val e164 = normalizeToE164(raw) ?: return null
        val digits = e164.removePrefix("+")
        if (digits.length == 11 && digits.startsWith("506")) {
            val local = digits.substring(3)
            return "+506 ${local.substring(0, 4)}-${local.substring(4, 8)}"
        }
        val (country, local) = parseToCountryAndLocal(e164)
        val spaced = if (local.isNotEmpty() && e164.startsWith(country.dialCode)) {
            "${country.dialCode} $local"
        } else {
            e164
        }
        return if (spaced.length <= 20) spaced else e164.take(20)
    }

    fun isCostaRicaPhone(raw: String?): Boolean {
        val e164 = normalizeToE164(raw) ?: return false
        return e164.startsWith("+506") && e164.length == 12
    }
}
