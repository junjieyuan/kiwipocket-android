package pro.junjie.kiwipocket.domain.model

/**
 * 操作系统重装结果（对应 KiwiVM reinstallOS）。
 *
 * 安全说明：[rootPassword] 为敏感凭证，展示后不应写入日志或持久化。
 *
 * @param rootPassword 重装后新生成的 root 密码。
 * @param sshPort SSH 端口。
 * @param notificationEmail 重装完成时发送通知的邮箱。
 */
data class ReinstallResult(
    val rootPassword: String? = null,
    val sshPort: Int? = null,
    val notificationEmail: String? = null,
)