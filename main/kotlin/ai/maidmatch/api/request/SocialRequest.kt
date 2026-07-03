package ai.maidmatch.api.request

import ai.maidmatch.models.BaseModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SocialRequest : BaseModel() {

    @SerialName("social_id")
    var socialId: String? = null

    @SerialName("social_type")
    var socialType: String? = null

    @SerialName("country_code_name")
    var countryCodeName: String? = null

    @SerialName("country_code")
    var countryCode: String? = null

    @SerialName("email")
    var email: String? = null

    @SerialName("role_id")
    var roleId: Int? = null

    @SerialName("type")
    var type: String? = null

    @SerialName("next_screen_key")
    var nextScreenKey: String? = null
}
