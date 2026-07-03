package ai.maidmatch.models

import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class InterviewDateResponse : BaseModel() {

    @SerialName("date")
    val date: List<DateItem> = arrayListOf()

    @SerialName("count")
    val count: Count? = null
}

@Serializable
class DateItem : BaseModel() {

    @SerialName("interview_date")
    val interviewDate: String? = null

    fun showInterviewDateFilter(): String {
        return  DateTimeUtils.getDateFromUTCString(
            interviewDate,
            Constants.DATE_FORMAT_yyyy_mm_dd,
            Constants.DATE_FORMAT_EEEE_dd_MMM
        )
    }
}
@Serializable
 class Count:BaseModel() {

     @SerialName("cancel_count")
     val cancelCount: Int = 0

     @SerialName("invited_count")
     val invitedCount: Int = 0

     @SerialName("upcoming_count")
     val upcomingCount: Int = 0

     @SerialName("complete_count")
     val completeCount: Int = 0

     @SerialName("pending_count")
     val pendingCount: Int = 0
 }
