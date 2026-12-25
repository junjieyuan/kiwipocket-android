package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** getAvailableOS 的响应 DTO。 */
@Serializable
data class AvailableOsDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("installed") val installed: String? = null,
    @SerialName("templates") val templates: List<String> = emptyList(),
) : KiwiVmResponse