package ai.maidmatch.data.paging

/**
 * Carries a non-list outcome of a paged endpoint (HTTP error, or a `status == false` body such as
 * the "set your profile to Public" gate / UNAUTHORIZED) out of a [androidx.paging.PagingSource] as a
 * `LoadResult.Error`, so the screen can react via load state and keep its existing dialog/empty-state
 * handling. Shared by all the find-job / my-job / interview list paging sources (AN-19).
 */
class PagedLoadException(
    val statusCode: Int,
    val serverMessage: String?,
) : Exception(serverMessage)
