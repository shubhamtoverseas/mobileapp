package ai.maidmatch.models
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class LoginResponse : BaseModel() {

    @SerialName("user_id")
    val user_id: Int? = null
    @SerialName("nationality")
    val nationality: Int? = null
    @SerialName("step")
    val step: Int? = null
    @SerialName("current_location")
    val currentLocation: Int? = null
    @SerialName("country_code_name")
    val countryCodeName: String? = null
    @SerialName("name")
    val name: String? = null
    @SerialName("create_password")
    val create_password: Boolean? = null
    @SerialName("password_required")
    val passwordRequired: Boolean? = null
    @SerialName("mobile_update")
    val mobileUpdate: Boolean? = null

    @SerialName("otp_token")
    val otpToken: String? = null
    @SerialName("notification_status")
    val notificationStatus: Int? = null
    @SerialName("created_at")
    val createdAt: String? = null
    @SerialName("language")
    val language: String? = null// changed from Any? to String? for simplicity
    @SerialName("overseas_user_appoved")
    val overseasUserApproved: Int? = null
    @SerialName("language_id")
    val languageId: Int? = null

    @SerialName("experience")
    val experience: List<ExperienceItem> = emptyList()
    @SerialName("social_type")
    val socialType: String? = null
    @SerialName("updated_at")
    val updatedAt: String? = null
    @SerialName("role_id")
    val roleId: Int? = null
    @SerialName("role")
    val role: Int? = null
    @SerialName("updated_by")
    val updatedBy: Int? = null
    @SerialName("employer")
    val employer: EmployeeItem? = null
    @SerialName("id")
    val id: Int? = null



    @SerialName("image")
    val image: String? = null


    @SerialName("country_code")
    val countryCode: String? = null
    @SerialName("mobile_verified")
    val mobileVerified: Int? = null
    @SerialName("mobile_number")
    val mobileNumber: String? = null
    @SerialName("email")
    val email: String? = null
    @SerialName("status")
    val status: Int? = null
    @SerialName("type")
    val type: String? = null
    @SerialName("total_count")
    val total_count: Int? = null
    @SerialName("token")
    val token: String? = null
    @SerialName("profile_complete")
    val profileComplete: Int? = null
    @SerialName("worker")
    val worker: WorkerItem? = null
    @SerialName("surname")
    val surname: String? = null
    @SerialName("house_size")
    val houseSize: Int? = null
    @SerialName("flexible_start_date_info")
    val flexibleStartDateInfo: MyItem? = null

    @SerialName("job")
    val job: JobItem? = null
}
@Serializable
class WorkerItem : BaseModel() {
    @SerialName("earliest_can_start_date")
    val earliest_can_start_date: String? = null

    @SerialName("status")
    val profileStatus: Int? = null

    @SerialName("registration_type")
    val registrationType: String? = null

    @SerialName("agency_details")
    val agencyDetails: MyItem? = null

    @SerialName("spoken_language")
    val spokenLanguage: String? = null

    @SerialName("education")
    val education: Int? = null

    @SerialName("end_date")
    var endDate: String? = null

    @SerialName("contract_status")
    var contractStatus: Int? = null

    @SerialName("day_off")
    val dayOff: Int? = null

    @SerialName("language")
    val language: String? = null

    @SerialName("country_code_name")
    val countryCodeName: String? = null

    @SerialName("image")
    var image: String? = null

    @SerialName("type")
    val type: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("care_newborn")
    val careNewborn: Int? = null

    @SerialName("share_work")
    val shareWork: Int? = null

    @SerialName("college_study")
    val collegeStudy: String? = null

    @SerialName("height")
    val height: Int? = null

    @SerialName("weight")
    val weight: Int? = null

    @SerialName("interview_day")
    val interviewDay: String? = null

    @SerialName("oldest_child_age")
    val oldestChildAge: Int? = null

    @SerialName("nationality")
    val nationality: Int? = null

    @SerialName("user_id")
    val userId: Int? = null

    @SerialName("name")
    var name: String? = null

    @SerialName("open_to_working_in")
    var open_to_working_in: String? = null

    @SerialName("surname")
    var surname: String? = null

    @SerialName("interested_in")
    val interestedIn: String? = null

    @SerialName("care_disability")
    val careDisability: Int? = null

    @SerialName("role")
    val role: Int? = null

    @SerialName("gender")
    var gender: Int? = null

    @SerialName("worker_id")
    val workerId: Int? = null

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

    @SerialName("anything")
    val anything: String? = null


    @SerialName("reference_letter")
    val referenceLetter: Int? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("share_room")
    val shareRoom: Int? = null

    @SerialName("special_course")
    val specialCourse: String? = null

    @SerialName("work_experience")
    var workExperience: Int? = null

    @SerialName("siblings_count")
    val siblingsCount: Int? = null

    @SerialName("religion")
    val religion: Int? = null

    @SerialName("preferred_interview_locations")
    val preferredInterviewLocations: String? = null

    @SerialName("visa_expiry_date")
    var visaExpiryDate: String? = null


    @SerialName("marital_status")
    val maritalStatus: Int? = null

    @SerialName("step")
    val step: Int? = null

    @SerialName("current_location")
    val currentLocation: Int? = null

    @SerialName("current_location_info")
    val currentLocationInfo: MyItem? = null

    @SerialName("age")
    var age: Int? = null

    @SerialName("domestic_experience")
    val domesticExperience: Int? = null

    @SerialName("age_of_elder")
    val ageOfElder: Int? = null

    @SerialName("skills")
    val skills: String? = null

    @SerialName("child_care_age_ids")
    val childCareAgeIds: String? = null

    @SerialName("child_care_duty_ids")
    val childCareDutyIds: String? = null

    @SerialName("elderly_care_duty_ids")
    val elderlyCareDutyIds: String? = null

    @SerialName("household_chores_id")
    val householdChoresId: String? = null

    @SerialName("cooking")
    val cooking: List<RolesResponse> = emptyList()

    @SerialName("skill")
    val skill: List<SkillItem> = emptyList()

    @SerialName("experience")
    var experience: List<ExperienceItem> = emptyList()

    @SerialName("except_released_early")
    val exceptReleasedEarly: Int? = null

    @SerialName("early_release_date")
    var earlyReleaseDate: String? = null

    @SerialName("nationality_info")
    var nationalityInfo: MyItem? = null

    @SerialName("staff")
    val staff: StaffItem? = null


    fun showAgeWithCity(): String {
        return if (nationalityInfo != null) {
            "${age ?: ""}, ${nationalityInfo!!.name}"
        } else {
            ""
        }
    }
}
@Serializable
class StaffItem : BaseModel() {

    @SerialName("image")
    var staffImage: String? = null

    @SerialName("user_id")
    var userId: Int? = null



    @SerialName("last_name")
    var surname: String? = null

     @SerialName("interview_location")
    var interviewLocation: InterviewLocation? = null

    @SerialName("first_name")
    var name: String? = null

    @SerialName("location")
    val location: Int? = null

    @SerialName("id")
    val id: Int? = null
}
@Serializable
class WorkerStatusInfo : BaseModel() {
    @SerialName("worker_status")
    val workerStatus: String? = null
    @SerialName("title")
    val title: String? = null

    @SerialName("message")
    val message: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("image")
    val image: String? = null
    @SerialName("overseas_user_appoved")
    val overseas_user_appoved: Int? = null

    @SerialName("image_missing")
    val image_missing: Int? = null

    @SerialName("is_visa_expired")
    val is_visa_expired: Int? = null

    @SerialName("is_contract_expired")
    val is_contract_expired: Int? = null

    @SerialName("is_incomplete_profile")
    val is_incomplete_profile: Int? = null

    @SerialName("is_pending_interview")
    val is_pending_interview: Int? = null
}
@Serializable
class SkillItem : BaseModel() {
    @SerialName("worker_id")
    val workerId: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("name")
    val name: String? = null
}
@Serializable
data class EmployeeItem(
  @SerialName("office_location_info")
  val officeLocationInfo: MyItem? = null,

   @SerialName("surname")
    var surname: String? = null,

   @SerialName("house_size")
    val houseSize: Int? = null,

   @SerialName("name")
    var name: String? = null,

   @SerialName("job")
    var job: JobItem? = null,

   @SerialName("nationality_info")
    val nationalityInfo: MyItem? = null,

   @SerialName("district_info")
    val districtInfo: MyItem? = null,

   @SerialName("location_info")
    val locationInfo: MyItem? = null,

   @SerialName("image")
    val image: String? = null,

   @SerialName("adults_count")
    val adultsCount: Int? = null,

   @SerialName("reference_id")
    val referenceId: String? = null,

   @SerialName("elderly_count")
    val elderlyCount: Int? = null,

   @SerialName("created_at")
    val createdAt: String? = null,

   @SerialName("device_type")
    val deviceType: Int? = null,

   @SerialName("title")
    val title: String? = null,

   @SerialName("chinese_name")
    val chineseName: String? = null,

   @SerialName("employer_country_code_name")
    val nationality: String? = null,

   @SerialName("kids_count")
    val kidsCount: Int? = null,

   @SerialName("updated_at")
    val updatedAt: String? = null,

   @SerialName("user_id")
    val userId: Int? = null,

   @SerialName("location")
    val location: Int? = null,

   @SerialName("daytime_country_code")
    val daytimeCountryCode: String? = null,

   @SerialName("district")
    val district: Int? = null,

   @SerialName("office_location")
    val officeLocation: Int? = null,

   @SerialName("id")
    val id: Int? = null,

   @SerialName("spoken_language")
    val spokenLanguage: String? = null,

   @SerialName("daytime_number")
    val daytimeNumber: String? = null,

   @SerialName("whatsapp_number")
    val whatsappNumber: String? = null,

   @SerialName("whatsapp_country_code")
   val whatsappCountryCode: String? = null,

   @SerialName("cs_owner_info")
   val csOwnerInfo: StaffItem? = null
) : BaseModel()

@Serializable
data class JobItem(
    @SerialName("education")
    val education: String? = null,

    @SerialName("helper_accommadation")
    var helperAccommadation: String? = null,

    @SerialName("reference_id")
    val referenceId: String? = null,

    @SerialName("contract_status")
    val contractStatus: String? = null,

    @SerialName("day_off")
    var dayOff: String? = null,

    @SerialName("salary_currency")
    val salaryCurrency: String? = null,

    @SerialName("device_type")
    val deviceType: Int? = null,

    @SerialName("skills")
    val skills: String? = null,

    @SerialName("role_id")
    val roleId: Int? = null,

    @SerialName("min_salary")
    val minSalary: Int? = null,

    @SerialName("id")
    val id: Int? = null,

    @SerialName("employer_nationality")
    val employerNationality: Int? = null,

    @SerialName("employer_id")
    val employerId: Int? = null,

    @SerialName("current_location")
    val currentLocation: String? = null,

    @SerialName("care_elderly_count")
    val careElderlyCount: Int? = null,

    @SerialName("step_complete")
    val stepComplete: Int? = null,

    @SerialName("created_by")
    val createdBy: Int? = null,

    @SerialName("care_adults_count")
    val careAdultsCount: Int? = null,

    @SerialName("care_kids_count")
    val careKidsCount: Int? = null,

    @SerialName("helper_nationality")
    val helperNationality: String? = null,

    @SerialName("district")
    val district: Int? = null,

    @SerialName("interview_time")
    val interview_time: String? = null,

    @SerialName("spoken_language")
    val spokenLanguage: String? = null,

    @SerialName("status")
    val status: Int? = null,

    @SerialName("special_course_info")
    val specialCourseInfo: List<MyItem?> = emptyList(),
    @SerialName("helper_accommadation_info")
    val helper_accommadation_info: MyItem? = null,

    @SerialName("role")
    val role: MyItem? = null,

    @SerialName("interview_date")
    val interviewDate: String? = null,

    @SerialName("salary_bonus")
    var salaryBonus: Int? = null,

    @SerialName("additional")
    val additional: String? = null,

    @SerialName("created_at")
    val createdAt: String? = null,

    @SerialName("asap")
    val asap: Int? = null,

    @SerialName("kids_info")
    val kidsInfo: List<MyItem?> = emptyList(),

    @SerialName("need_job_pet")
    val needJobPet: List<PetItem> = emptyList(),

    @SerialName("having_siblings")
    val havingSiblings: Int? = null,

    @SerialName("updated_at")
    val updatedAt: String? = null,

    @SerialName("helper_nationality_info")
    val helperNationalityInfo: List<MyItem?> = emptyList(),

    @SerialName("having_children")
    val havingChildren: Int? = null,

    @SerialName("higher_salary")
    var higherSalary: Int? = null,

    @SerialName("skill")
    val skill: List<SkillItem>? = null,

    @SerialName("responsibilities")
    val responsibilities: ArrayList<SkillItem>? = null,

    @SerialName("elderly_info")
    val elderlyInfo: List<MyItem?> = emptyList(),

    @SerialName("special_course")
    val specialCourse: String? = null,

    @SerialName("fixed_salary")
    val fixedSalary: Int? = null,

    @SerialName("cooking_info")
    val cooking: ArrayList<RolesResponse>? = null,

    @SerialName("overseas_exp")
    val overseasExp: Int? = null,

    @SerialName("start_date")
    val startDate: String? = null,

    @SerialName("religion")
    val religion: Int? = null,

    @SerialName("marital_status")
    val maritalStatus: Int? = null,

    @SerialName("step")
    var step: Int? = null,

    @SerialName("min_age")
    val minAge: Int? = null,

    @SerialName("size_of_home")
    val sizeOfHome: String? = null,

    @SerialName("nationality")
    val nationality: Int? = null,

    @SerialName("user_id")
    val userId: Int? = null,

    @SerialName("name")
    val name: String? = null,

    @SerialName("age")
    val age: Int? = null,

    @SerialName("nationality_info")
    val nationalityInfo: MyItem? = null,

    @SerialName("education_info")
    val educationInfo: MyItem? = null,

    @SerialName("staff")
    val staff: StaffItem? = null,

    @SerialName("employer")
    val employerForStaffItem: EmployeeItem? = null
) : BaseModel()


@Serializable
data class PetItem(
   @SerialName("id") var id: Int? = null,
   @SerialName("job_id") val jobId: Int? = null,
   @SerialName("pet_id") val petId: Int? = null,
   @SerialName("count") var count: Int? = null,
   @SerialName("name") var name: String? = null,
   @SerialName("value") var value: String? = null,
   @SerialName("pet") var pet: MyItem? = null,
   @SerialName("count_info") var countInfo: MyItem? = null
) : BaseModel()



