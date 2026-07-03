package ai.maidmatch.api.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class PreDepartureBuilder {

   @SerialName("id")
    var id: Int? = null

   @SerialName("type")
    var type: String? = null

   @SerialName("completed_status")
    var completeStatus: String? = null

   @SerialName("status")
    var status: Int? = null
}