package ai.maidmatch.models

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
 class OfficeLocationResponse : BaseModel() {

	 @SerialName("address")
	 val address: String? = null

	 @Contextual@SerialName("created_at")
	 val createdAt: Any? = null

	@Contextual@SerialName("updated_at")
	 val updatedAt: Any? = null

	 @SerialName("name")
	 val name: String? = null

	 @SerialName("employer")
	 val employer: Int? = null

	 @SerialName("id")
	 val id: Int? = null

	 @SerialName("is_checkedin")
     var isCheckedin: Int? = null

	 @SerialName("worker")
	 val worker: Int? = null

	 @SerialName("status")
	 val status: Int? = null

 }