package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.models.InterviewDetailResponse
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the worker interview tabs (Upcoming / Invited / Completed / Cancelled) — AN-19.
 * [request] carries the tab `type` and the selected `interview_date` (set by the fragment before the
 * Pager is built; a date change builds a fresh Pager). Each row gets its display [itemTitle] and
 * `isSelect=true` here (the screen did this post-fetch). `status == false` → [PagedLoadException].
 */
class InterviewWorkerPagingSource(
    private val apiService: ApiService,
    private val request: InterviewRequest,
    private val pageSize: Int,
    private val itemTitle: String,
    private val itemSelected: Boolean,
) : PagingSource<Int, InterviewDetailResponse>() {

    override fun getRefreshKey(state: PagingState<Int, InterviewDetailResponse>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, InterviewDetailResponse> {
        val page = params.key ?: 1
        return try {
            request.page = page
            request.limit = pageSize
            val response = withContext(Dispatchers.IO) {
                apiService.interviewListWorker(request).execute()
            }
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }
            if (body.status != true) {
                return LoadResult.Error(PagedLoadException(response.code(), body.message))
            }

            val items = body.dataObject?.data ?: emptyList()
            items.forEach { it.title = itemTitle; it.isSelect = itemSelected }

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
