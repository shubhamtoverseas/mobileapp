package ai.maidmatch.models

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import android.content.Context
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class UpcomingInterviewResponse : BaseModel() {

    @SerialName("path")
    val path: String? = null

    @SerialName("total")
    val total: Int? = null

    @SerialName("data")
    val data: List<InterviewItem>? = null

    @SerialName("from")
    val from: Int? = null

    @SerialName("to")
    val to: Int? = null
}
@Serializable
class InterviewLocation : BaseModel() {

    @Contextual@SerialName("updated_at")
    val updatedAt: Any? = null

    @SerialName("name")
    var name: String? = null

    @SerialName("employer")
    val employer: Int? = null

    @Contextual@SerialName("created_at")
    val createdAt: Any? = null

    @SerialName("id")
    var id: Int? = null

    @SerialName("worker")
    val worker: Int? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("address")
    val address: String? = null
}
@Serializable
class InterviewItem : BaseModel() {

    @Contextual@SerialName("end_date")
    val endDate: Any? = null

    @SerialName("fullname")
    val fullname: String? = null

    @SerialName("interview_date")
    val interviewDate: String? = null

    @SerialName("interview_location")
    val interviewLocation: InterviewLocation? = null

    @SerialName("office_location_info")
    val employer_interview_address: MyItem? = null

    @Contextual@SerialName("created_at")
    val createdAt: Any? = null

    @SerialName("worker_id")
    val workerId: Int? = null

    @SerialName("interview_type")
    val interview_type: Int? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("interview_time")
    val interview_time: String? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("head_line")
    val head_line: String? = null

    @SerialName("skills")
    val skills: String? = null

    @SerialName("worker")
    val workerItems: WorkerItems? = null

    @SerialName("job")
    val job: FindJobResponseItem? = null

    @SerialName("employer_id")
    val employerId: Int? = null

    @SerialName("nationality_info")
    var nationality_info: String? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("skill")
    val skill: ArrayList<RolesResponse>? = null

    fun showFirstName(): String {
        if(!fullname.isNullOrEmpty()){
            return fullname.split(" ")[0]
        }
        return ""
    }

    fun showEmployerNationality(context: Context): String {
            return if (nationality_info != null) {
                nationality_info + " " + context.resources.getString(R.string.family)
            } else {
                context.resources.getString(R.string.family)
            }
        }


    fun showSkillImage(): String {
        if(skill!=null) {
            if(skill.isNotEmpty()) {
                if (skill[0].color_image != null) {
                    return skill[0].color_image!!
                }
            }
        }
        return ""
    }
    fun showInterviewLocation(context: Context): String {
        if (interview_type==1) {
            return context.resources.getString(R.string.video_interview)
        } else if(employer_interview_address!=null && interview_type ==2){
            if(employer_interview_address.branchName!=null)
               return employer_interview_address.branchName!!
            else
               return context.getString(R.string.branch_address_not_found)
        }
        return context.getString(R.string.branch_address_not_found)
    }
    fun showInterviewDate(): String {
        return DateTimeUtils.getDateFromUTCString(
            "$interviewDate $interview_time",
            Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm_ss,
            Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
        )
    }

}
