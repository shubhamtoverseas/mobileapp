package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SuggestedWorkerResponse : BaseModel() {

    @SerialName("total")
    val total: Int? = null

    @SerialName("data")
    val data: List<DataChild>? = null
}

@Serializable
class DataChild : BaseModel() {

    @SerialName("id")
    val id: Int? = null

    @SerialName("worker_id")
    val workerId: Int? = null

    @SerialName("job_id")
    val jobId: Int? = null

    @SerialName("isFull")
    var isFull: Boolean? = false

    @SerialName("worker")
    val workerItem: WorkerProfileDetailResponse? = null

}
