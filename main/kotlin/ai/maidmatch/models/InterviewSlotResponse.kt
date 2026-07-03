package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
 class InterviewSlotResponse:BaseModel() {

	 @SerialName("available")
	 val available: Int? = null

	@SerialName("count")
	val count: Int? = null

	 @SerialName("slot")
	 val slot: String? = null

	 @SerialName("label")
	 val label: String? = null
	// Runtime only, not serialized
	var forceGray: Boolean = false

	fun disableTime():Boolean {
		return available == 0
	}

 }
