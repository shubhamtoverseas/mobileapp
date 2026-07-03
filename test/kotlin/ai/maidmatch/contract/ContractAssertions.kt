package ai.maidmatch.contract

import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import org.junit.Assert.fail

/** Loads a captured API-response fixture from `src/test/resources`. */
object Fixtures {
    fun load(path: String): String {
        val stream = Fixtures::class.java.classLoader?.getResourceAsStream(path)
            ?: error("Fixture not found on the test classpath: '$path'")
        return stream.bufferedReader().use { it.readText() }
    }
}

/**
 * Asserts that the captured response at [fixturePath] still deserializes cleanly into [T] under
 * [ContractJson.strict]. Fails with a readable, actionable message when the PHP mobile-api contract
 * has drifted (unknown/renamed key, type change, unexpected null).
 *
 * Usage:
 * ```
 * assertNoContractDrift<JsonArrayResponse<RolesResponse>>("contracts/roles_list_response.json")
 * ```
 */
inline fun <reified T> assertNoContractDrift(fixturePath: String) {
    val json = Fixtures.load(fixturePath)
    try {
        ContractJson.strict.decodeFromString<T>(json)
    } catch (e: SerializationException) {
        fail(
            "API contract drift in '$fixturePath' (model: ${T::class.simpleName}):\n" +
                "  ${e.message}\n\n" +
                "The mobile-api response no longer matches the Kotlin model. Either the server " +
                "changed the contract (update the model + re-capture the fixture) or this is a real " +
                "regression. Production parsing is lenient and would have swallowed this silently."
        )
    }
}
