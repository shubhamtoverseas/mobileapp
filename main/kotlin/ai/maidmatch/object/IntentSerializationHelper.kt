package ai.maidmatch.`object`

import ai.maidmatch.BuildConfig
import android.content.Intent
import android.util.Log


object IntentSerializationHelper {
    const val TAG = "IntentSerializationHelper"
    /**
     * Serialize and put object into Intent extras.
     */
    inline fun <reified T> Intent.withSerialized(key: String, value: T): Intent {
        return try {
            val jsonString = JsonUtil.instance.encodeToString(value)
            if (BuildConfig.DEBUG) Log.d(TAG, "Serialized $key: $jsonString")
            putExtra(key, jsonString)
        } catch (e: Exception) {
            Log.e(TAG, "Serialization failed for key=$key", e)
            this
        }
    }
    /**
     * Deserialize object from Intent extras.
     */
    inline fun <reified T> Intent.serializedExtra(key: String): T? {
        val jsonString = getStringExtra(key)
        if (jsonString.isNullOrBlank() || jsonString == "null") return null
        return try {
            JsonUtil.instance.decodeFromString<T>(jsonString)
        } catch (e: Exception) {
            Log.e(TAG, "Deserialization failed for key=$key", e)
            null
        }
    }
}
