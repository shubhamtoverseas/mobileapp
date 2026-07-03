package ai.maidmatch.models

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.LocaleUtils
import ai.maidmatch.utils.DateTimeUtils
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import androidx.core.text.HtmlCompat
import androidx.databinding.ObservableField
import kotlinx.serialization.Contextual
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
class JobFilter : BaseModel() {

    @SerialName("data")
    val jobList: List<FindJobResponseItem>? = null

    @SerialName("total")
    val total: Int? = null
}

@Serializable
class FindJobResponseItem : BaseModel() {

    @Contextual
    var tabName=  ObservableField<String>()

    @SerialName("education")
    val education: Int? = null

    @SerialName("helper_accommadation")
    val helperAccommadation: Int? = null

    @SerialName("helper_accommadation_info")
    val helperAccommodationInfo: MyItem? = null

    // The find-job and job-details endpoints now send the headline as "j_headline"; older
    // responses sharing this model (suggested / active / my jobs) may still send "head_line".
    // Accept either via @JsonNames so the headline binds on every screen (needs
    // Json.useAlternativeNames = true). Property name kept as head_line so all data-binding
    // (item.head_line) and call sites are unchanged.
    @OptIn(ExperimentalSerializationApi::class)
    @SerialName("head_line")
    @JsonNames("j_headline")
    val head_line: String? = null

    @SerialName("reference_id")
    val referenceId: String? = null

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is FindJobResponseItem && other.id == id

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is FindJobResponseItem && other.id == id && other.head_line == head_line &&
            other.referenceId == referenceId && other.isSelect == isSelect

    @SerialName("contract_status")
    val contractStatus: Int? = null

    @SerialName("share_link")
    val shareLink: String? = null

    @SerialName("day_off")
    val dayOff: Int? = null

    @SerialName("day_off_info")
    val dayOffInfo: MyItem? = null

    @SerialName("contract_status_info")
    val contractStatusInfo: List<MyItem>? = null

    @SerialName("detailed_description")
    val detailedDescription: String? = null

    @SerialName("j_descripton")
    val j_descripton: String? = null

    @SerialName("skills")
    val skills: String? = null

    @SerialName("spoken_language_info")
    val spokenLanguageInfo: List<MyItem>? = null

    @SerialName("responsibilities")
    val responsibilities: ArrayList<RolesResponse>? = null

    @SerialName("role_id")
    val roleId: Int? = null
// temporary added for ranking
    @SerialName("duty_fit_score")
    val dutyFitScore: String? = null

    @SerialName("day_off_multiplier_score")
    val dayOffMultiplierScore: String? = null

    @SerialName("worker_view_multiplier_score")
    val workerViewMultiplierScore: String? = null

    @SerialName("job_boost_score")
    val jobBoostScore: String? = null

    @SerialName("total_rank_score")
    val totalRankScore: String? = null

    @SerialName("min_salary")
    val minSalary: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("employer_id")
    val employerId: Int? = null

    @SerialName("current_location")
    val currentLocation: String? = null

    @SerialName("current_location_info")
    val currentLocationInfo: List<MyItem>? = null

    @SerialName("flexible_start_date_info")
    val flexibleStartDateInfo: MyItem? = null

    @SerialName("helper_nationality")
    val helperNationality: String? = null

    @SerialName("expected_salary")
    val expected_salary: Int? = null

    @SerialName("expected_salary_info")
    val expected_salary_info: MyItem? = null

    @SerialName("district")
    val district: Int? = null

    @SerialName("interview_time")
    val interview_time: String? = null

    @SerialName("spoken_language")
    val spokenLanguage: String? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("special_course_info")
    val specialCourseInfo: ArrayList<MyItem>? = null

    @SerialName("education_info")
    val educationInfo: MyItem? = null

    @SerialName("college_name")
    val collegeName: String? = null

    @SerialName("college_study")
    val collegeStudy: String? = null

    @SerialName("role")
    val role: MyItem? = null

    @SerialName("interview_date")
    val interviewDate: String? = null

    @SerialName("salary_bonus")
    val salaryBonus: Int? = null

    @SerialName("additional")
    val additional: String? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("asap")
    val asap: Int? = null

    @SerialName("is_applied")
    val isApplied: Int? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("helper_nationality_info")
    val helperNationalityInfo: List<MyItem>? = null

    @SerialName("higher_salary")
    val higherSalary: Int? = null

    @SerialName("skill")
    val skill: ArrayList<RolesResponse>? = null


    @SerialName("special_course")
    val specialCourse: String? = null

    @SerialName("fixed_salary")
    val fixedSalary: Int? = null

    @SerialName("cooking")
    val cooking: ArrayList<RolesResponse>? = null

    @SerialName("overseas_exp")
    val overseasExp: Int? = null

    @SerialName("start_date")
    val startDate: String? = null

    @SerialName("opening_date_time")
    val openingDateTime: String? = null

    @SerialName("expiry_date")
    val expiryDate: String? = null

    @SerialName("coworker_status")
    val coworkerStatus: Int? = null

    @SerialName("religion")
    val religion: Int? = null


    @SerialName("marital_status")
    val maritalStatus: Int? = null

    @SerialName("max_salary")
    val maxSalary: Int? = null

    @SerialName("flexible_start_date")
    val flexibleStartDate: Int? = null


    @SerialName("step")
    val step: Int? = null

    @SerialName("employer")
    val employer: EmployeeItem? = null

    @SerialName("job_detail")
    val jobDetail: JobDetailsItem? = null

    var jobCardHouseSize = ""

    fun showImageBackground(): String {

        return when (tabName.get()?.trim()) {
            "Invited","Interview" -> "ic_bg_pattern_three"
            "Applied" -> "ic_bg_pattern_four"
            "Find_Job" -> "ic_bg_pattern_one"
            else -> "ic_bg_pattern_one"
        }
    }
    fun showBackgroundAlpha(): Float {
        return if (tabName.get()?.trim() == "Invited"||
            tabName.get()?.trim() == "Interview") 1f else 0.5f
    }
    fun showSkillImage(): String {
        if(skill!=null) {
            if(skill.isNotEmpty()) {
                if (skill[0].color_image != null) {
                      // Log.e(TAG, "skill:: "+skill[0].color_image)
                    return skill[0].color_image!!
                }
            }
        }
        return ""
    }

    fun showInterviewLocation(context: Context): String {
        if (employer != null) {
            return if (employer.nationalityInfo != null) {
                employer.nationalityInfo.name + " " + context.resources.getString(R.string.family)
            } else {
                context.resources.getString(R.string.family)
            }
        }
        return context.resources.getString(R.string.family)
    }
    fun showEmployerNationality(context: Context): String {
        if (employer != null) {
            return if (employer.nationalityInfo != null) {
                employer.nationalityInfo.name + " " + context.resources.getString(R.string.family)
            } else {
                context.resources.getString(R.string.family)
            }
        }
        return context.resources.getString(R.string.family)
    }

    fun showEmployerAddress(context: Context, jobCard:Boolean): String {

//        if (jobCard) {
//            jobCardHouseSize = employer?.houseSize.toString() + " " +
//                    context.resources.getString(
//                        R.string.sq_ft)
//        }
        if (employer?.districtInfo != null) {
            return  employer.districtInfo.name.toString()
//            return if(jobCard){
//                employer.districtInfo.name + ", " + jobCardHouseSize
//            }else{
//                employer.districtInfo.name.toString()
//           }
        } else if (employer?.locationInfo != null) {
            return employer.locationInfo.name.toString()
        }
        return ""
    }
    fun showHouseSize(context: Context): String {
           return employer?.houseSize.toString() + " " +
                    context.resources.getString(
                        R.string.sq_ft)

    }
    fun showSalary(context: Context): String {

        val bonus = if (salaryBonus == 1) {
            val bonusStr = HtmlCompat.fromHtml(
                context.getString(R.string.performance_bonus),
                HtmlCompat.FROM_HTML_MODE_COMPACT
            )
            "\n+ $bonusStr"
        } else {
            ""
        }

        val negotiableTxt = if (higherSalary == 1 || higherSalary == 2) {
            context.getString(R.string.negotiable)
        } else {
            ""
        }

        return when (expected_salary) {

            1 -> {
                "${expected_salary_info?.name ?: ""} $negotiableTxt$bonus"
            }

            2 -> {
                val min = minSalary?.let { formatHKDAmountWithDollar(it.toDouble()) } ?: ""
                val max = maxSalary?.let { formatHKDAmountWithDollar(it.toDouble()) } ?: ""
                "$min - $max $negotiableTxt$bonus"
            }

            3 -> {
                val fixed = fixedSalary?.let { formatHKDAmountWithDollar(it.toDouble()) } ?: ""
                "$fixed $negotiableTxt$bonus"
            }

            else -> ""
        }
    }

    fun showBonusInList(context: Context): String {
        if (salaryBonus == 1) {
         return context.getString(R.string.bonus)
        }
        return ""
    }
    fun showOwnRoom(context:Context): String {
        if (helperAccommodationInfo!=null && helperAccommodationInfo.name == context.getString(R.string.accommodation_own_room)) {
            return helperAccommodationInfo.name!!
        }
        return ""
    }

    fun showSalaryInList(context:Context): String {

        val negotiableTxt = if (higherSalary == 1 || higherSalary == 2) {
           context.getString(R.string.negotiable)
        } else {
            ""
        }

        return when (expected_salary) {

            1 -> {
                expected_salary_info?.let {
                    "${it.name} $negotiableTxt"
                } ?: ""
            }

            2 -> {
                val min = minSalary?.let { formatHKDAmountWithDollar(it.toDouble()) } ?: ""
                val max = maxSalary?.let { formatHKDAmountWithDollar(it.toDouble()) } ?: ""
                "$min - $max $negotiableTxt"
            }

            3 -> {
                val fixed = fixedSalary?.let { formatHKDAmountWithDollar(it.toDouble()) } ?: ""
                "$fixed $negotiableTxt"
            }

            else -> ""
        }
    }
    private fun formatHKDAmountWithDollar(amount: Double): String {
        val format = NumberFormat.getNumberInstance(Locale.US)
        format.minimumFractionDigits = 0
        format.maximumFractionDigits = 0
        return "$${format.format(amount)}"
    }
    @SuppressLint("DefaultLocale")
    fun getRanking():String{

        // to round off the score to 2 decimal places

        val dutyFitScore = dutyFitScore?.toDoubleOrNull()?.let { String.format("%.2f", it) } ?: ""
        val dayOffMultiplierScore = dayOffMultiplierScore?.toDoubleOrNull()?.let { String.format("%.2f", it) } ?: ""
        val workerViewMultiplierScore = workerViewMultiplierScore?.toDoubleOrNull()?.let { String.format("%.2f", it) } ?: ""
        val jobBoostScore = jobBoostScore?.toDoubleOrNull()?.let { String.format("%.2f", it) } ?: ""

        return (dutyFitScore + " | " + dayOffMultiplierScore + " | " +
                workerViewMultiplierScore + " | " + jobBoostScore + " = " + totalRankScore?.toDoubleOrNull()
            ?.let { String.format("%.2f", it) }) ?: ""

    }
    fun getTimeAgo(context: Context): String {
        return try {
            if (openingDateTime.isNullOrBlank()) return ""

            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val dateTime = LocalDateTime.parse(openingDateTime, formatter)
            val now = LocalDateTime.now(ZoneId.systemDefault())

            val duration = Duration.between(dateTime, now)
            val minutes = duration.toMinutes()
            val hours = duration.toHours()
            val days = duration.toDays()

            // Resolve the relative-time strings against a context explicitly configured to the app's
            // current language (bundled values-in / values-id). The data-binding `context` passed in
            // here resolves to English for these — Lokalise OTA doesn't cover the time_* plurals and
            // the list-item context isn't always locale-wrapped — so this used to read "2 weeks ago"
            // in English even in Indonesian. Building a locale-correct Resources fixes both the unit
            // plural and the "%s ago" wrapper regardless of the caller.
            val locale = LocaleUtils.localeForCode(MaidMatchApp.LANGUAGE_CODE)
            val localizedConfig = Configuration(context.resources.configuration).apply { setLocale(locale) }
            val res = context.createConfigurationContext(localizedConfig).resources

            val value = when {
                minutes < 60 -> {
                    res.getQuantityString(
                        R.plurals.time_minute,
                        minutes.toInt(),
                        minutes.toInt()
                    )
                }
                hours < 24 -> {
                    res.getQuantityString(
                        R.plurals.time_hour,
                        hours.toInt(),
                        hours.toInt()
                    )
                }
                days < 7 -> {
                    res.getQuantityString(
                        R.plurals.time_day,
                        days.toInt(),
                        days.toInt()
                    )
                }

                days < 30 -> {
                    val weeks = (days / 7).toInt()
                    res.getQuantityString(
                        R.plurals.time_week,
                        weeks,
                        weeks
                    )
                }

                days < 365 -> {
                    val months = (days / 30).toInt()
                    res.getQuantityString(
                        R.plurals.time_month,
                        months,
                        months
                    )
                }

                else -> {
                    val years = (days / 365).toInt()
                    res.getQuantityString(
                        R.plurals.time_year,
                        years,
                        years
                    )
                }
            }

            res.getString(R.string.time_ago, value)

        } catch (e: Exception) {
            ""
        }
    }



/*    fun showStartDate(context: Context): String {
        return if (!startDate.isNullOrEmpty() && asap == 0) {
            context.resources.getString(R.string.start) + " " + DateTimeUtils.getDateFromUTCString(
                startDate,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.DATE_FORMAT_dd_MMMM
            )
        } else {            context.resources.getString(R.string.start_asap)
        }
    }*/

    fun showStartDateMMMDD(context: Context): String {
        return if (!startDate.isNullOrEmpty()) {
            DateTimeUtils.getDateFromUTCString(
                startDate,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.DATE_FORMAT_dd_MMM_yyyy
            )
        } else {
            ""
        }
    }

    fun showContractStatus(): String {
        var contract = ""
        if(contractStatusInfo!=null) {
            for (item in contractStatusInfo) {
                contract = if (item.name!!.contains("|")) {
                    contract + item.name!!.split("|")[0] + "\n"
                } else {
                    contract + item.name + "\n"
                }
            }
        }
        return contract
    }

    fun showLanguage(): String {
        var language = ""
        if(spokenLanguageInfo!=null) {
            for (item in spokenLanguageInfo) {
                language = language + item.name!! + "\n"
            }
        }
        return language
    }

    fun showCoworker(context: Context): String {
        return if (coworkerStatus == 1) {
            context.getString(R.string.yes)
        } else {
            context.getString(R.string.no)
        }
    }

    fun displayFamilyMembers(): String {
        return if (jobDetail?.head_line != null) {
            jobDetail.head_line
        } else {
            ""
        }

    }


    fun showValues(context: Context): String {
        val helper: String = if (roleId != null && roleId == 1) {
            context.resources.getString(R.string.domestic) + " " + context.resources.getString(R.string.helper)
        } else {
            context.resources.getString(R.string.driver)
        }
        return helper
    }

}

@Serializable
class JobDetailsItem : BaseModel() {

    @SerialName("icon")
    val icon: String? = null

    @SerialName("head_line")
    val head_line: String? = null
}









