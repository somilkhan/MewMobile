package com.nuvio.app.core.ui

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Mew Studio enums persist a stable lowercase [id] instead of the Kotlin name, so entries can be renamed
 * or reordered without breaking stored payloads, backups or share codes.
 */
internal interface MewStableEnum {
    val id: String
}

/**
 * Lenient enum serializer (DECISIONS D1): an unknown or future id decodes to [fallback] instead of
 * failing the whole section. Subclass once per enum as an `object` and reference it from
 * `@Serializable(with = ...)`.
 */
internal open class MewLenientEnumSerializer<T>(
    serialName: String,
    private val values: () -> List<T>,
    private val fallback: () -> T,
) : KSerializer<T> where T : Enum<T>, T : MewStableEnum {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.nuvio.app.mew.$serialName", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: T) {
        encoder.encodeString(value.id)
    }

    override fun deserialize(decoder: Decoder): T {
        val raw = decoder.decodeString()
        return values().firstOrNull { it.id == raw } ?: fallback()
    }
}

internal fun <T> List<T>.mewFromId(id: String?, fallback: T): T where T : Enum<T>, T : MewStableEnum =
    firstOrNull { it.id == id } ?: fallback
