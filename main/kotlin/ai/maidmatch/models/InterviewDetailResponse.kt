package ai.maidmatch.models

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
@Serializable
class InterviewDetailResponse : BaseModel() {

   var title: String? = ""

    @SerialName("end_date")
    val endDate: String? = null

    @SerialName("cancel_flag")
    val cancel_flag: String? = null

    @SerialName("completed_at")
    val completed_at: String? = null

    @SerialName("is_interview_again_id")
    var is_interview_again_id: Int? = null

    @SerialName("reschedule_by")
    val rescheduleBy: Int? = null

    @SerialName("interview_date")
    val interviewDate: String? = null

    @SerialName("new_interview_date")
    val newInterviewDate: String? = null

    @SerialName("cancelled_interview_date")
    val cancelled_interview_date: String? = null

    @SerialName("cancelled_interview_time")
    val cancelled_interview_time: String? = null

    @SerialName("interview_type")
    val interviewType: Int? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("head_line")
    val head_line: String? = null

    @SerialName("worker_id")
    val workerId: Int? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("interview_id")
    val interviewId: Int? = null

    @SerialName("image")
    var image: String? = null

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is InterviewDetailResponse && other.id == id && other.interviewId == interviewId

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is InterviewDetailResponse && other.id == id && other.interviewId == interviewId &&
            other.interviewDate == interviewDate && other.newInterviewDate == newInterviewDate &&
            other.cancel_flag == cancel_flag && other.title == title && other.head_line == head_line &&
            other.image == image && other.isSelect == isSelect

    @SerialName("employer_nationality_info")
    var employer_nationality_info: String? = null

    @SerialName("nationality_info")
    var nationality_info: String? = null

    @SerialName("worker_nationality_info")
    var worker_nationality_info: MyItem? = null

    @SerialName("worker_name")
    var worker_name: String? = null

    @SerialName("worker_date_of_birth")
    var worker_date_of_birth: String? = null

    @SerialName("district_info")
    val district_info: MyItem? = null

    @SerialName("fullname")
    var name: String? = null

    @SerialName("age")
    var age: Int? = null

    @SerialName("office_location_info")
    val employer_interview_address: MyItem? = null

    @SerialName("interview_time")
    val interview_time: String? = null

    @SerialName("new_interview_time")
    val newInterviewTime: String? = null

    @SerialName("skill")
    val skill: ArrayList<RolesResponse>? = null

    @SerialName("cs_holidays")
    val csHolidays: ArrayList<String>? = null

    @SerialName("interpreter_holidays")
    val interpreterHolidays: ArrayList<String>? = null

    @SerialName("holiday_dates")
    val holidayDates: ArrayList<String>? = null

    @SerialName("off_doops")
    val offDoops: ArrayList<String>? = null

    @SerialName("cs_doop")
    val csDoop: ArrayList<String>? = null

    @SerialName("interpreter_doop")
    val interpreterDoop: ArrayList<String>? = null


    @SerialName("worker")
    val workerItems: WorkerItems? = null

    @SerialName("job")
    val job: FindJobResponseItem? = null

    @SerialName("google_meet_link")
    val googleMeetLink: String? = null

    @SerialName("employer_id")
    val employerId: Int? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("agency")
    val agencyDetails: MyItem? = null


    @SerialName("worker_promotion_details")
    val worker_promotion_details: ArrayList<RolesResponse>? = null

    @SerialName("cs_owner_info")
    val csOwnerInfo: StaffItem? = null


    @SerialName("job_reference_id")
    var jobReferenceId: String? = null


    fun showJobRefId(): String? {
        if(jobReferenceId!=null){
            return "#$jobReferenceId"
        }
        return ""
    }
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

    fun showAgencyName(context: Context): String? {
        return if (agencyDetails != null) {
            if(agencyDetails.agency_name!=""){
            agencyDetails.agency_name
                }else {
                ""
            }
        } else {
            ""
        }
    }

    fun showEmployerNationality(context: Context): String {
            return if (nationality_info != null) {
                nationality_info + " " + context.resources.getString(R.string.family)
            } else {
                context.resources.getString(R.string.family)
            }
    }
    fun showIsInterviewAgain(): Boolean {
        return is_interview_again_id!=null
    }
    fun showEmployerDistrict(): String? {
     return if(district_info?.name!=null)
         district_info.name
     else ""
    }

    fun showAgeWithNationality(): String {
        return if (nationality_info != null) {
            if(age!=null){
                age.toString() + ", " + nationality_info!!
            }else{
                calculateAge(worker_date_of_birth!!).toString()+ ", " + nationality_info!!
            }
        } else {
            ""
        }
    }

    fun showAgeWithWorkerNationalityInfo(): String {
        return if (worker_nationality_info != null) {
            if(age!=null){
                age.toString() + ", " + worker_nationality_info!!.name!!
            }else if(worker_date_of_birth!=null){
                calculateAge(worker_date_of_birth!!).toString()+ ", " + worker_nationality_info!!.name!!
            }else{
                worker_nationality_info!!.name!!
            }
        } else {
            ""
        }
    }
    private fun calculateAge(dobString: String): Int {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val dob = LocalDate.parse(dobString, formatter)  // Parse the string to LocalDate
        val currentDate = LocalDate.now()
        val period = Period.between(dob, currentDate)
        return period.years
    }
    fun showFirstName(): String? {
        if(name!=null && name?.isNotEmpty()!!){
            return name?.split(" ")?.get(0)
        }
        return ""
    }

    fun showSkillImage(): String {
        if(skill!=null) {
            if (!(skill.isEmpty() || skill.isEmpty())) {
                return skill[0].color_image!!
            }
        }
        return ""
    }

    fun showDate(): String {
        return ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
            "$interviewDate $interview_time",
            Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm_ss,
            Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
        )
    }

    fun showNewDate(context: Context): String {
        if(newInterviewDate!=null && newInterviewTime!=null) {
            return ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
                "$newInterviewDate $newInterviewTime",
                Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
                Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
            )
        }else if(cancelled_interview_date!=null && cancelled_interview_time!=null){
            return ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
                "$cancelled_interview_date $cancelled_interview_time",
                Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
                Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
            )
        }
        return "-"
    }
    fun showOriginalDate(context: Context): String {
        return context.getString(R.string.original)+" "+ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
            "$interviewDate $interview_time",
            Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
            Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
        )
    }
    fun showDirections(): String{
        return if ( employer_interview_address != null && interviewType == 2) {
                employer_interview_address.branch_google_map_link!!
        }else{
            ""
        }
    }
    fun showJoinGoogleMeet(): String{
        return googleMeetLink ?: ""
    }
    fun showInterviewLocation(context: Context): String{
        return if ( employer_interview_address != null && interviewType == 2) {
            employer_interview_address.branchName!!
        }else if (interviewType == 1) {
            context.resources.getString(R.string.video_interview)
        } else{
            context.getString(R.string.branch_address_not_found)
        }
    }

    fun showInterviewAddress(context: Context): String {
        return if ( employer_interview_address != null && interviewType == 2) {
            employer_interview_address.branchAddress!!
        }else if (interviewType == 1) {
            context.resources.getString(R.string.video_interview)
        } else{
            context.getString(R.string.branch_address_not_found)
        }
    }
    fun showDirectionText(context: Context): String {
        return if (interviewType == 2) {
            context.resources.getString(R.string.get_directions)
        } else ""
    }
}

