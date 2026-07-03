package ai.maidmatch.interfaces

import ai.maidmatch.api.response.ResourceWithData
import retrofit2.Response

interface FileUploadInterface {
    fun onFileUploadSuccess(response: ResourceWithData<Response<Void>>)
}
