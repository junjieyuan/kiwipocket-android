package pro.junjie.kiwipocket.domain.model

/**
 * basicShell/exec 的执行结果：KiwiVM 单条命令同步执行返回。
 *
 * 该接口无会话与交互式 TTY，仅适合单条命令的控制台式调用。
 *
 * @param exitCode 命令退出码（0 = 成功）；对应响应的 `error` 字段，并非 API 错误码。
 * @param output 控制台输出（响应的 `message` 字段）；可能为 null 或空串。
 */
data class ShellExecResult(
    val exitCode: Int,
    val output: String? = null,
)