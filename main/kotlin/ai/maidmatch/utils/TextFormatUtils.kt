package ai.maidmatch.utils

import com.google.i18n.phonenumbers.PhoneNumberUtil

/**
 * Pure text/phone formatting helpers extracted from [ai.maidmatch.base.BaseActivity] (AN-27
 * god-class reduction). BaseActivity keeps thin delegating methods so callers are unaffected; the
 * logic lives here where it's focused and unit-testable.
 */
object TextFormatUtils {

    /** Title-cases each space-separated word (e.g. "john doe" -> "John Doe"). */
    fun capitalizeWords(input: String): String =
        input.split(" ").joinToString(" ") { word ->
            word.lowercase().replaceFirstChar {
                if (it.isLowerCase()) it.titlecase() else it.toString()
            }
        }

    /** ISD dialing code (e.g. "+852") for an ISO region code, or null if it can't be resolved. */
    fun getISDCodeFromCountryCode(countryCode: String): String? =
        try {
            "+${PhoneNumberUtil.getInstance().getCountryCodeForRegion(countryCode)}"
        } catch (_: Exception) {
            null
        }
}
