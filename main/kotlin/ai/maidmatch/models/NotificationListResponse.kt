package ai.maidmatch.models

import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class NotificationListResponse : BaseModel() {

    @SerialName("message")
    val message: String? = null

    @SerialName("title")
    val title: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("type")
    val type: String? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("json_data")
    val jsonData: String? = null

    @SerialName("rel_id")
    val relativeId: Int? = null

    @SerialName("is_read")
    var isRead: Int? = null

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is NotificationListResponse && other.id == id

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is NotificationListResponse && other.id == id && other.isRead == isRead &&
            other.message == message && other.title == title && other.createdAt == createdAt

    fun showDate(context: Context): String {
        if (createdAt != null) {
            val localMillis = DateTimeUtils.getTimeInLocalMillisFormat(
                createdAt,
                Constants.DATE_FORMAT_MONGO_DB
            )

            val now = System.currentTimeMillis()
            val diffInMillis = now - localMillis
            val daysDiff = (diffInMillis / (1000 * 60 * 60 * 24)).toInt()

            return when (daysDiff) {
                0 -> {
                    // Today
                    val time = DateTimeUtils.getChatListDate(
                        localMillis,
                        Constants.DATE_FORMAT_HH_MM_A
                    )
                    " $time"
                }
                1 -> "1 day ago"
                2 -> "2 days ago"
                else -> {
                    // Fallback to formatted date
                    DateTimeUtils.getChatListDate(
                        localMillis,
                        "MMM dd 'at' hh:mm a"
                    )
                }
            }
        }
        return ""
    }

}