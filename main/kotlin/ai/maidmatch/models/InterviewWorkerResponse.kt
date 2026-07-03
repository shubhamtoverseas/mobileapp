package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class InterviewWorkerResponse : BaseModel() {

    @SerialName("total")
    val total: Int? = null

    @SerialName("data")
    val data: List<InterviewDetailResponse>? = null

}



