package ai.maidmatch.data

import ai.maidmatch.api.ApiCallback
import ai.maidmatch.api.ApiService
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.Resource
import ai.maidmatch.models.RolesResponse
import okhttp3.Headers
import javax.inject.Inject

/**
 * Data-source seam for lookup endpoints (AN-17 pilot).
 *
 * The repository depends only on [ApiService], and the ViewModel depends only on this interface —
 * so a fake can be substituted in unit tests with no Retrofit, no network and no Android framework.
 * That gives the testability AN-17 targets: the repository is Hilt-injected with [ApiService].
 *
 * Results are delivered through a plain callback so the Retrofit `Call` never leaks past this
 * boundary; the ViewModel deals only in [Resource].
 */
interface LookupRepository {

    fun fetchSkills(onResult: (Resource<JsonArrayResponse<RolesResponse>>) -> Unit)
}

class RetrofitLookupRepository @Inject constructor(
    private val apiService: ApiService,
) : LookupRepository {

    override fun fetchSkills(onResult: (Resource<JsonArrayResponse<RolesResponse>>) -> Unit) {
        apiService.skills().enqueue(object : ApiCallback<JsonArrayResponse<RolesResponse>>() {
            override fun handleResponseData(
                data: JsonArrayResponse<RolesResponse>?,
                statusCode: Int,
                headers: Headers?,
            ) {
                onResult(
                    Resource(
                        internalStatus = InternalStatus.SUCCESS,
                        statusCode = statusCode,
                        data = data,
                        headers = headers,
                    )
                )
            }

            override fun handleException(
                ex: Exception,
                statusCode: Int,
                headers: Headers?,
                message: String,
            ) {
                onResult(
                    Resource(
                        internalStatus = InternalStatus.ERROR,
                        statusCode = statusCode,
                        exception = ex,
                        headers = headers,
                        errorMessage = message,
                    )
                )
            }
        })
    }
}
