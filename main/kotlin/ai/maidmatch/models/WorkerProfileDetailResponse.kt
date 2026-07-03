package ai.maidmatch.models

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import android.content.Context
import androidx.databinding.ObservableField
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
class WorkerProfileDetailResponse : BaseModel() {

    @Contextual
    var tabName=  ObservableField<String>()

    @SerialName("education")
    val education: MyItem? = null

    @SerialName("day_off")
    val dayOff: MyItem? = null

    @SerialName("type")
    val type: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("care_newborn")
    val careNewborn: Int? = null

    @SerialName("share_work")
    val shareWork: Int? = null

    @SerialName("college_study")
    val collegeStudy: String? = null

    @SerialName("height")
    val height: MyItem? = null

    @SerialName("nationality")
    val nationality: MyItem? = null

    @SerialName("user_id")
    val userId: Int? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("care_disability")
    val careDisability: Int? = null

    @SerialName("role")
    val role: MyItem? = null

    @SerialName("gender")
    val gender: MyItem? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("language_info")
    val languageInfo: List<MyItem>? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("share_room")
    val shareRoom: Int? = null

    @SerialName("special_course")
    val specialCourse: String? = null

    @SerialName("cooking")
    val cooking: List<MyItem>? = null

    @SerialName("oldest_child_age_info")
    val oldestChildAgeInfo: MyItem? = null

    @SerialName("start_date")
    val startDate: String? = null

    @SerialName("religion")
    val religion: MyItem? = null

    @SerialName("contract_status")
    val contractStatus: MyItem? = null

    @SerialName("language")
    val language: String? = null

    @SerialName("overseas_experience")
    val overseasExperience: Int? = null

    @Contextual@SerialName("age_of_elder")
    val ageOfElder: Int? = null

    @SerialName("experience")
    val experience: ArrayList<ExperienceItem>? = null

    @SerialName("child_care_age_ids_info")
    val childAge: ArrayList<RolesResponse>? = null

    @SerialName("child_care_duty_ids_info")
    val childCare: ArrayList<RolesResponse>? = null

    @SerialName("elderly_care_duty_ids_info")
    val elderlyCare: ArrayList<RolesResponse>? = null

    @SerialName("household_chores_id_info")
    val houseHoldChores: ArrayList<RolesResponse>? = null

    @SerialName("current_location")
    val currentLocation: String? = null

    @SerialName("current_location_info")
    val currentLocationInfo: MyItem? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("weight")
    val weight: Int? = null

    @SerialName("interview_day")
    val interviewDay: String? = null

    @SerialName("horoscope")
    val horoscope: Int? = null

    @SerialName("name")
    val name: String? = null

    @SerialName("special_course_info")
    val specialCourseInfo: List<MyItem>? = null

    @SerialName("college_name")
    val collegeName: String? = null

    @SerialName("children_count")
    val childrenCount: Int? = null

    @SerialName("additional")
    val additional: String? = null

    @SerialName("anything")
    val anything: String? = null

    @SerialName("reference_letter")
    val referenceLetter: Int? = null

    @SerialName("skill")
    val skill: ArrayList<RolesResponse>? = null

    @SerialName("work_experience")
    val workExperience: MyItem? = null

    @SerialName("marital_status")
    val maritalStatus: MyItem? = null

    @SerialName("step")
    val step: Int? = null

    @SerialName("age")
    val age: Int? = null

    @SerialName("is_already_interested")
    val is_already_interested: Int? = null

    @SerialName("horoscope_info")
    val horoscope_info: MyItem? = null

    @SerialName("chinese_horoscope_info")
    val chinese_horoscope_info: MyItem? = null

    @SerialName("share_link")
    val shareLink: String? = null

    @SerialName("bucket")
    val bucket: JsonElement? = null

    @SerialName("lateness")
    val lateness: JsonElement? = null

    @SerialName("total_rank_score")
    val totalRankScore: JsonElement? = null

    @SerialName("conditional_fit_score")
    val conditionalFitScore: JsonElement? = null

    fun showImageBackground(): String {

        return when (tabName.get()?.trim()) {
            "Matched","Interview" -> "ic_bg_pattern_three"
            "Applicants" -> "ic_bg_pattern_four"
            else -> "ic_bg_pattern_one"
        }
    }

    fun showBackgroundAlpha(): Float {
        return if (tabName.get()?.trim() == "Matched" ||
            tabName.get()?.trim() == "Interview") 1f else 0.5f
    }
    fun showExpectationsHeader(): Boolean {
            return when {
                careNewborn==1 -> true
                shareRoom==1 -> true
                shareWork==1 -> true
                dayOff?.id==3 -> true
                else -> false
            }
    }

    fun showWeight(context: Context): String {
        return weight.toString() + " " + context.getString(R.string.kg)

    }

    fun showOldestChildAge(): String {
        return oldestChildAgeInfo?.name ?: ""
    }

    fun showAgeWithCity(): String {
        var ageWithCity =""
        if(age!=null && nationality!=null){
          ageWithCity =  age.toString() + ", " + nationality.name
        }
        return ageWithCity
    }

    fun showStartDate(): String {
        return if (!startDate.isNullOrEmpty()) {
            ai.maidmatch.utils.DateTimeUtils.getDateFromUTCString(
                startDate,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.DATE_FORMAT_dd_MMM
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
        // Try to format as double with two decimals if possible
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

    fun showSpecialCourse(): String {
        var contract = ""
        for (item in specialCourseInfo!!) {
            contract = if (item.name!!.contains("|")) {
                contract + item.name!!.split("|")[0] + "\n"
            } else {
                contract + item.name + "\n"
            }
        }
        return contract
    }
    fun educationTitle():String {

        return showSpecialCourse() + showEducationName()
    }
    fun showLanguage(): String {
        val contract = ArrayList<String>()
        var spokenLanguageCommaSeparated=""
        if (!languageInfo.isNullOrEmpty()) {
            for (item in languageInfo) {
                contract.add(item.name!!)
            }
            spokenLanguageCommaSeparated = contract.joinToString(separator = ", ")
        }
        return spokenLanguageCommaSeparated
    }

    fun showAge(context:Context): String {
        if(ageOfElder==null){
            return ""
        }
        return context.getString(
            R.string.yr_old,
            ageOfElder
        )
    }
    fun showCooking(): String {
        val contract = ArrayList<String>()
        var spokenLanguageCommaSeparated=""
        if (!cooking.isNullOrEmpty()) {
            for (item in cooking) {
                contract.add(item.name!!)
            }
            spokenLanguageCommaSeparated = contract.joinToString(separator = ", ")
        }
        return spokenLanguageCommaSeparated
    }

    fun showEducationName(): String? {
        return if(education != null){
            if (education.id == 4) {
                if((collegeName!=null && collegeName!="") || (collegeStudy!=null && collegeStudy!="")) {
                    "$collegeName, $collegeStudy"
                } else {
                    ""
                }
            } else {
                education.name
            }
        }else{
            ""
        }

    }
}





