package ai.maidmatch.models


import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MessageListModel(
   @SerialName("current_page") val currentPage: Int = 0,
   @SerialName("limit") val limit: Int = 0,
   @SerialName("LastEvaluatedKey") val lastEvaluatedKey: LastEvaluatedKey? = null,
   @SerialName("data") val data: List<ConversationListResponse> = emptyList(),
   @SerialName("success") val success: Boolean = false // ✅ default value
)
@Serializable
data class LastEvaluatedKey(
   @SerialName("id") val id: Int,
   @SerialName("group_id") val groupId: Int,
   @SerialName("created_at") val createdAt: String
)


