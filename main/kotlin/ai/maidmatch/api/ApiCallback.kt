package ai.maidmatch.api

import ai.maidmatch.api.response.BaseResponse
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.utils.reportNonFatal
import kotlinx.serialization.decodeFromString
import okhttp3.Headers
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response


//we using negative status code if request does not happen due to internet or similar connectivity issues
abstract class ApiCallback<T> : Callback<T> {

    open val errorHandler: ApiErrorHandler = ApiErrorHandler()

    override fun onResponse(call: Call<T>, response: Response<T>) {
        val statusCode = response.code()
        when (response.code()) {
            in 200 until 209 -> {
                handleResponseData(response.body(), statusCode, response.headers())
            }
            else -> {
                handleError(response, statusCode, response.headers())
            }
        }
    }

    protected abstract fun handleResponseData(data: T?, statusCode: Int, headers: Headers?)

    private fun handleError(response: Response<T>, statusCode: Int, headers: Headers?) {
        handleException(
            errorHandler.getExceptionType(response),
            statusCode,
            headers,
            getErrorMessage(response)
        )
    }

    protected abstract fun handleException(
        ex: Exception,
        statusCode: Int,
        headers: Headers?,
        message: String = ""
    )

    override fun onFailure(call: Call<T>, t: Throwable) {
        if (t is Exception) {
            handleException(t, -1, null, "")
        } else {
            //do something else
        }
    }

    private fun getErrorMessage(response: Response<*>): String {
        val errorJson = response.errorBody()?.string()
        if (errorJson.isNullOrEmpty()) return ""
        return try {
            JsonUtil.instance.decodeFromString<BaseResponse>(errorJson).message ?: ""
        } catch (e: Exception) {
            // Don't swallow (AN-23): a parse failure means the error body didn't match our
            // contract (backend contract drift / unexpected error shape). Report it as a non-fatal
            // so it's visible in Crashlytics, then fall back to an empty message rather than
            // surfacing the raw exception text (the old "" + e.toString()) to the user.
            e.reportNonFatal("Failed to parse error body")
            ""
        }
    }
}