package ai.maidmatch.models

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import android.content.Context
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.databinding.ObservableBoolean
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class WorkerProfileResponse : BaseModel() {

   @SerialName("education")
    val education: MyItem? = null

    @SerialName("flow_type")
    val flowType: String? = null

    @SerialName("open_to_working_in")
    val openToWork: String? = null

    @SerialName("contract_status")
    val contractStatus: MyItem? = null

    @SerialName("active_contract")
    val activeContract: Int? = null

    @SerialName("processing_contract")
    val processingContract: Int? = null

    @SerialName("terminated_reason")
    val terminated_reason: Int? = null

    @SerialName("day_off")
    val dayOff: MyItem? = null

    @SerialName("language")
    val language: String? = null


    @SerialName("job_status")
    val job_status: Int? = null

    @SerialName("type")
    val type: Int? = null

    @SerialName("experience")
    val experience: List<ExperienceItem> = emptyList()

    @SerialName("passport_expiry_date")
    val passportExpiryDate: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("care_newborn")
    val careNewborn: Int? = null

    @SerialName("care_elderly")
    val careElderly: Int? = null

    @SerialName("share_work")
    val shareWork: Int? = null

    @SerialName("college_study")
    val collegeStudy: String? = null

    @SerialName("height")
    val height: MyItem? = null

    @SerialName("current_location")
    val currentLocation: String? = null

    @SerialName("current_location_info")
    val currentLocationInfo: MyItem? = null

    @SerialName("weight")
    val weight: Int? = null

    @SerialName("interview_day")
    val interviewDay: String? = null

    @SerialName("oldest_child_age")
    val oldestChildAge: Int? = null

    @SerialName("interview_day_info")
    val interviewDayInfo: List<MyItem> = emptyList()

    @SerialName("nationality")
    val nationality: MyItem? = null

    @SerialName("user_id")
    val userId: Int? = null

    @SerialName("name")
    val name: String? = null

    @SerialName("surname")
    val surname: String? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("weight_measurement")
    val weightMeasurement: String? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("care_disability")
    val careDisability: Int? = null

    @SerialName("special_course_info")
    val specialCourseInfo: List<MyItem> = emptyList()

    @SerialName("role")
    val role: MyItem? = null

    @SerialName("gender")
    val gender: MyItem? = null

    @SerialName("college_name")
    val collegeName: String? = null

    @SerialName("date_of_birth")
    val dateOfBirth: String? = null

    @SerialName("children_count")
    val childrenCount: Int? = null

    @SerialName("additional")
    val additional: String? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("valid_passport")
    val validPassport: Int? = null

    @SerialName("anything")
    val anything: String? = null

    @SerialName("spoken_language")
    var spokenLanguage: String? = null

    @SerialName("language_info")
    val languageInfo: List<MyItem> = emptyList()

    @SerialName("reference_letter")
    val referenceLetter: Int? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("share_room")
    val shareRoom: Int? = null

    @SerialName("skill")
    var skill: List<MyItem> = emptyList()

    @SerialName("special_course")
    val specialCourse: String? = null

    @SerialName("cooking")
    val cooking: List<MyItem> = emptyList()

    @SerialName("age_of_elder")
    var ageOfElder: Int? = null

    @SerialName("household_chores_id")
    val houseHoldIds: String? = null

    @SerialName("elderly_care_duty_ids")
    val elderlyCareIds: String? = null

    @SerialName("child_care_duty_ids")
    val childCareDutiesIds: String? = null

    @SerialName("child_care_age_ids")
    val childCareAgeIds: String? = null

    @SerialName("household_chores_id_info")
    val houseHold: List<MyItem> = emptyList()

    @SerialName("elderly_care_duty_ids_info")
    val elderlyCare: List<MyItem> = emptyList()

    @SerialName("child_care_duty_ids_info")
    val childCareDuties: List<MyItem> = emptyList()

    @SerialName("preferred_interview_locations_info")
    val preferredInterviewLocationsInfo: List<MyItem> = emptyList()

    @SerialName("work_experience")
    val workExperience: MyItem? = null

    @SerialName("oldest_child_age_info")
    val oldestChildAgeInfo: MyItem? = null

    @SerialName("siblings_count")
    val siblingsCount: Int? = null

    @SerialName("religion")
    val religion: MyItem? = null

    @SerialName("preferred_interview_locations")
    val preferredInterviewLocations: String? = null

    @SerialName("visa_expiry_date")
    val visaExpiryDate: String? = null

    @SerialName("early_release_date")
    val earlyReleaseDate: String? = null
    @SerialName("earliest_can_start_date")
    val earliest_can_start_date: String? = null


    @SerialName("expect_released_early")
    val exceptReleasedEarly: Int? = null

    @SerialName("marital_status")
    val maritalStatus: MyItem? = null

    @SerialName("step")
    val step: Int? = null

    @SerialName("age")
    val age: Int? = null

    @SerialName("update_dob_count")
    val updateDobCount: Int? = null

    @SerialName("worker_status_info")
    val workerStatusInfo: WorkerStatusInfo? = null

    @SerialName("social_disconnect")
    val socialDisconnect: Boolean? = null

    @SerialName("employer_name")
    val employerName: String? = null

    @Contextual
    val isElderExpanded = ObservableBoolean(false)
    @Contextual
    val isHouseholdExpanded = ObservableBoolean(false)
    @Contextual
    val isChildCareExpanded = ObservableBoolean(false)

    fun showName(): String {
        var fullName = ""
        fullName = "$name $surname"

        return fullName
    }
    fun isOverseasWorker(): Boolean {
        if(currentLocationInfo != null || (validPassport != null && validPassport == 1)) {
            return !(currentLocationInfo?.countryCodeName == "HK" || currentLocationInfo?.countryCodeName == "MO")
        }
        return false
    }

    fun showValidPassport(context: Context): String {
        if(currentLocationInfo != null) {
            if (currentLocationInfo.countryCodeName.equals("HK") || currentLocationInfo.countryCodeName.equals("MO") ) {
                return  context.resources.getString(R.string.no)
            } else if(validPassport != null && validPassport == 1){
               return context.resources.getString(R.string.yes)
            }
        }
        return context.resources.getString(R.string.no)
    }

    fun showWeight(context: Context): String {
         /*if (weightMeasurement != null && weightMeasurement == "1") {*/
        return     weight.toString() + " " + context.getString(R.string.kg)
      /*  } else {
            weight.toString() + " " + context.getString(R.string.lb)
        }*/

    }


    fun showFamily(): String {
        return siblingsCount?.toString() ?: "1"
    }

    fun oldestChild(): String? {
        return if (oldestChildAgeInfo != null) {
            oldestChildAgeInfo.name
        } else {
            ""
        }
    }
    fun showDob(): String {
     return  DateTimeUtils.getDobMyProfile(dateOfBirth,
         Constants.DATE_FORMAT_yyyy_mm_dd,
         Constants.DATE_FORMAT_dd_MM_yyyy)
    }
    fun showLanguage(): String {
        var name = ""
        for (item in languageInfo) {
            name = name + item.name + ", "
        }
        if (name.isNotEmpty()) {
            name = name.dropLast(2)
        }
        return name
    }
    fun showCurrentContract(): Boolean {
        for (item in experience) {
             if(item.current_contract ==1)
                 return true
        }
        return false
    }
    fun currentContractDetails(context: Context): String {
        var currentContract = ""
        for (item in experience) {
            if(item.current_contract ==1) {
                currentContract = if(item.workerRole==null) {
                    context.getString(R.string.hong_kong)
                } else if( item.workLocation!=null) {
                    item.workLocation.name!!
                }else{
                    context.getString(R.string.hong_kong)
                }

                var startEndDate = ""

                val start = item.startDate?.takeIf { it.isNotBlank() }

                var end = item.endDate?.takeIf { it.isNotBlank() }
                if(item.contract_status==1){
                    end = item.visa_expiry_date?.takeIf { it.isNotBlank() }
                }
                if (start != null || end != null) {

                    var inputFormat = Constants.DATE_FORMAT_yyyy_mm_dd
                    if (start?.length == 7 || end?.length == 7) {
                        inputFormat = Constants.DATE_FORMAT_YYYY_MM
                    }

                    val formattedStart = start?.let {
                        DateTimeUtils.getDateFromUTCString(
                            it,
                            inputFormat,
                            Constants.DATE_FORMAT_MMMM_YYYY
                        )
                    }

                    val formattedEnd = end?.let {
                        DateTimeUtils.getDateFromUTCString(
                            it,
                            inputFormat,
                            Constants.DATE_FORMAT_MMMM_YYYY
                        )
                    }
                    startEndDate = "${formattedStart ?: ""} - ${formattedEnd ?: ""}"
                }
                return if (startEndDate.isNotEmpty())
                    "$currentContract\n$startEndDate"
                else
                    currentContract
            }
        }

        return context.getString(R.string.hong_kong)
    }
    fun showPreferredInterviewLocation(context: Context): String {

        var name = ""
        for (item in preferredInterviewLocationsInfo) {
            name = name + item.name + ", "
        }
        name = if (name.isNotEmpty()) {
            name.dropLast(2)
        }else{
            context.getString(R.string.no_preference)
        }
        return name
    }

    fun showCooking(): String {
        var name = ""
        for (item in cooking) {
            name = name + item.name + ", "
        }
        if (name.isNotEmpty()) {
            name = name.dropLast(2)
        }
        return name
    }


    fun showHouseHoldForDisplay(expanded: Boolean): String {
        return if (expanded) {
            houseHold.joinToString("\n") { it.name ?: "" }
        } else {
            houseHold.joinToString(", ") { it.name ?: "" }
        }
    }

    fun showElderlyForDisplay(expanded: Boolean): String {
        return if (expanded) {
            elderlyCare.joinToString("\n") { it.name ?: "" }
        } else {
            elderlyCare.joinToString(", ") { it.name ?: "" }
        }
    }
    fun showChildCareForDisplay(expanded: Boolean): String {
        return if (expanded) {
            childCareDuties.joinToString("\n") { it.name ?: "" }
        } else {
            childCareDuties.joinToString(", ") { it.name ?: "" }
        }
    }
    fun showCookingText(): Boolean {
        var isCooking = false
        for (item in skill) {
            if (item.id == 10) {
                isCooking = true
            }
        }
        return isCooking
    }

    fun showBabyChildToddlerText(): Boolean {
        var isBabyCare = false
        for (item in skill) {
            if (item.id == 1 || item.id ==2 || item.id ==3) {
                isBabyCare = true
            }
        }
        return isBabyCare
    }
    fun showElderlyText(): Boolean {
        var isElderly = false
        for (item in skill) {
            if (item.id == 5) {
                isElderly = true
            }
        }
        return isElderly
    }

    fun showSpecialCourse(context: Context): String {
        var name = ""
        for (item in specialCourseInfo) {
            name = name + item.name + ", "
        }
        name = if (name.isNotEmpty()) {
            name.dropLast(2)
        }else{
            context.getString(R.string.none)
        }
        return name
    }

    fun showInterviewOn(): String {
        var name = ""
        for (item in interviewDayInfo) {
            name = name + item.name + ", "
        }
        if (name.isNotEmpty()) {
            name = name.dropLast(2)
        }
        return name
    }

    fun showSkill(context: Context): String {
        var name = ""
        for (item in skill) {
            name = if (item.name!!.contains("|")) {
                name + item.name!!.split("|")[0] + ", "
            } else {
                name + item.name + ", "
            }
        }
        if (name.isNotEmpty()) {
            name = name.dropLast(2)
        }else if(role?.id==2){
            name = context.getString(R.string.driving)
        }
        return name
    }

    fun showValues(type: Int, context: Context): String {
        return when (type) {
            1 -> {
                context.resources.getString(R.string.yes)
            }
            0 -> {
                context.resources.getString(R.string.no)
            }
            2 -> {
                context.resources.getString(R.string.consider)
            }
            else -> ""
        }
    }
}

@Serializable
class ExperienceItem : BaseModel() {
    
    var work_country_name: String? = null
    
    @SerialName("work_country_code_name")
    var work_country_id: String? = null

    @SerialName("current_contract")
    var current_contract: Int? = null

    @SerialName("work_country_id")
    var work_country_id_val: Int? = null
    
    @SerialName("experience_id")
    var experience_id: Int? = null
    
    @SerialName("id")
    var id: Int? = null
    
    @SerialName("domestic_experience")
    var domestic_experience: Boolean? = null
    
    @SerialName("family_size")
    var family_size: Int? = null
    
    @SerialName("district_id")
    var district_id: Int? = null
    
    @SerialName("contract_end_date")
    var contract_end_date: String? = null
    
    @SerialName("visa_expiry_date")
    var visa_expiry_date: String? = null
    
    @SerialName("expect_released_early")
    var exceptReleasedEarly: Int? = null
    
    @SerialName("early_release_date")
    var earlyReleaseDate: String? = null

    @SerialName("terminated_reason")
    var terminated_reason: String? = null

    @SerialName("contract_status")
    var contract_status: Int? = null
    
    @SerialName("contract_status_info")
    val contractStatusInfo: MyItem? = null

    @SerialName("terminated_reason_info")
    val terminated_reason_info: MyItem? = null

    @SerialName("employer_nationality")
    var employer_nationality: Int? = null
    
    @SerialName("experience_worker_role")
    var experience_worker_role : Int? = null
    
    @SerialName("main_duties")
    var main_duties: ArrayList<Int>? = null
    
    @SerialName("spoken_language")
    var spoken_language: String? = null

    var action: String = "edit"
    
    @SerialName("cooking")
    var cooking: String? = null
    
    @SerialName("end_date")
    var endDate: String? = null
    
    @SerialName("reason")
    val reason: String? = null
    
    @SerialName("created_at")
    val createdAt: String? = null
    
    @SerialName("work_location")
    val workLocation: MyItem? = null
    
    @SerialName("spoken_language_info")
    val spokenLanguageInfo: List<MyItem>? = null
    
    @SerialName("updated_at")
    val updatedAt: String? = null
    
    @SerialName("worker_role")
    var workerRole:  MyItem? = null
    
    @SerialName("start_date")
    var startDate: String? = null

    @SerialName("house_size")
    var houseSize: Int? = null
    
    @SerialName("employer_nationality_info")
    val employerNationalityInfo: MyItem? = null
    
    @SerialName("leaving_reason_info")
    val leavingReasonInfo: MyItem? = null
    
    @SerialName("worker_id")
    val workerId: Int? = null
    
    @SerialName("district")
    val district: MyItem? = null
    
    @SerialName("duty")
    val duty: ArrayList<DutyItem>? = null
    
    var isLast: Boolean = false
    
    var count: Int = 1
    
    var totalCount:Int = 1
    
    @SerialName("currentLocation")
    var currentLocation: MyItem? = null
    
    @SerialName("role")
    var role: MyItem? = null

    @SerialName("shift_type")
    var shiftType: String? = null

    fun showRoleExpValues(context: Context): String {
      /*  var helper = ""

        when {
            experience_worker_role != null && experience_worker_role == 1 -> {
                helper=  context.resources.getString(R.string.domestic) + " " + context.resources.getString(R.string.helper)
            }
            experience_worker_role != null && experience_worker_role == 2 -> {
                helper = context.resources.getString(R.string.driver)
            }
        }*/
        var startEndDate =""
        if(startDate!=null && endDate!=null) {

            var inputFormat =Constants.DATE_FORMAT_yyyy_mm_dd
            if(startDate?.length==7){
                inputFormat =  Constants.DATE_FORMAT_YYYY_MM
            }
            if(endDate?.length==7){
                inputFormat =  Constants.DATE_FORMAT_YYYY_MM
            }

            startEndDate = DateTimeUtils.getDateFromUTCString(
                startDate,
                inputFormat,
                Constants.DATE_FORMAT_MMMM_YYYY
            ) + " - " +
                            DateTimeUtils.getDateFromUTCString(
                        endDate,
                                inputFormat,
                        Constants.DATE_FORMAT_MMMM_YYYY
                    )
        }
        if(workLocation!=null)
            return  workLocation.name + "\n"+startEndDate
        else if(work_country_name!=null)
            return "$work_country_name\n$startEndDate"

        return ""
    }
    fun showRoleExpHasValues(context: Context): Int {
        var workExpLength:Int
        var helper = ""

        when {
            experience_worker_role != null && experience_worker_role == 1 -> {
                helper=  context.resources.getString(R.string.domestic) + " " + context.resources.getString(R.string.helper)
            }
            experience_worker_role != null && experience_worker_role == 2 -> {
                helper = context.resources.getString(R.string.driver)
            }
        }
        var startEndDate =""
        if(startDate!=null && endDate!=null) {
            var inputFormat =Constants.DATE_FORMAT_yyyy_mm_dd
            if(startDate!!.length == 7 ){
                inputFormat =  Constants.DATE_FORMAT_YYYY_MM
            }
            if(endDate!!.length == 7){
                inputFormat =  Constants.DATE_FORMAT_YYYY_MM
            }
            startEndDate = DateTimeUtils.getDateFromUTCString(
                startDate,
                inputFormat,
                Constants.DATE_FORMAT_MMMM_YYYY
            ) + " - " +
                    DateTimeUtils.getDateFromUTCString(
                        endDate,
                        inputFormat,
                        Constants.DATE_FORMAT_dd_MM_yyyy
                    )
        }

        workExpLength =  helper.length
        workExpLength+=  startEndDate.length
        return workExpLength
    }
    fun showValues(context: Context): String {
        var helper = ""
        when {
            workerRole != null && workerRole!!.id == 1 -> {
                helper=  context.resources.getString(R.string.domestic) + " " + context.resources.getString(R.string.helper)
            }
            workerRole != null && workerRole!!.id == 2 -> {
                helper = context.resources.getString(R.string.driver)
            }
        }
        if(workLocation!=null)
            return helper + ", " + workLocation.name

        return helper
    }

    fun showDistrict(): String {
         var districtName = "N/A"
        if(district!=null){
            districtName = district.name.toString()
        }

        return districtName
    }
    fun showDateValues(context: Context): String {
        var inputFormat =Constants.DATE_FORMAT_yyyy_mm_dd
        if(startDate?.length==7){
            inputFormat =  Constants.DATE_FORMAT_YYYY_MM
        }

    return  DateTimeUtils.getDateFromUTCString(startDate,
        inputFormat,
            Constants.DATE_FORMAT_MMMM_YYYY)+" - "+
            DateTimeUtils.getDateFromUTCString(endDate,
                inputFormat,
            Constants.DATE_FORMAT_MMMM_YYYY)
    }

    fun showCount(context: Context): String {
        return context.resources.getString(R.string.work_experience) + " " + count
    }

    fun showLanguage(): String {
        val contract = ArrayList<String>()
        var spokenLanguageCommaSeparated=""
        if (!spokenLanguageInfo.isNullOrEmpty()) {
            for (item in spokenLanguageInfo) {
                contract.add(item.name!!)
            }
            spokenLanguageCommaSeparated = contract.joinToString(separator = ", ")
        }
        return spokenLanguageCommaSeparated
    }

    fun showIcon(context: Context): Drawable? {
        return if (isLast) {
            ContextCompat.getDrawable(context, R.drawable.ic_add_ring_fill)
        } else {
            ContextCompat.getDrawable(context, R.drawable.ic_expand_down_light)
        }
    }

    fun showReasonLeaving(): String {
        return if (leavingReasonInfo != null) {
            leavingReasonInfo.name!!.replace("|", " ")
        } else {
            ""
        }

    }
}
@Serializable
class DutyItem : BaseModel() {

    @SerialName("worker_id")
    val worker_id: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("duty_id")
    val duty_id: Int? = null

    @SerialName("duty")
    val duty: RolesResponse? = null
}
@Serializable
class MyItem : BaseModel() {

    @SerialName("country_code")
    var countryCodeName: String? = null

    @SerialName("code")
    var countryCode: String? = null

    @SerialName("name")
    var name: String? = null

    @SerialName("branch_name")
    var branchName: String? = ""

    @SerialName("branch_address")
    var branchAddress: String? = null

    @SerialName("branch_google_map_link")
    var branch_google_map_link: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("agency_name")
    val agency_name: String? = null

    @SerialName("item")
    val item: String? = null

    @SerialName("agency_license")
    val agency_license: String? = null

    @SerialName("cm_height")
    val cm_height: String? = null

    fun showName(): String? {
        return if(name!!.isEmpty()) {
            name
        }else if (name!!.contains("|")) {
            name!!.split("|")[0] + " " + name!!.split("|")[1]
        } else {
            name
        }
    }
}

@Serializable
class ApplicantViewItem : BaseModel() {

    @SerialName("name")
    val name: String? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("worker_id")
    val workerId: Int? = null

    @SerialName("action")
    val action: String? = null

    @SerialName("is_pop_up_shown_in_app")
    val is_pop_up_shown_in_app: Int? = null

    @SerialName("job_stage_id")
    val jobStageId: Int? = null

    @SerialName("id")
    val id: Int? = null

}