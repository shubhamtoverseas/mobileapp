package ai.maidmatch.api.request

import ai.maidmatch.R
import ai.maidmatch.models.MyItem
import ai.maidmatch.models.StaffItem
import ai.maidmatch.`object`.Constants
import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class InterviewRequest {

    var is_interview_again: Int? = null

    var is_reschedule_again_after_cancel: Int? = null

    var image: String? = null

    var nationality: String? = null

    var name: String? = null

    var age: Int? = null

    val interviewAddress:String? = null

    @SerialName("interview_date")
    var interview_date: String? = null

    @SerialName("interview_time")
    var interview_time: String? = null

    @SerialName("new_interview_date")
    var new_interview_date: String? = null

    @SerialName("new_interview_time")
    var new_interview_time: String? = null

    @SerialName("job_id")
    var job_id: Int? = null

    @SerialName("interview_type")
    var interview_type: Int? = null

    @SerialName("interview_id")
    var interview_id: Int? = null

    @SerialName("worker_id")
    var worker_id: Int? = null

    @SerialName("employer_id")
    var employer_id: Int? = null

    @SerialName("status")
    var status: Int? = null

    @SerialName("cancel_flag")
    var cancelFlag: String? = null

    @SerialName("limit")
    var limit: Int? = null

    @SerialName("page")
    var page: Int? = null

    @SerialName("office_location_info")
    var officeLocationInfo: MyItem? = null

    @SerialName("type")
    var type: Int? = null

    @SerialName("cs_owner_info")
    val csOwnerInfo: StaffItem? = null

    @SerialName("job_reference_id")
    var jobReferenceId: String? = null

    @SerialName("time_zone")
    var time_zone: String? = null

    fun showAccountManagerName(): String? {
        return if (csOwnerInfo != null) {
            if(csOwnerInfo.name!=""){
                csOwnerInfo.name
            }else {
                ""
            }
        } else {
            ""
        }
    }
    fun showInterviewAddress(context: Context): String {
        return if ( interviewAddress != null && interview_type == 2) {
            interviewAddress
        }else if (interview_type == 1) {
            context.resources.getString(R.string.video_interview)
        } else{
            context.getString(R.string.branch_address_not_found)
        }
    }
    fun showInterviewLocation(context: Context): String? {
        if (interview_type==1) {
            return context.resources.getString(R.string.video_interview)
        } else if(officeLocationInfo!!.branchName!=null && interview_type ==2){
            return  officeLocationInfo!!.branchName
        }

        return context.getString(R.string.branch_address_not_found)
    }

    fun showDirections(): String{
        return if ( officeLocationInfo != null && interview_type == 2) {
            if(officeLocationInfo!!.branchName==""){
                return   ""
            }
            else
                ""
        }else{
            ""
        }
    }
    fun showDirectionText(context: Context): String {
        return if (interview_type== 2) {
            context.resources.getString(R.string.get_directions)
        } else {
            ""
        }
    }
    fun showDate(): String {
        return ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
            "$interview_date $interview_time",
            Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
            Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
        )
    }
}
