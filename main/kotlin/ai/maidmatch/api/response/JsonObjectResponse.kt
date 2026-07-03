package ai.maidmatch.api.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class JsonObjectResponse<T> : BaseResponse() {
   @SerialName("data")
    var dataObject: T? = null
}