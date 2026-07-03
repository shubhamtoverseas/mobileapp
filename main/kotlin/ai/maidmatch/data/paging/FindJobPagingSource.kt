package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.models.FindJobResponseItem
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the find-jobs list (AN-19), replacing the manual page-index + scroll-listener
 * paging. Pages are 1-based to match the backend's `page`/`limit` contract. The latest server
 * `total` is reported via [onTotal] so the screen can still show its "N jobs" count (Paging itself
 * doesn't expose a total).
 */
class FindJobPagingSource(
    private val apiService: ApiService,
    private val request: FindJobFilterRequest,
    private val pageSize: Int,
    private val onTotal: (Int) -> Unit,
) : PagingSource<Int, FindJobResponseItem>() {

    // Always restart from the first page on invalidate/refresh (the list is small per page and the
    // server has no stable cursor), matching the old refresh-from-page-1 behavior.
    override fun getRefreshKey(state: PagingState<Int, FindJobResponseItem>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, FindJobResponseItem> {
        val page = params.key ?: 1
        return try {
            request.page = page
            request.limit = pageSize
            val response = withContext(Dispatchers.IO) { apiService.findJobFilter(request).execute() }
            val body = response.body()

            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }
            if (body.status != true) {
                // status == false: gate ("set profile public"), UNAUTHORIZED, etc. Surface it.
                return LoadResult.Error(PagedLoadException(response.code(), body.message))
            }

            val items = body.dataObject?.jobList ?: emptyList()
            onTotal(body.dataObject?.total ?: items.size)

            LoadResult.Page(
                data = items,
                prevKey = if (page == 1) null else page - 1,
                // A short page (fewer than requested) means there's nothing more to load.
                nextKey = if (items.size < pageSize) null else page + 1,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}
