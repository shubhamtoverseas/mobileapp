package ai.maidmatch.`object`

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

val Context.dataStore by preferencesDataStore(name = "user_prefs")
object DataStoreUtils {
    private val USER_TOKEN_KEY = stringPreferencesKey(Constants.PREFERENCE_KEY_USER_TOKEN)
    private val IS_LOGGED_IN = booleanPreferencesKey(Constants.PREFERENCE_KEY_IS_LOGGED_IN)
    private val USER_ID = intPreferencesKey(Constants.PREFERENCE_KEY_USER_ID)
    private val USER_TOKEN = stringPreferencesKey(Constants.PREFERENCE_KEY_USER_TOKEN)
    private val USER_DATA = stringPreferencesKey(Constants.PREFERENCE_KEY_USER_DATA)
    private val USER_EMAIL = stringPreferencesKey(Constants.PREFERENCE_KEY_USER_EMAIL)
    private val USER_NAME = stringPreferencesKey(Constants.PREFERENCE_KEY_USER_NAME)
    private val USER_SUR_NAME= stringPreferencesKey(Constants.PREFERENCE_KEY_SUR_NAME)
    private val USER_MOBILE = stringPreferencesKey(Constants.PREFERENCE_KEY_USER_MOBILE)
    private val NATIONALITY = intPreferencesKey(Constants.PREFERENCE_KEY_NATIONALITY)
    private val STATUS_VALUE = intPreferencesKey(Constants.PREFERENCE_KEY_PROFILE_STATUS)
    private val PROFILE_STATUS = booleanPreferencesKey(Constants.PREFERENCE_PROFILE_STATUS)
    private val SET_ORIGIN = booleanPreferencesKey(Constants.KEY_HAS_SET_ORIGIN)
    private val ORIGINAL_LOCAL = booleanPreferencesKey(Constants.KEY_ORIGINAL_LOCAL)
    private val CURRENT_LOCAL = booleanPreferencesKey(Constants.KEY_CURRENT_LOCAL)
    private val HAS_SHOWN_GO_HOLIDAY = booleanPreferencesKey(Constants.KEY_HAS_SHOWN_GO_HOLIDAY)
    private val HAS_SHOWN_WELCOME_BACK_LOCAL = booleanPreferencesKey(Constants.KEY_HAS_SHOWN_WELCOME_BACK_LOCAL)
    private val HAS_SHOWN_WELCOME_BACK_OVERSEAS = booleanPreferencesKey(Constants.KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS)
    private val HAS_SHOWN_WORKER_POPUP = stringPreferencesKey(Constants.PREFERENCE_WORKER_POPUP_SHOWN)

    // Cached location/country resolved by LocationHolidayController. Must be cleared on logout —
    // otherwise a stale (or overseas) country from a previous session triggers holiday mode on the
    // next login (e.g. a tester who exercised the overseas flow then logs in from HK).
    private val GPS_COUNTRY_CODE = stringPreferencesKey(Constants.GPS_COUNTRY_CODE)
    private val GPS_COUNTRY_ISD_CODE = stringPreferencesKey(Constants.GPS_COUNTRY_ISD_CODE)
    private val LAST_COUNTRY = stringPreferencesKey("LAST_COUNTRY")
    private val ACTUAL_COUNTRY = stringPreferencesKey("ACTUAL_COUNTRY")
    private val LAST_REDIRECTED_COUNTRY = stringPreferencesKey("KEY_LAST_REDIRECTED_COUNTRY")

    fun clearUserSession(context: Context) {
         runBlocking {
             context.dataStore.edit { prefs ->
                 prefs[IS_LOGGED_IN] = false
                 prefs[USER_ID] = 0
                 prefs[USER_TOKEN] = ""
                 prefs[USER_DATA] = ""
                 prefs[USER_EMAIL] = ""
                 prefs[USER_NAME] = ""
                 prefs[USER_SUR_NAME] = ""
                 prefs[USER_MOBILE] = ""
                 prefs[USER_NAME] = ""
                 prefs[NATIONALITY] = 0
                 prefs[STATUS_VALUE] = -1
                 prefs[PROFILE_STATUS] = false
                 prefs[SET_ORIGIN] = false
                 prefs[ORIGINAL_LOCAL] = false
                 prefs[CURRENT_LOCAL] = false
                 prefs[HAS_SHOWN_GO_HOLIDAY] = false
                 prefs[HAS_SHOWN_WELCOME_BACK_LOCAL] = false
                 prefs[HAS_SHOWN_WELCOME_BACK_OVERSEAS] = false
                 prefs[HAS_SHOWN_WORKER_POPUP] = ""
                 // Drop cached location so the next login decides holiday mode from a fresh fix,
                 // not a leftover country from this session.
                 prefs[GPS_COUNTRY_CODE] = ""
                 prefs[GPS_COUNTRY_ISD_CODE] = ""
                 prefs[LAST_COUNTRY] = ""
                 prefs[ACTUAL_COUNTRY] = ""
                 prefs[LAST_REDIRECTED_COUNTRY] = ""
             }
         }
    }

    fun getToken(context: Context): String {
        return runBlocking {
            val prefs = context.dataStore.data.first()
            CryptoManager.decrypt(prefs[USER_TOKEN_KEY] ?: "")
        }
    }

    fun putStringDataInPreferences(key: String, value: String?, context: Context) {
        val prefKey = stringPreferencesKey(key)
        // Credentials / PII are encrypted at rest (see CryptoManager.SECURE_KEYS).
        val storedValue = CryptoManager.encryptIfSecure(key, value)
        runBlocking {
            context.dataStore.edit { prefs ->
                if (storedValue == null) {
                    prefs.remove(prefKey)
                } else {
                    prefs[prefKey] = storedValue
                }
            }
        }
    }
    fun getStringDataFromPreferences(key: String, context: Context): String {
        val prefKey = stringPreferencesKey(key)
        return runBlocking {
            val prefs = context.dataStore.data.first()
            CryptoManager.decryptIfSecure(key, prefs[prefKey] ?: "")
        }
    }
    @JvmStatic
    fun putBooleanDataInPreferences(key: String, value: Boolean?, context: Context) {
        val prefKey = booleanPreferencesKey(key)
        runBlocking {
            context.dataStore.edit { prefs ->
                if (value == null) {
                    prefs.remove(prefKey)
                } else {
                    prefs[prefKey] = value
                }
            }
        }
    }

    @JvmStatic
    fun getBooleanDataFromPreferences(key: String, context: Context): Boolean {
        val prefKey = booleanPreferencesKey(key)
        return runBlocking {
            val prefs = context.dataStore.data.first()
            prefs[prefKey] == true
        }
    }
    @JvmStatic
    fun putIntDataInPreferences(key: String, value: Int?, context: Context) {
        val prefKey = intPreferencesKey(key)
        runBlocking {
            context.dataStore.edit { prefs ->
                if (value == null) {
                    prefs.remove(prefKey)
                } else {
                    prefs[prefKey] = value
                }
            }
        }
    }

    @JvmStatic
    fun getIntDataFromPreferences(key: String, context: Context): Int {
        val prefKey = intPreferencesKey(key)
        return runBlocking {
            val prefs = context.dataStore.data.first()
            prefs[prefKey] ?: -1
        }
    }
    @JvmStatic
    fun putLongDataInPreferences(key: String, value: Long?, context: Context) {
        val prefKey = longPreferencesKey(key)
        runBlocking {
            context.dataStore.edit { prefs ->
                if (value == null) {
                    prefs.remove(prefKey)
                } else {
                    prefs[prefKey] = value
                }
            }
        }
    }
    @JvmStatic
    fun getLongDataFromPreferences(key: String, context: Context): Long {
        val prefKey = longPreferencesKey(key)
        return runBlocking {
            val prefs = context.dataStore.data.first()
            prefs[prefKey] ?: -1L
        }
    }

}
