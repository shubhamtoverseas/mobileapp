package ai.maidmatch.api.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class JobRequest  {

    @SerialName("job_id")
    var jobId: Int? = null

    @SerialName("helper_accommadation")
    var helperAccommodation: Int? = null

    @SerialName("all_fields")
    var allFields: Int? = 1

    @SerialName("salary_bonus")
    var salaryBonus: Int? = null

    @SerialName("is_closed_active")
    var isClosedActive: Int? = null

    @SerialName("contract_status")
    var contractStatus: Int? = null

    @SerialName("day_off")
    var dayOff: Int? = null

    @SerialName("additional")
    val additional: String? = null

    @SerialName("type")
    var type: String? = null

    @SerialName("asap")
    var asap: Int? = null

    @SerialName("detailed_description")
    var aboutMe: String? = ""


    @SerialName("skills")
    var skills: ArrayList<Int>? = null

    @SerialName("other_skills")
    var otherSkills: ArrayList<Int>? = null

    @SerialName("role_id")
    var roleId: Int? = null

    @SerialName("higher_salary")
    var higherSalary: Int? =null

    @SerialName("min_salary")
    var minSalary: Int? = null

    @SerialName("education")
    var education: Int? = null

    @SerialName("college_name")
    var collegeName: String? = null

    @SerialName("college_study")
    var collegeStudy: String? = null

    @SerialName("special_course")
    var specialCourse: String? = null

    @SerialName("cooking")
    var cooking: List<Int>? = null

    @SerialName("fixed_salary")
    var fixedSalary: Int? = null

    @SerialName("overseas_exp")
    var overseasExp: Int? = null

    @SerialName("start_date")
    var startDate: String? = null

    @SerialName("current_location")
    var currentLocation: List<Int>? = null

    @SerialName("expected_salary")
    var expectedSalary: Int? = null

    @SerialName("coworker_status")
    var coworkerStatus: Int? = null


    @SerialName("max_salary")
    var maxSalary: Int? = null

    @SerialName("helper_nationality")
    var helperNationality: ArrayList<Int>? = null

    @SerialName("flexible_start_date")
    var flexibleStartDate: Int? = null

    @SerialName("nationality")
    var nationality: Int? = null

    @SerialName("spoken_language")
    var spokenLanguage: String? = null

    @SerialName("employer_district")
    var employerDistrict: Int? = null

    @SerialName("house_size")
    var houseSize: Int? = null

    @SerialName("location")
    var location: Int? = null

}

