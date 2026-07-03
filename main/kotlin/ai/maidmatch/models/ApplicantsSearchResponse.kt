package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApplicantsSearchResponse(
    @SerialName("current_page")
    val currentPage: Int? = null,

    @SerialName("data")
    val workers: List<WorkerItems> = emptyList(),

    @SerialName("total")
    val total: Int? = 0
)

