package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.models.FindJobResponseItem
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the worker "My Jobs" list (Invited / Applied) — AN-19, replacing the manual
 * page-index + scroll-listener paging in JobFragment. [status] selects the tab (1 = Invited,
 * 2 = Applied). A `status == false` body (or HTTP error) is surfaced as a [PagedLoadException] so
 * the fragment shows its empty state / UNAUTHORIZED handling via load state. Server `total` is
 * reported via [onTotal].
 */
class MyJobsPagingSource(
    private val apiService: ApiService,
    private val status: Int,
    private val pageSize: Int,
    private val onTotal: (Int) -> Unit,
) : PagingSource<Int, FindJobResponseItem>() {

    override fun getRefreshKey(state: PagingState<Int, FindJobResponseItem>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, FindJobResponseItem> {
        val page = params.key ?: 1
        return try {
            val response = withContext(Dispatchers.IO) {
                apiService.myJobs(status, page, pageSize).execute()
            }
            val body = response.body()

            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }
            if (body.status != true) {
                return LoadResult.Error(PagedLoadException(response.code(), body.message))
            }

            val items = body.dataObject?.jobList ?: emptyList()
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
