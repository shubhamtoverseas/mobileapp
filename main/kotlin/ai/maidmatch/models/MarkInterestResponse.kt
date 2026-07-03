package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
 class MarkInterestResponse : BaseModel() {

	 @SerialName("updated_at")
	 val updatedAt: String? = null

	 @SerialName("is_already_interested")
	 val is_already_interested: Int? = null

	 @SerialName("job_id")
	 val jobId: Int? = null

	 @SerialName("created_at")
	 val createdAt: String? = null

	 @SerialName("id")
	 val id: Int? = null

	 @SerialName("employer_id")
	 val employerId: Int? = null

	 @SerialName("worker_id")
	 val workerId: Int? = null

	 @SerialName("status")
	 val status: Int? = null
 }
