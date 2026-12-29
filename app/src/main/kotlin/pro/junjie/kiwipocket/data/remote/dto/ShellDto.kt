package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * basicShell/exec 的响应 DTO。
 *
 * 注意：这里的 `error` 是**命令退出码**（0 = 成功），而非 API 错误码
 * （如 `ls /nonexistent` 返回 2），因此刻意不实现 [KiwiVmResponse]，
 * 仓库层解析时不得按错误码抛异常，而是原样返回给终端 UI 展示。
 */
@Serializable
data class BasicShellExecDto(
    @SerialName("error") val exitCode: Int = 0,
    @SerialName("message") val output: String? = null,
)

/** basicShell/cd 的响应 DTO：返回切换后的工作目录（pwd）。 */
@Serializable
data class BasicShellCdDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("pwd") val pwd: String? = null,
) : KiwiVmResponse