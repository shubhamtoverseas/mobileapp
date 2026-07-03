package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SalaryResponse : BaseModel() {

    @SerialName("id")
    val id: Int? = null

    @SerialName("info")
    val info: String? = null
}
