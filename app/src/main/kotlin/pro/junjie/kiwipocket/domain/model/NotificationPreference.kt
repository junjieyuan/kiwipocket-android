package pro.junjie.kiwipocket.domain.model

/**
 * 单条邮件通知偏好（对应 KiwiVM email_preferences 数组项）。
 *
 * @param preferenceId 偏好 ID（更新时使用）。
 * @param name 服务端提供的可读名称；缺失时 UI 回退为「通知 #ID」。
 * @param enabled 是否启用。
 */
data class NotificationPreference(
    val preferenceId: Int,
    val name: String? = null,
    val enabled: Boolean = false,
)

/**
 * 通知偏好集合（对应 KiwiVM kiwivm/getNotificationPreferences）。
 *
 * @param notificationEmail 接收通知的邮箱。
 * @param preferences 各项通知偏好。
 */
data class NotificationPreferences(
    val notificationEmail: String? = null,
    val preferences: List<NotificationPreference> = emptyList(),
)