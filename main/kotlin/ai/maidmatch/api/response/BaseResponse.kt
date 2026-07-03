package ai.maidmatch.api.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
open class BaseResponse {

    @SerialName("success")
    var status: Boolean? = false

    // Some endpoints send "status" as a number (1, 2…), others as a boolean (false) on errors.
    // FlexibleIntSerializer tolerates both (bool -> 1/0) so the response never fails to parse.
    @SerialName("status")
    @Serializable(with = FlexibleIntSerializer::class)
    var statusValue: Int? = null

    @SerialName("token")
    var token: String? = null

    @SerialName("message")
    var message: String? = ""
}
