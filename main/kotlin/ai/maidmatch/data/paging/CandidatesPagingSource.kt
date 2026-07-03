package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.models.WorkerItems
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the employer "Candidates" (worker search) list (AN-19), replacing the manual
 * page-index + scroll-listener paging in CandidatesFragment. A `status == false` body (e.g.
 * UNAUTHORIZED) is surfaced as a [PagedLoadException]; server `total` is reported via [onTotal].
 */
class CandidatesPagingSource(
    private val apiService: ApiService,
    private val request: SearchWorkerFilterRequest,
    private val pageSize: Int,
    private val onTotal: (Int) -> Unit,
) : PagingSource<Int, WorkerItems>() {

    override fun getRefreshKey(state: PagingState<Int, WorkerItems>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, WorkerItems> {
        val page = params.key ?: 1
        return try {
            request.page = page
            request.limit = pageSize
            val response = withContext(Dispatchers.IO) {
                apiService.searchApplicantsList(request).execute()
            }
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }
            if (body.status != true) {
                return LoadResult.Error(PagedLoadException(response.code(), body.message))
            }

            val items = body.dataObject?.workers ?: emptyList()
            onTotal(body.dataObject?.total ?: items.size)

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
