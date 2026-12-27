package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 通知设置相关 DTO。
 *
 * 官方文档对 email_preferences 数组项的字段命名描述较简略，且不同实现报告的键名不一致，
 * 这里同时解析多个候选键（name / description / friendly_description、state / enabled），
 * 由 mapper 归一，避免字段漂移导致功能失效。
 */

/** 单条邮件通知偏好（email_preferences 数组项）。 */
@Serializable
data class NotificationPreferenceDto(
    /** 偏好 ID（setNotificationPreferences 时使用）。 */
    @SerialName("preference_id") val preferenceId: Int? = null,
    // 以下为名称候选键，取第一个非空值展示
    @SerialName("name") val name: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("friendly_description") val friendlyDescription: String? = null,
    // 以下为状态候选键（0/1），取第一个非空值
    @SerialName("state") val state: Int? = null,
    @SerialName("enabled") val enabled: Int? = null,
)

/** kiwivm/getNotificationPreferences 的响应 DTO。 */
@Serializable
data class GetNotificationPreferencesDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 各项通知偏好及状态。 */
    @SerialName("email_preferences") val emailPreferences: List<NotificationPreferenceDto> = emptyList(),
    /** 接收通知的邮箱。 */
    @SerialName("notificationEmail") val notificationEmail: String? = null,
) : KiwiVmResponse

/** kiwivm/setNotificationPreferences 的响应 DTO（仅关心成功与否）。 */
@Serializable
data class SetNotificationPreferencesDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse