package ai.maidmatch.api.response

import okhttp3.Headers

class Resource<T>(
    val internalStatus:InternalStatus = InternalStatus.IDLE,
    val statusCode: Int = -1,
    val data: T? = null,
    val exception: Exception? = null,
    val headers: Headers? = null,
    val errorMessage: String? = null,
    val role: Boolean? = false
)
