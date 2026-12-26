package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * resetRootPassword 的响应 DTO。
 *
 * 安全说明：[password] 为新生成的敏感凭证，仅在需要时一次性展示给用户，
 * 严禁写入日志或持久化存储。
 */
@Serializable
data class ResetRootPasswordDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("password") val password: String? = null,
) : KiwiVmResponse