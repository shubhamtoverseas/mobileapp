package ai.maidmatch.api.request

import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class ProfileRequest : BaseModel() {

    @SerialName("step")
    var step: Int? = null

    @SerialName("role")
    var role: Int? = null

    @SerialName("job_status")
    var jobStatus: Int? = null

    @SerialName("active_contract")
    var activeContract: Int? = null

    @SerialName("processing_contract")
    var processingContract: Int? = null

    @SerialName("contract_status")
    var contract_status: Int? = null

    @SerialName("open_to_working_in")
    var open_to_working_in: String? = null

    @SerialName("gender")
    var gender: Int? = null

    @SerialName("valid_passport")
    var valid_passport: Int? = null

    @SerialName("date_of_birth")
    var date_of_birth: String? = null

    @SerialName("country")
    var country: String? = null

    @SerialName("contract_end_date")
    var contract_end_date: String? = null

    @SerialName("earliest_can_start_date")
    var earliest_can_start_date: String? = null


    @SerialName("visa_expiry_date")
    var visa_expiry_date: String? = null

    @SerialName("passport_expiry_date")
    var passportExpiryDate: String? = null

    @SerialName("contract_termination_date")
    var contract_termination_date: String? = null

    @SerialName("work_experience")
    var work_experience: Int? = null

    @SerialName("special_course")
    var special_course: String? = null

    @SerialName("oldest_child_age")
    var oldest_child_age: Int? = null

    @SerialName("weight_measurement")
    var weight_measurement: String? = null

    @SerialName("college_study")
    var college_study: String? = null

    @SerialName("college_name")
    var college_name: String? = null

    @SerialName("language")
    var language: String? = null

    @SerialName("spoken_language")
    var spoken_language: String? = null

    @SerialName("children_count")
    var children_count: Int? = null

    @SerialName("siblings_count")
    var siblings_count: Int? = null

    @SerialName("marital_status")
    var marital_status: Int? = null

    @SerialName("education")
    var education: Int? = null

    @SerialName("religion")
    var religion: Int? = null

    @SerialName("height")
    var height: Int? = null

    @SerialName("weight")
    var weight: Int? = null

    @SerialName("skills")
    var skills: ArrayList<Int?>? = null

    @SerialName("cooking")
    var cooking: ArrayList<Int?>? = null

    @SerialName("child_care_age_ids")
    var child_care_age_ids: String? = null

    @SerialName("child_care_duty_ids")
    var child_care_duty_ids: String? = null

    @SerialName("elderly_care_duty_ids")
    var elderly_care_duty_ids: String? = null

    @SerialName("household_chores_id")
    var household_chores_id: String? = null

    @SerialName("age_of_elder")
    var age_of_elder: Int? = null

    @SerialName("experience")
    var experience: ArrayList<ExperienceItem>? = null


    @SerialName("care_newborn")
    var care_newborn: Int? = null

    @SerialName("care_elderly")
    var care_elderly: Int? = null

    @SerialName("care_disability")
    var care_disability: Int? = null

    @SerialName("share_room")
    var share_room: Int? = null

    @SerialName("share_work")
    var share_work: Int? = null

    @SerialName("day_off")
    var day_off: Int? = null

    @SerialName("preferred_interview_locations")
    var preferred_interview_locations: String? = null

    @SerialName("interview_day")
    var interview_day: String? = null

    @SerialName("reference_letter")
    var reference_letter: Int? = null

    @SerialName("expect_released_early")
    var exceptReleasedEarly: Int? = null

    @SerialName("terminated_reason")
    var terminated_reason: Int? = null

    @SerialName("early_release_date")
    var earlyReleaseDate: String? = null

    @SerialName("anything")
    var anything: String? = null

    @SerialName("domestic_experience")
    var domesticExperience: Boolean? = null

    @SerialName("image")
    var image: String? = null

    @SerialName("contract_status_change_reason_type")
    var contractStatusChangeReasonType: String? = null

    @SerialName("contract_status_change_reason")
    var contractStatusChangeReason: String? = null

    @SerialName("employer_name")
    var employerName: String? = null

    @Serializable
    class ExperienceIdRequest {
        @SerialName("experience_id")
        var experienceId: Int? = null
    }
}


