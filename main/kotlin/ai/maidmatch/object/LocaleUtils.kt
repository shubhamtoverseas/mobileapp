package ai.maidmatch.`object`

import android.content.Context
import android.util.Log
import com.lokalise.sdk.Lokalise
import java.util.Locale

/**
 * Single source of truth for mapping the stored app language code
 * (Constants.*_CODE values persisted under PREFERENCE_KEY_USER_LANGUAGE_CODE)
 * to the locale identifiers used for resources and Lokalise OTA.
 *
 * Indonesian note: the Lokalise project keys Indonesian under the MODERN ISO 639 code
 * "id" (see the project's language settings). Lokalise resolves OTA strings two ways —
 * via the locale passed to Lokalise.setLocale(), and via the framework Configuration
 * locale that its view-inflater reads — so BOTH must say "id" or OTA only applies on
 * some screens. Android 16 (targetSdk 36) canonicalises the Configuration locale to the
 * modern tag "id-ID"; an app that still requested the legacy "in" for setLocale() would
 * miss the "id" bundle and fall back to bundled strings on those paths (the "partially
 * translated" symptom). We therefore request "id" everywhere for Lokalise.
 *
 * The bundled offline fallback (values-in / values-id, kept in sync) still resolves
 * regardless of which folder the framework picks for the locale.
 *
 * NOTE: this "id" is the LOKALISE/resource code only. The MaidMatch server API still
 * expects the legacy "in" (Constants.INDONESIAN_BACKEND_CODE, see Utils header builder).
 */
object LocaleUtils {

    /** Maps a stored app language code to the matching [Locale]. */
    // Locale(String[,String]) ctor is deprecated in favour of Locale.of(), which needs API 36 —
    // keep the ctor for back-compat with the app's minSdk.
    @Suppress("DEPRECATION")
    fun localeForCode(code: String): Locale = when (code) {
        Constants.TRADITIONAL_CHINESE_CODE -> Locale("zh", "HK")
        Constants.SIMPLIFIED_CHINESE_CODE -> Locale("zh", "CN")
        // Modern "id" matches the Lokalise project's Indonesian code and the tag the
        // framework Configuration uses on Android 16; see the class doc above.
        Constants.INDONESIAN_API_CODE -> Locale("id", "ID")
        else -> Locale("en")
    }

    /** Points Lokalise OTA at the translations matching the stored app language code. */
    fun setLokaliseLocale(code: String, context: Context) {
        // TEMP diagnostic for Indonesian OTA on Android 15: shows the stored code, the locale
        // we hand Lokalise, and how Java tags the resolved locale (toLanguageTag converts the
        // legacy "in" to the modern "id"). Compare this against the Lokalise OTA logs.
        val resolved = localeForCode(code)
        Log.d(
            "LokaliseDiag",
            "storedCode=$code -> locale=$resolved tag=${resolved.toLanguageTag()} " +
                "default=${Locale.getDefault()} defaultTag=${Locale.getDefault().toLanguageTag()} " +
                "sdk=${android.os.Build.VERSION.SDK_INT}"
        )
        when (code) {
            Constants.TRADITIONAL_CHINESE_CODE -> Lokalise.setLocale("zh", "HK", "", context)
            Constants.SIMPLIFIED_CHINESE_CODE -> Lokalise.setLocale("zh", "CN", "", context)
            // The Lokalise project keys Indonesian under the modern "id" (INDONESIAN_API_CODE),
            // so request "id" here. This matches both the framework Configuration locale set in
            // localeForCode and the canonical "id-ID" tag Android 16 reports, so OTA resolves on
            // every screen instead of partially. (Do NOT use INDONESIAN_BACKEND_CODE "in" here —
            // that legacy code is only for the MaidMatch server API header.)
            Constants.INDONESIAN_API_CODE -> Lokalise.setLocale(Constants.INDONESIAN_API_CODE, "ID", "", context)
            else -> Lokalise.setLocale("en", "", "", context)
        }
    }
}
