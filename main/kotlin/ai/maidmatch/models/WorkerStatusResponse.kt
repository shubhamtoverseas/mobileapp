package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class WorkerStatusResponse : BaseModel() {

    @SerialName("image")
    val image: String? = null

    @SerialName("name")
    val name: String? = null

    @SerialName("overseas_user_appoved")
    val overseas_user_appoved: Int? = null

    @SerialName("worker_status_info")
    val workerStatusInfo: WorkerStatusInfo? = null

    @SerialName("default_address")
    val defaultAddress: DefaultAddressItem? = null
}

@Serializable
class DefaultAddressItem : BaseModel() {

    @SerialName("address_id")
    val address_id: Int? = null

    @SerialName("worker_id")
    val worker_id: Int? = null

    @SerialName("address")
    val address: String? = null
}

