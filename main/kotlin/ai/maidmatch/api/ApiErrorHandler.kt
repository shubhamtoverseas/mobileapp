package ai.maidmatch.api

open class ApiErrorHandler {
    open fun getExceptionType(response: retrofit2.Response<*>): ApiException {
        return ApiException(response.message(), null, response.code())
    }
}