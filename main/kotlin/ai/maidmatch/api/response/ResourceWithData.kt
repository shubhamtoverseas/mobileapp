package ai.maidmatch.api.response

import ai.maidmatch.models.MyExtraData
import org.jetbrains.annotations.Nullable

// A generic class that contains response and code about loading this response.
data class ResourceWithData<out T>(val code: Int, @param:Nullable val response: T, var message: String, val extraData: MyExtraData)
