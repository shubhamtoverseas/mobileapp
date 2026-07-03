package ai.maidmatch.api.response

import ai.maidmatch.models.BaseModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class AddressResponse : BaseModel() {

    @SerialName("address")
    val address: String? = null

    @SerialName("updated_at")
    val updatedAt: String? = null

    @SerialName("created_at")
    val createdAt: String? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("worker_id")
    val workerId: Int? = null

   @SerialName("address_id")
    var address_id: Int? = null

   @SerialName("present_address_id")
    var present_address_id: Int? = null

   @SerialName("domicile_address_id")
    var domicile_address_id: Int? = null

   @SerialName("present_address")
    var present_address: String? = null

   @SerialName("domicile_address")
    var domicile_address: String? = null

   @SerialName("residential_address_1_id")
    var residential_address_1_id: Int? = null

   @SerialName("residential_address_2_id")
    var residential_address_2_id: Int? = null

   @SerialName("correspondence_address_1_id")
    var correspondence_address_1_id: Int? = null

   @SerialName("correspondence_address_2_id")
    var correspondence_address_2_id: Int? = null

   @SerialName("correspondence_address_1")
    var correspondence_address_1: String? = null

   @SerialName("residential_address_1")
    var residential_address_1: String? = null

   @SerialName("correspondence_address_2")
    var correspondence_address_2: String? = null

   @SerialName("residential_address_2")
    var residential_address_2: String? = null
}
