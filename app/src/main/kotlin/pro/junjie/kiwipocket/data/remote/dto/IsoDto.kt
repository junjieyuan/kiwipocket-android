package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** iso/mount 与 iso/unmount 的响应 DTO（仅关心成功与否）。 */
@Serializable
data class IsoActionDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse