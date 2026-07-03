package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.models.NotificationListResponse
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the notifications list (AN-19), replacing the manual page-index +
 * scroll-listener paging in NotificationListActivity. Reports server `total` via [onTotal]. HTTP
 * failures surface as [PagedLoadException] so the screen can show its error/empty state.
 */
class NotificationsPagingSource(
    private val apiService: ApiService,
    private val pageSize: Int,
    private val onTotal: (Int) -> Unit,
) : PagingSource<Int, NotificationListResponse>() {

    override fun getRefreshKey(state: PagingState<Int, NotificationListResponse>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, NotificationListResponse> {
        val page = params.key ?: 1
        return try {
            val response = withContext(Dispatchers.IO) {
                apiService.notificationList(page, pageSize).execute()
            }
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }

            val items = body.dataObject?.data ?: emptyList()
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
