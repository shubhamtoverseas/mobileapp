package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationListModel(@SerialName("current_page") val currentPage: Int = 0,
                                 @SerialName("limit") val limit: Int = 0,
                                 @SerialName("total") val total: Int = 0,
                                 @SerialName("data") val data: List<NotificationListResponse> = emptyList(),
                                 @SerialName("success") val success: Boolean = false // ✅ default value
 )
