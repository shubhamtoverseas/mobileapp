package ai.maidmatch.data.local

import ai.maidmatch.`object`.JsonUtil
import android.content.Context
import kotlinx.serialization.KSerializer

/**
 * Generic offline cache for any @Serializable API response (AN-15). Backs the cache-then-network
 * list screens via [ai.maidmatch.viewmodel.BaseViewModel.apiCallCached].
 *
 * Stores each payload as JSON in the shared [ApiCacheEntity] table keyed by a caller-chosen string
 * (e.g. "notifications", "interviews_worker:<type>:<status>"). Encoding/decoding go through
 * [JsonUtil.instance] — the same Json config Retrofit uses — so a value round-trips identically.
 */
class ResponseCache private constructor(private val dao: ApiCacheDao) {

    suspend fun <T> read(key: String, serializer: KSerializer<T>): T? {
        val json = dao.get(key)?.payloadJson ?: return null
        return runCatching { JsonUtil.instance.decodeFromString(serializer, json) }.getOrNull()
    }

    suspend fun <T> write(key: String, serializer: KSerializer<T>, value: T) {
        val json = runCatching { JsonUtil.instance.encodeToString(serializer, value) }.getOrNull() ?: return
        dao.upsert(ApiCacheEntity(key, json, System.currentTimeMillis()))
    }

    companion object {
        @Volatile
        private var instance: ResponseCache? = null

        fun getInstance(context: Context): ResponseCache =
            instance ?: synchronized(this) {
                instance ?: ResponseCache(
                    AppDatabase.getInstance(context).apiCacheDao()
                ).also { instance = it }
            }
    }
}
