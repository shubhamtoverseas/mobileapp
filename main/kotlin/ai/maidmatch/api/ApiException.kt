package ai.maidmatch.api

class ApiException(message: String?, cause: Throwable?, val statusCode: Int): Exception(message, cause)