package ai.maidmatch.viewmodel


import ai.maidmatch.api.ApiCallback
import ai.maidmatch.api.ApiService
import ai.maidmatch.api.response.BaseResponse
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.Resource
import ai.maidmatch.data.local.ResponseCache
import ai.maidmatch.`object`.StringUtility
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import okhttp3.Headers
import retrofit2.Call

open class BaseViewModel(
    application: Application,
    protected val apiService: ApiService,
) : AndroidViewModel(application) {

    var error: MutableLiveData<String> = MutableLiveData()
    var loading: MutableLiveData<Boolean> = MutableLiveData()
    var forceUpdate: MutableLiveData<String> = MutableLiveData()
    var softUpdate: MutableLiveData<String> = MutableLiveData()
    var hideKeyBoard: MutableLiveData<String> = MutableLiveData()

    /**
     * Wraps a Retrofit [Call] in the standard LOADING -> SUCCESS/ERROR [Resource] LiveData
     * lifecycle every API method repeats. Each call site collapses from ~30 lines of
     * MutableLiveData + ApiCallback boilerplate to a single `apiCall(apiService.x(...))`.
     */
    protected fun <T> apiCall(call: Call<T>): LiveData<Resource<T>> {
        val liveData = MutableLiveData<Resource<T>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)
        call.enqueue(object : ApiCallback<T>() {
            override fun handleResponseData(data: T?, statusCode: Int, headers: Headers?) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.SUCCESS,
                    statusCode,
                    data!!,
                    headers = headers
                )
            }

            override fun handleException(ex: Exception, statusCode: Int, headers: Headers?, message: String) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.ERROR,
                    statusCode = statusCode,
                    exception = ex,
                    headers = headers,
                    errorMessage = message
                )
            }
        })
        return liveData
    }

    /**
     * Offline-first variant of [apiCall] (AN-15). Emits the Room-cached response first (when
     * [cacheEnabled]) so paginated list screens render their last first page offline, then refreshes
     * from the network: success updates the screen and rewrites the cache; failure keeps the cached
     * data on screen and only surfaces ERROR when there was nothing cached.
     *
     * LOADING is emitted only on a COLD start (cache miss), so screens show their loader/shimmer the
     * first time but NOT on a warm start — a cache hit emits SUCCESS straight away with no LOADING
     * flash. (When [cacheEnabled] is false — e.g. deeper pages — LOADING is always emitted up front.)
     *
     * [cacheEnabled] should be true only for the first page (deeper pages need connectivity and must
     * not overwrite the cached first page). [cacheKey] must be unique per list/tab.
     */
    protected fun <T> apiCallCached(
        cacheKey: String,
        serializer: KSerializer<T>,
        cacheEnabled: Boolean,
        call: Call<T>,
    ): LiveData<Resource<T>> {
        val liveData = MutableLiveData<Resource<T>>()
        val store = ResponseCache.getInstance(getApplication())

        if (cacheEnabled) {
            // Decide LOADING vs cached-SUCCESS from the cache BEFORE emitting anything, so a warm
            // start (cache hit) never flashes the loader. Cold start (miss) emits LOADING.
            viewModelScope.launch {
                val cached = withContext(Dispatchers.IO) { store.read(cacheKey, serializer) }
                // Only a SUCCESSFUL cached body is usable. A cached unsuccessful response
                // (status=false) — e.g. the "set your profile to Public" gate — must NOT be
                // re-served, or its popup fires again even after the condition cleared. Treat such a
                // body as a miss so we fall through to the network instead.
                val usableCache = cached?.takeIf { (it as? BaseResponse)?.status == true }
                if (usableCache != null) {
                    if (liveData.value?.internalStatus != InternalStatus.SUCCESS) {
                        liveData.value = Resource(
                            internalStatus = InternalStatus.SUCCESS,
                            statusCode = 200,
                            data = usableCache,
                        )
                    }
                } else if (liveData.value == null) {
                    // Cache miss (or unusable cache) and the network hasn't answered yet → loader.
                    liveData.value = Resource(internalStatus = InternalStatus.LOADING)
                }
            }
        } else {
            liveData.value = Resource(internalStatus = InternalStatus.LOADING)
        }

        call.enqueue(object : ApiCallback<T>() {
            override fun handleResponseData(data: T?, statusCode: Int, headers: Headers?) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.SUCCESS,
                    statusCode,
                    data!!,
                    headers = headers,
                )
                // Only cache a SUCCESSFUL response — never an unsuccessful body (status=false) such
                // as the "set your profile to Public" gate, which would otherwise be re-served and
                // re-trigger its popup on the next open even after the worker is Available/public.
                if (cacheEnabled && (data as? BaseResponse)?.status == true) {
                    viewModelScope.launch(Dispatchers.IO) { store.write(cacheKey, serializer, data) }
                }
            }

            override fun handleException(ex: Exception, statusCode: Int, headers: Headers?, message: String) {
                // Keep cached data visible if we already served it; only surface the error when
                // there was no cache to fall back on.
                if (liveData.value?.internalStatus != InternalStatus.SUCCESS) {
                    liveData.value = Resource(
                        internalStatus = InternalStatus.ERROR,
                        statusCode = statusCode,
                        exception = ex,
                        headers = headers,
                        errorMessage = message,
                    )
                }
            }
        })
        return liveData
    }

    fun isForceUpdateNeeded(header: Headers, finalMessage: String?): Boolean? {
        var needForceUpdate: Boolean? = false
        val updateAvailable = header["update_available"]
        val forceUpdate = header["force_update"]
        if (updateAvailable != null &&  StringUtility.validateString(updateAvailable) && updateAvailable.equals(
                "true",
                ignoreCase = true
            )
        ) {
            if (StringUtility.validateString(forceUpdate!!) && forceUpdate.equals(
                    "true",
                    ignoreCase = true
                )
            ) {
                //force update
                this.forceUpdate.value = finalMessage
                needForceUpdate = true
            } else {
                //soft update
                this.softUpdate.value = "New update available"
                needForceUpdate = false
            }

        }
        return needForceUpdate
    }
/*
    private fun getErrorMessage(errorBody: ResponseBody?): String {
        var message = ""
        if (errorBody != null) {
            try {
                val jsonErrorObject = JSONObject(errorBody.string())
                message = jsonErrorObject.getString("message")
            } catch (e: Exception) {
                e.reportNonFatal()
            }

        }

        return message
    }

    private fun getFinalMessage(successMessage: String?, errorMessage: String): String? {
        var finalMessage: String? = null
        if (successMessage != null && StringUtility.validateString(successMessage)) {
            finalMessage = successMessage
        } else if (StringUtility.validateString(errorMessage)) {
            finalMessage = errorMessage
        }
        return finalMessage
    }
*/

    fun onFail(exception: String) {
        loading.value = false
        error.value = exception
    }

}