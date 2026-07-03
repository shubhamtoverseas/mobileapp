package ai.maidmatch.api.request
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExperienceRequest(

    @SerialName("work_country_code_name")
    var workCountryCodeName: String? = null,

    @SerialName("current_contract")
    var currentContract: Int = 1,

    @SerialName("id")
    var id: Int? = null,

    @SerialName("family_size")
    var familySize: Int? = null,

    @SerialName("district_id")
    var districtId: Int? = null,

    @SerialName("visa_expiry_date")
    var visaExpiryDate: String = "",

    @SerialName("expect_released_early")
    var expectReleasedEarly: Int = 0,

    @SerialName("early_release_date")
    var earlyReleaseDate: String = "",

    @SerialName("contract_status")
    var contractStatus: Int? = null,

    @SerialName("employer_nationality")
    var employerNationality: Int? = null,

    @SerialName("experience_worker_role")
    var experienceWorkerRole: Int? = null,

    @SerialName("main_duties")
    var mainDuties: List<Int> = emptyList(),

    @SerialName("spoken_language")
    var spokenLanguage: String? = null,

    @SerialName("action")
    var action: String? = null,

    @SerialName("start_date")
    var startDate: String? = null,

    @SerialName("end_date")
    var endDate: String? = null,

    @SerialName("contract_end_date")
    var contractEndDate: String? = null,

    @SerialName("terminated_reason")
    var terminatedReason: Int? = null,

    @SerialName("house_size")
    var houseSize: Int? = null
)
