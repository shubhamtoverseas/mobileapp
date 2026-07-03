package ai.maidmatch.`object`


import ai.maidmatch.enums.MessageStatus
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object MessageStatusSerializer : KSerializer<MessageStatus> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("MessageStatus", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): MessageStatus {
        return when (decoder.decodeInt()) {
            0 -> MessageStatus.SENDING
            1 -> MessageStatus.SENT
            2 -> MessageStatus.READ
            else -> MessageStatus.SENT
        }
    }

    override fun serialize(encoder: Encoder, value: MessageStatus) {
        val intValue = when (value) {
            MessageStatus.SENDING -> 0
            MessageStatus.SENT -> 1
            MessageStatus.READ -> 2
        }
        encoder.encodeInt(intValue)
    }
}