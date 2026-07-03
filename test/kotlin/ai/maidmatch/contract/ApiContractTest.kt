package ai.maidmatch.contract

import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.JsonObjectResponse
import ai.maidmatch.models.ApplicantsResponse
import ai.maidmatch.models.JobFilter
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.UpcomingInterviewResponse
import ai.maidmatch.models.WorkerProfileResponse
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Contract tests against the PHP mobile-api (AN-23).
 *
 * Each test deserializes a captured response fixture into its model under [ContractJson.strict];
 * drift fails the build. Add one test + one fixture per endpoint you want guarded — start with the
 * high-traffic / high-risk responses and grow coverage over time.
 *
 * To add a fixture: capture a REAL response body (e.g. via Charles/proxy or the network log),
 * save it under `src/test/resources/contracts/<name>.json`, and add an `assertNoContractDrift`
 * call naming the model the app decodes it into.
 */
class ApiContractTest {

    @Test
    fun `roles list response matches the model contract`() {
        assertNoContractDrift<JsonArrayResponse<RolesResponse>>("contracts/roles_list_response.json")
    }

    @Test
    fun `login response matches the model contract`() {
        assertNoContractDrift<JsonObjectResponse<LoginResponse>>("contracts/login_response.json")
    }

    @Test
    fun `worker profile response matches the model contract`() {
        assertNoContractDrift<JsonObjectResponse<WorkerProfileResponse>>("contracts/worker_profile_response.json")
    }

    @Test
    fun `job list response matches the model contract`() {
        assertNoContractDrift<JsonObjectResponse<JobFilter>>("contracts/job_list_response.json")
    }

    @Test
    fun `interview list response matches the model contract`() {
        assertNoContractDrift<JsonObjectResponse<UpcomingInterviewResponse>>("contracts/interview_list_response.json")
    }

    @Test
    fun `applicants response matches the model contract`() {
        assertNoContractDrift<JsonObjectResponse<ApplicantsResponse>>("contracts/applicants_response.json")
    }

    /**
     * Guards the detector itself: a response carrying a field the model does not declare MUST fail
     * strict decoding. If this ever stops throwing, the drift harness is broken (likely someone
     * set `ignoreUnknownKeys = true` on [ContractJson.strict]) and every other test is giving false
     * confidence.
     */
    @Test
    fun `strict decoding rejects an unknown server field`() {
        val driftedResponse = """{ "id": 1, "name": "Cooking", "brand_new_server_field": true }"""
        assertThrows(SerializationException::class.java) {
            ContractJson.strict.decodeFromString<RolesResponse>(driftedResponse)
        }
    }
}
