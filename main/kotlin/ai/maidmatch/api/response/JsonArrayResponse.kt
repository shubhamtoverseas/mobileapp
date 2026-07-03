package ai.maidmatch.api.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class JsonArrayResponse<T> : BaseResponse() {
   @SerialName("data")
    var dataObject: ArrayList<T>? = null
}