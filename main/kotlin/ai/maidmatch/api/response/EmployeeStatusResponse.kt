package ai.maidmatch.api.response

import ai.maidmatch.models.ApplicantViewItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.MyItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class EmployeeStatusResponse : BaseModel() {

    @SerialName("employer_status")
    val employerStatus: MyItem? = null

    @SerialName("apllicant_view")
    val apllicant_view: List<ApplicantViewItem?> = emptyList()

    @SerialName("no_jobs")
    val noJobs: Boolean? = null

    @SerialName("no_inreview_open_expiring_jobs")
    val noInreviewOpenExpiringJobs: Boolean? = null

    @SerialName("only_closed_jobs")
    val onlyClosedJobs: Boolean? = null

    @SerialName("image")
    val image: String? = null

    @SerialName("status")
    val status: Int? = null

    @SerialName("is_google_connected")
    val is_google_connected: Int? = null

    @SerialName("is_facebook_connected")
    val is_facebook_connected: Int? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("primary_resedential_address")
    val primaryResidentialAddress: PrimaryResidentialAddress? = null

}
@Serializable
class PrimaryResidentialAddress : BaseModel() {

    @SerialName("address")
    val address: String? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("type")
    val type: Int? = null

    @SerialName("employer_id")
    val employerId: Int? = null

    @SerialName("status")
    val status: Int? = null
}