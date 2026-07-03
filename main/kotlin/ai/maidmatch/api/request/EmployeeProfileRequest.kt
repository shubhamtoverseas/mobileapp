package ai.maidmatch.api.request

import ai.maidmatch.models.BaseModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class EmployeeProfileRequest : BaseModel() {
   @SerialName("step")
    var step: Int? = null
     @SerialName("role_id")
    var roleId: Int? = null

   @SerialName("spoken_language")
    var spokenLanguage: String? = null

   @SerialName("helper_nationality")
    var helperNationality: String? = null

   @SerialName("overseas_exp")
    var overseasExp: Int? = null

   @SerialName("current_location")
    var currentLocation: String? = null

   @SerialName("contract_status")
    var contractStatus: Int? = null

   @SerialName("skills")
    var skills: String? = null

   @SerialName("other_skills")
    var otherSkills: String? = null

   @SerialName("special_course")
    var specialCourse: String? = null

   @SerialName("cooking")
    var cooking: String? = null

   @SerialName("education")
    var education: String? = null

   @SerialName("id")
    var id: Int? = null

   @SerialName("surname")
    var surname: String? = null

   @SerialName("name")
    var name: String? = null

   @SerialName("employer_nationality")
    var nationality: Int? = null

   @SerialName("employer_district")
    var employerDistrict: Int? = null

   @SerialName("house_size")
    var houseSize: Int? = null

   @SerialName("helper_accommadation")
    var helperAccommadation: Int? = null

   @SerialName("day_off")
    var dayOff: Int? = null

   @SerialName("coworker_status")
    var coworkerStatus: Int? = null

   @SerialName("expected_salary")
    var expectedSalary: Int? = null

   @SerialName("min_salary")
    var minSalary: Int? = null

   @SerialName("max_salary")
    var maxSalary: Int? = null

   @SerialName("fixed_salary")
    var fixedSalary: Int? = null

   @SerialName("detailed_description")
    var detailedDescription: String? = null

   @SerialName("higher_salary")
    var higherSalary: Int? = null

   @SerialName("salary_bonus")
    var salaryBonus: Int? = null

   @SerialName("office_location")
    var officeLocation: Int? = null

   @SerialName("location")
    var location: Int? = null

   @SerialName("asap")
    var asap: Int? = null

   @SerialName("start_date")
    var startDate: String? = null

   @SerialName("all_fields")
    var allFields: Int? = null
}


