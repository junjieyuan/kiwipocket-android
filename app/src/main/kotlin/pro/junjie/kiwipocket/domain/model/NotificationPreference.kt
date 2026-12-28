package pro.junjie.kiwipocket.domain.model

/**
 * 单条邮件通知偏好（对应 KiwiVM kiwivm/getNotificationPreferences）。
 *
 * @param preferenceId 偏好 ID（更新时回传）。线上实际为字符串键
 *   （如 `bandwidth-usage-alert-40`）；兼容旧形态时可能是数字键的字符串形式。
 * @param category 服务端提供的分类（如 Bandwidth Alerts / Security Notifications）；
 *   旧扁平形态无分类时为 null。
 * @param name 服务端提供的可读名称（friendly_description）；缺失时 UI 回退为「通知 #ID」。
 * @param enabled 是否启用（is_enabled == 1）。
 */
data class NotificationPreference(
    val preferenceId: String,
    val category: String? = null,
    val name: String? = null,
    val enabled: Boolean = false,
)

/**
 * 通知偏好集合（对应 KiwiVM kiwivm/getNotificationPreferences）。
 *
 * @param notificationEmail 接收通知的邮箱。
 * @param preferences 各项通知偏好（保持服务端返回顺序）。
 */
data class NotificationPreferences(
    val notificationEmail: String? = null,
    val preferences: List<NotificationPreference> = emptyList(),
)