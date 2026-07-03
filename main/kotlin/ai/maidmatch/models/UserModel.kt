package ai.maidmatch.models

import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class UserModel : BaseModel() {

    @SerialName("count")
    val count: Int? = null

    @SerialName("role")
    val role: String? = null

    @SerialName("countryCode")
    val countryCode: String? = null

    @SerialName("mobile")
    val mobile: String? = null

    @SerialName("email")
    val email: String? = null

    @SerialName("token")
    val token: String? = null

    @SerialName("status")
    val status: Boolean? = null

    @SerialName("userId")
    val userId: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("url")
    val url: String? = null

    @SerialName("key")
    val key: String? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("preview_file_url")
    val previewFileUrl: String? = null

    @SerialName("filename")
    val filename: String? = null

    @SerialName("socialType")
    val socialType: String? = null

    @SerialName("createdAt")
    val createdAt: String? = null

    @SerialName("step")
    val step: Int? = null

    @SerialName("interview_date")
    val interviewDate: String? = null

    @SerialName("total")
    val total: Int? = null

    fun showInterviewDate(): String {
        return DateTimeUtils.getDateFromUTCString(
            interviewDate,
            Constants.DATE_FORMAT_yyyy_mm_dd,
            Constants.DATE_FORMAT_EEEE_dd_MMMM_yyyy
        )
    }
}
