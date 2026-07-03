package ai.maidmatch.models

import ai.maidmatch.`object`.Constants
import android.content.Context
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
class ApplicantsResponse : BaseModel() {

    @SerialName("path")
    val path: String? = null

    @SerialName("total")
    val total: Int? = null

    @SerialName("jobs")
    val jobs: JobsItem? = null

    @SerialName("job_ids")
    val jobIds: List<RolesResponse>? = null

    @SerialName("from")
    val from: Int? = null

    @SerialName("to")
    val to: Int? = null
}
@Serializable
class JobsItem:BaseModel(){
    @SerialName("data")
    val data: JobsList? = null
}
@Serializable
class JobsList:BaseModel(){
    @SerialName("data")
    val data: List<ApplicantsItem>? = null
    @SerialName("total")
    val total: Int? = null
}

@Serializable
class ApplicantsItem : BaseModel() {

    var is_reschedule_again_after_cancel: Int? = null
    var is_interview_again: Int? = null
    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("job_id")
    var jobId: Int? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("id")
    var id: Int? = null

    var headline: String? = null
    var image: String? = null
    var name: String? = null

    var ageAndNationality: String? = null
    var address: String? = null

    var interviewDate:String? = null

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is ApplicantsItem && other.id == id && other.jobId == jobId

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is ApplicantsItem && other.id == id && other.jobId == jobId &&
            other.name == name && other.image == image && other.headline == headline &&
            other.interviewDate == interviewDate && other.isSelect == isSelect &&
            other.applicantsType == applicantsType

    @SerialName("worker")
    var workerItems: WorkerItems? = null

    @Contextual@SerialName("job")
    var job: FindJobResponseItem? = null

    @SerialName("employer_id")
    var employer_id: Int? = null

    @SerialName("worker_id")
    var worker_id: Int? = null

    @SerialName("status")
    val status: Int? = null


    var cancelFlag: String? = null

    @SerialName("interview_type")
    var interview_type: Int? = null

    @SerialName("interview_id")
    var interview_id: Int? = null

    var applicantsType: Int = 1


    fun showSkillImage(): String {
     return   ""
//        if (!(job?.skill!!.isEmpty() || job!!.skill!!.size <= 0)) {
//            return job!!.skill!![0].color_image!!
//        }
//        return ""
    }

}
@Serializable
class WorkerItems : BaseModel() {

    @SerialName("image")
    var image: String? = null

    @SerialName("nationality")
    val nationality: Int? = null

    var ageNationality: String? = null

    @SerialName("nationality_info")
    var nationality_info: MyItem? = null

    @SerialName("user_id")
    val userId: Int? = null

    @SerialName("name")
    var name: String? = null

    @SerialName("id")
    var id: Int? = null

    @SerialName("age")
    var age: Int? = null

    @SerialName("start_date")
    val start_date: String? = null


    var address: String? = null


    var district: String? = null

    var head_line: String? = null

    @SerialName("current_location_info")
    val current_location_info: MyItem? = null

    @SerialName("work_experience")
    val work_experience: Int? = null

    @SerialName("agency")
    var agencyDetails: MyItem? = null

    @SerialName("cs_owner_info")
    var csOwnerInfo: StaffItem? = null

    @SerialName("job_reference_id")
    var jobReferenceId: String? = ""

    @SerialName("bucket")
    val bucket: JsonElement? = null

    @SerialName("lateness")
    val lateness: JsonElement? = null

    @SerialName("total_rank_score")
    val totalRankScore: JsonElement? = null

    @SerialName("conditional_fit_score")
    val conditionalFitScore: JsonElement? = null

    fun showAccountManagerName(): String? {
        return if (csOwnerInfo != null) {
            if(csOwnerInfo!!.name!=""){
                csOwnerInfo!!.name
            }else {
                ""
            }
        } else {
            ""
        }
    }

    fun showAgencyName(context: Context): String? {
        return if (agencyDetails != null) {
            if(agencyDetails!!.agency_name!=""){
                agencyDetails!!.agency_name
            }else {
                "-"
            }
        } else {
            "-"
        }
    }
    fun showAgeWithCity(): String {
        return if (nationality_info != null) {
            age.toString() + ", " + nationality_info!!.name
        } else {
            ""
        }

    }
    fun showExpYears(): Int {
        if(work_experience!=null && work_experience>0){
            return work_experience
        }
        return 0
    }
    fun showFirstName(): String? {
        if(name!=null && name?.isNotEmpty()!!){
            return name?.split(" ")?.get(0)
        }
        return ""
    }

    fun showStartDate(): String {
       return if (!start_date.isNullOrEmpty()) {
            ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
                start_date,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.DATE_FORMAT_MMMM_dd
            )
        } else {
            ""
        }
    }

    private fun showRankValue(value: JsonElement?): String {
        if (value == null || value == JsonNull) {
            return "-"
        }
        val text = if (value is JsonPrimitive) {
            value.contentOrNull.orEmpty()
        } else {
            value.toString()
        }.trim()
        if (text.isEmpty()) return "-"
        return try {
            val num = text.toDouble()
            String.format("%.2f", num)
        } catch (e: Exception) {
            text
        }
    }

    fun showBucket(): String = showRankValue(bucket)

    fun showLateness(): String = showRankValue(lateness)

    fun showTotalRankScore(): String = showRankValue(totalRankScore)

    fun showConditionalFitScore(): String = showRankValue(conditionalFitScore)
}




