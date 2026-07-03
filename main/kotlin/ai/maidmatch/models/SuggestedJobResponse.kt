package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SuggestedJobResponse : BaseModel() {

    @SerialName("total")
    val total: Int? = null

    @SerialName("data")
    val data: ArrayList<FindJobResponseItem>? = null

    @SerialName("from")
    val from: Int? = null

    @SerialName("to")
    val to: Int? = null
}

