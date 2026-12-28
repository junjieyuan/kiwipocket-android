package pro.junjie.kiwipocket.data.remote.mapper

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import pro.junjie.kiwipocket.data.remote.dto.GetNotificationPreferencesDto
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.domain.model.NotificationPreferences

/**
 * 将通知偏好 DTO 映射为领域模型。
 *
 * 线上核实（2026-12）`email_preferences` 为两层嵌套对象：
 * 分类（如 Bandwidth Alerts）→ 偏好 ID 键（如 bandwidth-usage-alert-40）→
 * `{friendly_description, is_enabled, changed_timestamp, s_value}`。
 *
 * 同时兼容早期文档 / 其他实现报告的扁平数组形态
 * （`[{"preference_id":0,"name":...,"state":1}]`，候选键 name / description /
 * friendly_description、state / enabled）。无偏好 ID 的条目无法用于更新，予以过滤。
 */
fun GetNotificationPreferencesDto.toDomain(): NotificationPreferences =
    NotificationPreferences(
        notificationEmail = notificationEmail,
        preferences = emailPreferences.toPreferenceList(),
    )

private fun JsonElement?.toPreferenceList(): List<NotificationPreference> =
    when (this) {
        is JsonObject ->
            flatMap { (category, items) ->
                (items as? JsonObject).orEmpty().mapNotNull { (key, value) ->
                    (value as? JsonObject)?.toPreferenceOrNull(preferenceId = key, category = category)
                }
            }
        is JsonArray ->
            mapNotNull { element ->
                val item = element as? JsonObject ?: return@mapNotNull null
                item.toPreferenceOrNull(
                    preferenceId = item.stringField("preference_id"),
                    category = null,
                )
            }
        else -> emptyList()
    }

private fun JsonObject.toPreferenceOrNull(
    preferenceId: String?,
    category: String?,
): NotificationPreference? {
    val id = preferenceId?.takeIf { it.isNotBlank() } ?: return null
    return NotificationPreference(
        preferenceId = id,
        category = category,
        // 名称候选键：friendly_description（线上实际）> name > description
        name = stringField("friendly_description") ?: stringField("name") ?: stringField("description"),
        // 状态候选键：is_enabled（线上实际）> state > enabled；0/1 标志，缺失保守视为未启用
        enabled = (intField("is_enabled") ?: intField("state") ?: intField("enabled")) == 1,
    )
}

/** 取字符串字段；数字键（如旧形态 preference_id: 0）也归一为字符串。 */
private fun JsonObject.stringField(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

/** 取 0/1 整型字段；字符串形态的 "1" 也兼容。 */
private fun JsonObject.intField(key: String): Int? =
    (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }