package ai.maidmatch.models

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.enums.MessageStatus
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.`object`.MessageStatusSerializer
import ai.maidmatch.`object`.ObservableFieldSerializer
import android.content.Context
import android.text.Spanned
import androidx.core.text.HtmlCompat
import androidx.databinding.ObservableField
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Serializable
class ConversationListResponse : BaseModel() {


    var localId: Long = 0L
    @Serializable(with = MessageStatusSerializer::class)
    var status: MessageStatus = MessageStatus.SENT

    @SerialName("profile_image")
    val image: String? = null

    @SerialName("last_message")
    val lastMessage: String? = null

    @SerialName("group_id")
    val groupId: Int? = null

    @Transient
    var isTranslated: Boolean = true

    @SerialName("content")
    var content: String? = null

    @SerialName("content_id")
    var content_id: String? = null

    @SerialName("content_zh_cn")
    var content_zh_cn: String? = null

    @SerialName("content_zh_tw")
    var content_zh_tw: String? = null

    @SerialName("content_en")
    var content_en: String? = null

    @SerialName("type")
    var type: String? = null

    @SerialName("media_link")
    var mediaLink: String? = null

    @SerialName("created_at")
    var createdAt: String? = null

    @SerialName("conversation_sid")
    var sid: String? = null

    @SerialName("data")
    val data: ArrayList<ConversationListResponse>? = null

    @SerialName("unread_message")
    val unreadMessage: Int? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("user_id")
    var userId: Int? = null

    @SerialName("sender_id")
    val senderId: Int? = null

    @SerialName("id")
    var id: Int? = null

    @SerialName("entity_id")
    val entityID: Int? = null

    @SerialName("last_msgtype")
    val lastMsgType: String? = null

    @SerialName("message_type")
    var messageType: String? = null

    @SerialName("entity_type")
    var entityType: String? = null

    @SerialName("reference_id")
    var referenceId: String? = null

    @SerialName("platform")
    var platform: String? = null

    @SerialName("role_type")
    var roleType: String? = null

    @SerialName("LastEvaluatedKey")
    var lastEvaluatedKey: LastEvaluatedKey? = null

    @SerialName("friendly_name")
    val friendly_Name: String? = null

    @SerialName("name")
    val friendlyName: String? = null

    @SerialName("full_name")
    val senderName: String? = null

    @SerialName("updatedAt")
    val updatedAt: String? = null

    @SerialName("mobile_number")
    val mobileNumber: String? = null

    @SerialName("source_language")
    val sourceLanguage: String? = null

    @Serializable(with = ObservableFieldSerializer::class)
    var documentSize = ObservableField<String>()

    fun isSourceLanguage(): Boolean {
        if (sourceLanguage != null) {
            return sourceLanguage != MaidMatchApp.LANGUAGE_CODE
        }
        return false
    }

    fun showTitle(): String {
        if(referenceId!=null){
            return "$friendly_Name"
        }
        if(platform=="action_required"){
            if(friendlyName!=null) {
               // return "$friendlyName (Action Required)"
                return "Action Required"
            }
        }
        else  if(friendlyName!=null){
            return friendlyName
        }
        return ""
    }
    fun showActionType(): String {
        if(entityType!=null){
            when (entityType) {
                "passport_action_required","passport_lost_expired_action_required",
                "passport_never_applied_action_required" -> {
                    entityType = "Passport"
                }
                "indonesian_id_action_required" -> {
                    entityType = "Indonesian ID"
                }
                "birth_certificate_dont_have_action_required",
                "birth_certificate_date_not_matched_action_required",
                "birth_certificate_action_required" -> {
                    entityType = "Birth Certificate"
                }
                "family_certificate_action_required" -> {
                    entityType = "Family Certificate"
                }
                "education_certification_action_required" -> {
                    entityType = "Education Certificate"
                }
                "image_action_required" -> {
                    entityType = "Upload photo"
                }
                "biodata_action_required" -> {
                    entityType = "Edit profile"
                }
                "eregistration_action_required" -> {
                    entityType = "E-Registration"
                }
                "peos_action_required" -> {
                    entityType = "PEOS Certification"
                }
                "tesda_action_required" -> {
                    entityType = "TESDA"
                }
            }
            return entityType.toString()
        }
        return ""
    }
    fun getFormattedMessage(message: String?): Spanned {
        val safe = message ?: ""
        return HtmlCompat.fromHtml(safe, HtmlCompat.FROM_HTML_MODE_LEGACY)
    }
    fun showUnread(): String {
        return if (unreadMessage!! < 100) {
            unreadMessage.toString()
        } else {
            "99+"
        }
    }
    fun showFileName(context: Context): String {
        if(content!=null && content!="") {
            return content as String
        }
        return "PDF Document"
    }



    fun showDate(context: Context): String {
        if(createdAt!=null) {
            return DateTimeUtils.getChatListDate(
                DateTimeUtils.getTimeInLocalMillisFormat(
                    createdAt!!,
                    Constants.DATE_FORMAT_MONGO_DB
                ),
                Constants.DATE_FORMAT_HH_MM_A
            )
        }
        return ""
    }
    fun getTranslatedContent(): String? {
        return when (MaidMatchApp.LANGUAGE_CODE) {
            Constants.ENGLISH_CODE -> content_en
            Constants.INDONESIAN_API_CODE -> content_id
            Constants.TRADITIONAL_CHINESE_CODE -> content_zh_tw
            Constants.SIMPLIFIED_CHINESE_CODE -> content_zh_cn
            else -> content_en
        }
    }

    fun showLastMsgDate(context: Context): String {
        if(createdAt!=null) {

            val calendar = Calendar.getInstance()
            val today = SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(calendar.time)

            val serverDate = DateTimeUtils.getDateFromUTCString(
                createdAt, Constants.DATE_FORMAT_MONGO_DB,
                Constants.DATE_FORMAT_dd_MM_yy
            )

            return if (today != serverDate) {
                serverDate
            } else {
                DateTimeUtils.getChatListDate(
                    DateTimeUtils.getTimeInLocalMillisFormat(
                        createdAt!!,
                        Constants.DATE_FORMAT_MONGO_DB
                    ),
                    Constants.DATE_FORMAT_HH_MM_A
                )
            }
        }
        return ""
    }
    fun showLastMessage(context: Context): String {
        if (lastMsgType!!.isNotEmpty()) {
            if(lastMessage==""){
                return context.resources.getString(R.string.attachment_)
                }
            return when (lastMsgType) {
                Constants.MEDIA_TYPE_TEXT -> {
                    lastMessage!!
                }
                Constants.MESSAGE_TYPE_JOB_DETAIL -> {
                    "[" + context.resources.getString(R.string.job_Details) + "]"
                }
                else -> {
                    context.resources.getString(R.string.attachment_)
                }
            }
        }
        return ""
    }

}
