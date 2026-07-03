package ai.maidmatch.`object`

import androidx.databinding.ObservableField
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object ObservableFieldSerializer : KSerializer<ObservableField<String>> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("ObservableField", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ObservableField<String>) {
        encoder.encodeString(value.get() ?: "")
    }

    override fun deserialize(decoder: Decoder): ObservableField<String> {
        return ObservableField(decoder.decodeString())
    }
}
