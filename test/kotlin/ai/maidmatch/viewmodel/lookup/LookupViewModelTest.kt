package ai.maidmatch.viewmodel.lookup

import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.Resource
import ai.maidmatch.data.LookupRepository
import ai.maidmatch.models.RolesResponse
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

/**
 * Unit tests for the AN-16/AN-17 pilot.
 *
 * These tests exist BECAUSE of the DI seam: the ViewModel takes a [LookupRepository], so a fake is
 * injected with no Retrofit, no network and no Android framework. None of the legacy `ApiViewModel`
 * methods can be tested this way today.
 */
class LookupViewModelTest {

    /** Runs LiveData's setValue synchronously on the test thread. */
    @get:Rule
    val instantTaskRule = InstantTaskExecutorRule()

    /** Fake seam (AN-17): returns a queued result and records how many times it was called. */
    private class FakeLookupRepository(
        private val result: Resource<JsonArrayResponse<RolesResponse>>,
    ) : LookupRepository {
        var callCount = 0
            private set

        override fun fetchSkills(onResult: (Resource<JsonArrayResponse<RolesResponse>>) -> Unit) {
            callCount++
            onResult(result)
        }
    }

    private fun successResult(): Resource<JsonArrayResponse<RolesResponse>> {
        val body = JsonArrayResponse<RolesResponse>().apply {
            status = true
            dataObject = arrayListOf(RolesResponse().apply { id = 1; name = "Cooking" })
        }
        return Resource(internalStatus = InternalStatus.SUCCESS, statusCode = 200, data = body)
    }

    @Test
    fun `skills exposes a single stable stream (SSOT)`() {
        val vm = LookupViewModel(FakeLookupRepository(successResult()))
        // The legacy pattern returns a new LiveData per call; this exposes one stable instance.
        assertSame(vm.skills, vm.skills)
    }

    @Test
    fun `loadSkills populates state through the injected repository`() {
        val vm = LookupViewModel(FakeLookupRepository(successResult()))

        vm.loadSkills()

        val value = requireNotNull(vm.skills.value)
        assertEquals(InternalStatus.SUCCESS, value.internalStatus)
        assertEquals("Cooking", value.data?.dataObject?.first()?.name)
    }

    @Test
    fun `loadSkills is idempotent after success (no refetch on rotation)`() {
        val repo = FakeLookupRepository(successResult())
        val vm = LookupViewModel(repo)

        vm.loadSkills()
        vm.loadSkills() // e.g. the screen re-invokes after a configuration change

        assertEquals(1, repo.callCount)
    }

    @Test
    fun `forceRefresh re-queries the repository`() {
        val repo = FakeLookupRepository(successResult())
        val vm = LookupViewModel(repo)

        vm.loadSkills()
        vm.loadSkills(forceRefresh = true)

        assertEquals(2, repo.callCount)
    }
}
