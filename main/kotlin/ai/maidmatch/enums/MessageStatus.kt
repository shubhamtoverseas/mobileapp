package ai.maidmatch.enums

import ai.maidmatch.`object`.MessageStatusSerializer
import kotlinx.serialization.Serializable

@Serializable(with = MessageStatusSerializer::class)
enum class MessageStatus {
    SENDING,
    SENT,
    READ
}

