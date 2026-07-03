package ai.maidmatch.data.paging

import ai.maidmatch.api.ApiService
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.RolesResponse
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Paging 3 source for the employer Applicants list (AN-19) — Matched (type 1) / Applied (type 2),
 * optionally filtered to one `jobId`. Items live at `jobs.data.data`; each row's `applicantsType` is
 * stamped here (the screen used to do it post-fetch). The list endpoint doubles as the source of the
 * total and the job-offer filter chips (`job_ids`), both surfaced via [onMeta] on each page. A
 * `status == false` body (e.g. UNAUTHORIZED) is reported as a [PagedLoadException].
 */
class ApplicantsPagingSource(
    private val apiService: ApiService,
    private val type: Int,
    private val jobId: Int,
    private val pageSize: Int,
    private val onMeta: (total: Int, jobIds: List<RolesResponse>?) -> Unit,
) : PagingSource<Int, ApplicantsItem>() {

    override fun getRefreshKey(state: PagingState<Int, ApplicantsItem>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ApplicantsItem> {
        val page = params.key ?: 1
        return try {
            val call = if (jobId != 0) {
                apiService.applicantsListForJobID(type, page, pageSize, jobId)
            } else {
                apiService.applicantsList(type, page, pageSize)
            }
            val response = withContext(Dispatchers.IO) { call.execute() }
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return LoadResult.Error(PagedLoadException(response.code(), body?.message))
            }
            if (body.status != true) {
                return LoadResult.Error(PagedLoadException(response.code(), body.message))
            }

            val items = body.dataObject?.jobs?.data?.data ?: emptyList()
            items.forEach { it.applicantsType = type }
            onMeta(body.dataObject?.jobs?.data?.total ?: items.size, body.dataObject?.jobIds)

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
