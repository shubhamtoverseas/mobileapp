package ai.maidmatch.api.request

import ai.maidmatch.models.BaseModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class DecodeProfileRequest  : BaseModel() {

    @SerialName("worker_id")
    var workerId: String? = null

    @SerialName("job_id")
    var jobId: String? = null

    @SerialName("employer_id")
    var employerId: String? = null

    @SerialName("interview_id")
    var interviewID: String? = null

}