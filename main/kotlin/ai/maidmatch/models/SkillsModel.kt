package ai.maidmatch.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SkillsModel : BaseModel() {

    @SerialName("Title")
    var title: String? = null

}
