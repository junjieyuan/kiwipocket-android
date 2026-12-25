package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * reinstallOS 的响应 DTO。
 *
 * 安全说明：[rootPassword] 为一次性生成的敏感凭证，仅在需要时展示给用户，
 * 严禁写入日志或持久化存储。
 */
@Serializable
data class ReinstallOsDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("rootPassword") val rootPassword: String? = null,
    @SerialName("sshPort") val sshPort: Int? = null,
    @SerialName("notificationEmail") val notificationEmail: String? = null,
) : KiwiVmResponse