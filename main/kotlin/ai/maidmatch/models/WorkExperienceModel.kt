package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class WorkExperienceModel : BaseModel() {

    @SerialName("lName")
    var title: String? = null

    @SerialName("district")
    var district: String? = null

    @SerialName("size")
    var size: String? = null

    @SerialName("nationality")
    var nationality: String? = null

    @SerialName("houseHoldSize")
    var houseHoldSize: String? = null

    @SerialName("reason")
    var reason: String? = null

    @SerialName("language")
    var language: String? = null

    @SerialName("skills")
    var skillsList: ArrayList<SkillsModel>? = null
}
