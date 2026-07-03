package ai.maidmatch.contract

import ai.maidmatch.`object`.JsonUtil
import kotlinx.serialization.json.Json

/**
 * Strict JSON used ONLY by contract tests (AN-23).
 *
 * Production parsing ([JsonUtil.instance]) is intentionally lenient — `ignoreUnknownKeys = true`,
 * `isLenient = true` — so the app never crashes when the PHP mobile-api adds or renames a field.
 * The cost of that forgiveness is that contract drift is **silent**: a renamed field deserializes
 * to `null`/default and nobody notices until a screen misbehaves.
 *
 * This strict variant is built `from` the production config (so it inherits the exact serializers
 * module, class discriminator and `explicitNulls` behaviour) and only FLIPS the forgiving flags.
 * Building it from prod means it can never silently diverge from how the app actually parses.
 *
 * Result: in production we stay forgiving; in CI, drift surfaces as a `SerializationException`.
 */
object ContractJson {
    val strict: Json = Json(from = JsonUtil.instance) {
        ignoreUnknownKeys = false   // server adds/renames a field -> unknown key -> throws
        isLenient = false           // require well-formed JSON
        coerceInputValues = false   // don't silently coerce null/invalid into a default
    }
}
