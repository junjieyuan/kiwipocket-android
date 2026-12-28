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
        // 线上 description 为 base64 编码；解码失败 / 结果非法时回退原文
        description = description?.let(::decodeDescription),
        sizeBytes = size,
        uncompressedBytes = uncompressed,
        md5 = md5,
        // sticky 线上为布尔（兼容 0/1，见 StickySerializer）；缺失时保守视为非 sticky
        sticky = sticky == true,
        // 线上 purgesIn 单位为秒（实测 30 天倒计时 ≈ 2592000），向上取整换算为剩余天数
        purgesInDays = purgesIn?.let { ((it + 86399L) / 86400L).toInt().coerceAtLeast(0) },
        downloadLink = downloadLink,
        downloadLinkSsl = downloadLinkSSL,
    )
}

/**
 * 尝试将 base64 编码的 description 解码为原文（线上实测 snapshot/list 以 base64 返回）。
 *
 * 仅在字符集合法且长度为 4 的倍数时尝试解码；解码结果为非法 UTF-8、含替换符
 * 或控制字符时视为解码失败，回退原文（普通文本描述几乎不会同时满足这些条件）。
 */
private fun decodeDescription(raw: String): String {
    if (raw.length < 4 || raw.length % 4 != 0 || !raw.all { BASE64_CHARS.indexOf(it) >= 0 }) {
        return raw
    }
    val decoded = base64DecodeOrNull(raw) ?: return raw
    val text = decoded.toString(Charsets.UTF_8)
    val valid =
        text.isNotBlank() &&
            !text.contains('\uFFFD') &&
            text.all { it.isWhitespace() || !it.isISOControl() }
    return if (valid) text else raw
}

private const val BASE64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

/** 纯 Kotlin base64 解码（minSdk 24，java.util.Base64 需 API 26）；输入非法时返回 null。 */
private fun base64DecodeOrNull(input: String): ByteArray? {
    val output = ArrayList<Byte>(input.length / 4 * 3)
    var i = 0
    while (i < input.length) {
        val chunk = input.substring(i, i + 4)
        i += 4
        val padding = chunk.count { it == '=' }
        // 填充只允许出现在末块末尾且不超过 2 个；若 '=' 出现在其他位置，
        // 下方 values 解码会因不在字符集内而返回 null
        if (padding > 2) return null
        val values = chunk.take(4 - padding).map { BASE64_CHARS.indexOf(it) }
        if (values.any { it < 0 }) return null
        var bits = 0
        for (v in values) bits = (bits shl 6) or v
        bits = bits shl (24 - values.size * 6)
        output.add(((bits shr 16) and 0xFF).toByte())
        if (values.size >= 2) output.add(((bits shr 8) and 0xFF).toByte())
        if (values.size >= 3) output.add((bits and 0xFF).toByte())
    }
    return output.toByteArray()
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