package ai.maidmatch.api.request

import ai.maidmatch.models.BaseModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class FindJobFilterRequest : BaseModel() {

    @SerialName("advance_filter")
    var advanceFilter: AdvanceFilter? = null

    @SerialName("limit")
    var limit: Int? = null

    @SerialName("page")
    var page: Int? = null
}
@Serializable
class AdvanceFilter : BaseModel() {

    @SerialName("skills")
    var skills: String? = null

    @SerialName("role")
    var role: Int? = null

    @SerialName("start_date")
    var startDate: String? = null

    @SerialName("current_location")
    var currentLocation: String? = null
}






























