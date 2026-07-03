package ai.maidmatch.models

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import android.content.Context
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class InterviewRequestResponse : BaseModel() {

    @Contextual@SerialName("end_date")
    val endDate: Any? = null

    @SerialName("interview_date")
    val interviewDate: String? = null

    @SerialName("new_interview_date")
    val new_interview_date: String? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("fullname")
    var name: String? = null

    @SerialName("worker")
    val workerItems: WorkerItems? = null

    @SerialName("interview_type")
    val interviewType: Int? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("worker_id")
    val workerId: Int? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("interview_time")
    val interview_time: String? = null

    @SerialName("new_interview_time")
    val new_interview_time: String? = null

    @SerialName("employer_id")
    val employerId: Int? = null

    @SerialName("status")
    val status: Int? = null

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is InterviewRequestResponse && other.id == id

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is InterviewRequestResponse && other.id == id && other.status == status &&
            other.interviewDate == interviewDate && other.new_interview_date == new_interview_date &&
            other.name == name && other.image == image && other.isSelect == isSelect

    @SerialName("office_location_info")
    var office_location_info: MyItem? = null

    fun showFirstName(): String? {
        if(name!=null && name?.isNotEmpty()!!){
            return name?.split(" ")?.get(0)
        }
        return ""

    }
    fun showDate(): String {
        return ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
            interviewDate + " " + interview_time,
            Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
            Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
        )
    }

    fun showNewDate(): String {
        return ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
            new_interview_date + " " + new_interview_time,
            Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
            Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
        )
    }
    fun isLocationInterview(): Boolean {
        return interviewType != 1
    }
    fun showInterviewLocation(context: Context): String? {
     if (interviewType==1) {
             return context.resources.getString(R.string.video_interview)
        } else if(office_location_info!=null && office_location_info!!.branchName!=null && interviewType ==2){
                return  office_location_info!!.branchName
        }

        return context.getString(R.string.branch_address_not_found)
    }
    fun showInterviewAddress(context: Context): String {
        return if ( office_location_info != null && interviewType == 2) {
            office_location_info?.branchAddress!!
        }else if (interviewType == 1) {
            context.resources.getString(R.string.video_interview)
        } else{
            context.getString(R.string.branch_address_not_found)
        }
    }
    fun showDirections(): String{
        return if ( office_location_info != null && interviewType == 2) {
            if(office_location_info?.branchName==""){
                return   ""
            }
            else
                ""
        }else{
            ""
        }
    }
    fun showDirectionText(context: Context): String {
        return if (interviewType == 2) {
            context.resources.getString(R.string.get_directions)
        } else {
           ""
        }
    }
}

@Serializable
class StaffData : BaseModel() {

    @SerialName("id")
    val id: Int? = null

    @SerialName("first_name")
    val first_name: String? = null

    @SerialName("last_name")
    val last_name: String? = null

    @SerialName("name")
    val name: String? = null

    @SerialName("surname")
    val surname: String? = null

    @SerialName("location")
    val location: Int? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("interview_location")
    val interviewLocation : InterviewLocation? = null
}


