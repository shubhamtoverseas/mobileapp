package ai.maidmatch.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Generic key→JSON cache row backing the offline support added for AN-15.
 *
 * Rather than a typed table per screen, each cached API payload is stored as its JSON string keyed
 * by a stable [cacheKey] (e.g. "worker_profile:<userId>"). New screens reuse this table by picking
 * a key — no schema migration needed. [updatedAt] is kept for future staleness/TTL policies.
 */
@Entity(tableName = "api_cache")
data class ApiCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val updatedAt: Long,
)
