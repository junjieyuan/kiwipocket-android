package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * 通知设置相关 DTO。
 *
 * 线上核实（2026-12）：`kiwivm/getNotificationPreferences` 的
 * `email_preferences` 实际为**两层嵌套对象**，而非扁平数组：
 *
 * ```json
 * {
 *   "email_preferences": {
 *     "Bandwidth Alerts": {
 *       "bandwidth-usage-alert-40": {
 *         "friendly_description": "Bandwidth usage alert at 40% threshold",
 *         "is_enabled": 1,
 *         "changed_timestamp": 1778378650,
 *         "s_value": ""
 *       }
 *     }
 *   }
 * }
 * ```
 *
 * 外层键为分类（Bandwidth Alerts / Security Notifications / System Notifications /
 * Miscellaneous），内层键为偏好 ID（字符串，setNotificationPreferences 时回传），
 * 状态键为 `is_enabled`（0/1）。早期文档/实现报告的扁平数组形态（preference_id /
 * name / state 等）仍可能出现在其他环境，故容器用 [JsonElement] 承接，
 * 由 mapper 归一两种形态。`s_value` / `changed_timestamp` 当前无 UI 用途，暂不映射。
 */

/** kiwivm/getNotificationPreferences 的响应 DTO。 */
@Serializable
data class GetNotificationPreferencesDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 通知偏好容器：分类嵌套对象（线上实际形态）或扁平数组（兼容旧形态），由 mapper 归一。 */
    @SerialName("email_preferences") val emailPreferences: JsonElement? = null,
    /** 接收通知的邮箱。 */
    @SerialName("notificationEmail") val notificationEmail: String? = null,
) : KiwiVmResponse

/** kiwivm/setNotificationPreferences 的响应 DTO（仅关心成功与否）。 */
@Serializable
data class SetNotificationPreferencesDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse