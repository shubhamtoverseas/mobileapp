package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.models.InterviewRequestResponse
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the employer interview tabs (Pending / Upcoming / Completed / Cancelled) —
 * AN-19. Pages `interviewListEmployee(request)` where `request.type`/`interview_date` are set before
 * the Pager is built. Unlike the worker tabs, rows aren't re-stamped post-fetch. `status == false`
 * → [PagedLoadException].
 */
class InterviewEmployerPagingSource(
    private val apiService: ApiService,
    private val request: InterviewRequest,
    private val pageSize: Int,
) : PagingSource<Int, InterviewRequestResponse>() {

    override fun getRefreshKey(state: PagingState<Int, InterviewRequestResponse>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, InterviewRequestResponse> {
        val page = params.key ?: 1
        return try {
            request.page = page
            request.limit = pageSize
            val response = withContext(Dispatchers.IO) {
                apiService.interviewListEmployee(request).execute()
            }
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }
            if (body.status != true) {
                return LoadResult.Error(PagedLoadException(response.code(), body.message))
            }

            val items = body.dataObject?.data ?: emptyList()

            LoadResult.Page(
                data = items,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (items.size < pageSize) null else page + 1,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}
