package ai.maidmatch.data.local

import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.models.WorkerProfileResponse
import android.content.Context

/**
 * Offline cache for the worker profile (AN-15 pilot).
 *
 * Stores the [WorkerProfileResponse] as JSON in the generic [ApiCacheEntity] table, keyed per user
 * so a profile cached for one account is never shown to another. Encoding/decoding go through
 * [JsonUtil.instance] — the exact same Json config Retrofit uses for this type — so a value that
 * round-trips over the wire round-trips through the cache.
 */
class ProfileCacheStore private constructor(private val dao: ApiCacheDao) {

    suspend fun read(userId: Int): WorkerProfileResponse? {
        val json = dao.get(key(userId))?.payloadJson ?: return null
        return runCatching {
            JsonUtil.instance.decodeFromString(WorkerProfileResponse.serializer(), json)
        }.getOrNull()
    }

    suspend fun write(userId: Int, profile: WorkerProfileResponse) {
        val json = runCatching {
            JsonUtil.instance.encodeToString(WorkerProfileResponse.serializer(), profile)
        }.getOrNull() ?: return
        dao.upsert(ApiCacheEntity(key(userId), json, System.currentTimeMillis()))
    }

    private fun key(userId: Int) = "worker_profile:$userId"

    companion object {
        @Volatile
        private var instance: ProfileCacheStore? = null

        fun getInstance(context: Context): ProfileCacheStore =
            instance ?: synchronized(this) {
                instance ?: ProfileCacheStore(
                    AppDatabase.getInstance(context).apiCacheDao()
                ).also { instance = it }
            }
    }
}
