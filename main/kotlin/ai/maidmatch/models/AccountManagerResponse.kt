package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AccountManagerResponse(
	@SerialName("surname")
	val surname: String? = null,

	@SerialName("name")
	val name: String? = null,

	@SerialName("message")
	val message: String? = null,
	@SerialName("location")
	val location: Int? = null,

	@SerialName("id")
	val id: Int? = null,

	@SerialName("current_staff_id")
	val currentStaffId: Int? = null,

	@SerialName("code")
	val code: String? = null
)

















