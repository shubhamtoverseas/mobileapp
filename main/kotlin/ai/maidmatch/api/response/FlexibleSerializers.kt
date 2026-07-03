package ai.maidmatch.api.response

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Reads the backend "status" field, which is usually a number (e.g. 1, 2) but on some validation
 * error responses comes back as a boolean — e.g. {"status": false, "message": "...", "data": []}.
 * Booleans map to 1 / 0 so existing `statusValue == N` checks keep working; a numeric string is
 * parsed, and anything else (object / array) becomes 0. Without this, kotlinx throws a hard
 * `JsonDecodingException: Unexpected symbol 'f' in numeric literal at path: $.status` (which then
 * surfaced as an empty error message instead of the backend's validation text).
 *
 * Non-generic & concrete (kapt-safe); kotlinx wraps the nullability of the `Int?` property itself.
 */
object FlexibleIntSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int {
        val json = decoder as? JsonDecoder ?: return decoder.decodeInt()
        val prim = json.decodeJsonElement() as? JsonPrimitive ?: return 0
        return when {
            prim.isString -> prim.content.toIntOrNull() ?: 0
            prim.booleanOrNull != null -> if (prim.booleanOrNull == true) 1 else 0
            else -> prim.intOrNull ?: 0
        }
    }

    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeInt(value)
}
