package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 电源操作（start / stop / restart 等）的响应 DTO。 */
@Serializable
data class PowerActionDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse