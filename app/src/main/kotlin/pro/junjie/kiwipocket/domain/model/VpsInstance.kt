package pro.junjie.kiwipocket.domain.model

/**
 * 用户管理的一个 VPS 实例。
 *
 * 注意：该模型刻意[不包含] API 凭证。`veid` / `api_key` 加密存储，仅在数据层发起请求时解密，
 * 绝不进入 UI 状态，避免通过截图、日志或状态保存泄漏。
 */
data class VpsInstance(
    val id: Long,
    val nickname: String,
    val veid: String,
    val createdAt: Long,
)