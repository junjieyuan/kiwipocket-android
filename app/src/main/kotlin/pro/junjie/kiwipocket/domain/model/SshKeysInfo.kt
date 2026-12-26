package pro.junjie.kiwipocket.domain.model

/**
 * SSH 密钥信息（对应 KiwiVM getSshKeys）。
 *
 * 安全说明：所有字段均为敏感凭证，仅用于界面一次性展示与复制，
 * 不应写入日志或持久化存储。
 *
 * @param veidKeys VEID 级密钥（账单门户按 VEID 设置）。
 * @param userKeys 账户级密钥（账单门户按账户设置）。
 * @param preferredKeys 实例级密钥（per-VM，始终优先于账户级密钥）。
 * @param shortenedVeidKeys VEID 级密钥的视觉缩短展示版本。
 * @param shortenedUserKeys 账户级密钥的视觉缩短展示版本。
 * @param shortenedPreferredKeys 实例级密钥的视觉缩短展示版本。
 */
data class SshKeysInfo(
    val veidKeys: String? = null,
    val userKeys: String? = null,
    val preferredKeys: String? = null,
    val shortenedVeidKeys: String? = null,
    val shortenedUserKeys: String? = null,
    val shortenedPreferredKeys: String? = null,
)