package pro.junjie.kiwipocket.data.remote.mapper

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import pro.junjie.kiwipocket.data.remote.dto.BackupItemDto
import pro.junjie.kiwipocket.data.remote.dto.BackupListDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotItemDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotListDto
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.Snapshot

/**
 * 将快照 / 备份 DTO 映射为领域模型。
 *
 * 服务端 `snapshots` / `backups` 容器存在两种形态（线上核实 backups 为对象形态）：
 * - 数组：`[{...}, {...}]`
 * - 以 fileName / backupToken 为键的对象：`{"snap-1.tar.gz": {...}}`
 *
 * [toContainerItems] 统一归一为条目列表：对象形态下若条目自身缺少标识键字段
 * （fileName / backupToken），用外层键补齐。无法解析或无标识键的条目予以过滤。
 */
fun SnapshotListDto.toDomain(json: Json): List<Snapshot> =
    snapshots.toContainerItems(json, SnapshotItemDto.serializer(), "fileName") { it.fileName }
        .mapNotNull { it.toDomainOrNull() }

private fun SnapshotItemDto.toDomainOrNull(): Snapshot? {
    val name = fileName?.takeIf { it.isNotBlank() } ?: return null
    return Snapshot(
        fileName = name,
        os = os,
        description = description,
        sizeBytes = size,
        md5 = md5,
        // sticky 为 0/1 标志；缺失时保守视为非 sticky
        sticky = sticky == 1,
        purgesInDays = purgesIn,
        downloadLink = downloadLink,
        downloadLinkSsl = downloadLinkSSL,
    )
}

/** 将备份 DTO 映射为领域模型。容器形态归一同 [SnapshotListDto.toDomain]。 */
fun BackupListDto.toDomain(json: Json): List<Backup> =
    backups.toContainerItems(json, BackupItemDto.serializer(), "backupToken") { it.backupToken }
        .mapNotNull { it.toDomainOrNull() }

private fun BackupItemDto.toDomainOrNull(): Backup? {
    val token = backupToken?.takeIf { it.isNotBlank() } ?: return null
    return Backup(
        backupToken = token,
        sizeBytes = size,
        os = os,
        md5 = md5,
        timestampEpochSeconds = timestamp,
    )
}

/**
 * 将 `snapshots` / `backups` 容器（数组或以标识键为键的对象）归一为条目列表。
 *
 * @param serializer 条目反序列化器。
 * @param keyField 对象形态下用作标识的键字段名（fileName / backupToken）；
 *   条目自身缺少该字段时用外层键补齐。
 * @param identifier 从条目取标识值，用于过滤无标识的残缺条目。
 */
private fun <T : Any> JsonElement?.toContainerItems(
    json: Json,
    serializer: KSerializer<T>,
    keyField: String,
    identifier: (T) -> String?,
): List<T> =
    when {
        this == null -> emptyList()
        this is JsonArray -> mapNotNull { decodeItem(json, serializer, identifier, it as? JsonObject) }
        this is JsonObject ->
            mapNotNull { (key, value) ->
                val item = value as? JsonObject ?: return@mapNotNull null
                // 对象形态：条目缺少标识字段时用外层键（快照文件名 / 备份 token）补齐
                val withKey =
                    if (item.containsKey(keyField)) {
                        item
                    } else {
                        JsonObject(item.toMutableMap().apply { put(keyField, JsonPrimitive(key)) })
                    }
                decodeItem(json, serializer, identifier, withKey)
            }
        else -> emptyList()
    }

/** 解码单个条目；解析失败或标识缺失（如空 fileName）时返回 null 予以过滤。 */
private fun <T : Any> decodeItem(
    json: Json,
    serializer: KSerializer<T>,
    identifier: (T) -> String?,
    element: JsonObject?,
): T? =
    element
        ?.let { runCatching { json.decodeFromJsonElement(serializer, it) }.getOrNull() }
        ?.takeIf { !identifier(it).isNullOrBlank() }