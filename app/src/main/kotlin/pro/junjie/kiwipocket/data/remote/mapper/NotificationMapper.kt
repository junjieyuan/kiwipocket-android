package pro.junjie.kiwipocket.data.remote.mapper

import pro.junjie.kiwipocket.data.remote.dto.GetNotificationPreferencesDto
import pro.junjie.kiwipocket.data.remote.dto.NotificationPreferenceDto
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.domain.model.NotificationPreferences

/**
 * 将通知偏好 DTO 映射为领域模型。
 *
 * 无 preference_id 的条目无法用于更新，予以过滤；
 * 名称与状态存在多个候选键（服务端版本差异），取第一个非空值归一。
 */
fun GetNotificationPreferencesDto.toDomain(): NotificationPreferences =
    NotificationPreferences(
        notificationEmail = notificationEmail,
        preferences = emailPreferences.mapNotNull { it.toDomainOrNull() },
    )

private fun NotificationPreferenceDto.toDomainOrNull(): NotificationPreference? {
    val id = preferenceId ?: return null
    return NotificationPreference(
        preferenceId = id,
        name = name ?: description ?: friendlyDescription,
        // state / enabled 为 0/1 标志；均缺失时保守视为未启用
        enabled = (state ?: enabled) == 1,
    )
}