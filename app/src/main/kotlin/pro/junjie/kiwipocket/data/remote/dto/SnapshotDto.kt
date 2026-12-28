package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * 快照与备份相关 DTO。
 *
 * 响应结构参考官方 KiwiVM API 文档与第三方客户端实现。
 *
 * 线上实测（2026-12-28，创建真实快照后核实 snapshot/list 非空形态）：
 * - `snapshots` / `backups` 容器：snapshot/list 非空时为**数组**（与早期文档、
 *   Go SDK 一致）；backup/list 为**以 backupToken 为键的对象**。容器字段一律用
 *   [JsonElement] 承接，由 mapper 归一两种形态（防御服务端版本差异）；
 * - `sticky` 实际返回**布尔**（早期文档为 0/1），由 [StickySerializer] 兼容两者；
 * - `purgesIn` 单位为**秒**（实测 2591818 ≈ 30 天保留期倒计时），非「天」；
 * - `description` 为 **base64 编码**返回，由 mapper 尝试解码并回退原文；
 * - `size` 为字符串（Json 配置了 `isLenient` 兼容）；`uncompressed` 为未压缩字节数。
 */

/**
 * `sticky` 字段序列化器：线上返回布尔，早期文档 / 其他实现为 0/1（或字符串），
 * 兼容两种形态；无法识别的值按 null 处理。
 */
object StickySerializer : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("sticky", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean? {
        // 本项目仅使用 Json 解码器；其他格式按无法识别处理（null）
        val element = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return null
        return when (element) {
            is JsonPrimitive ->
                when (element.content.trim().lowercase()) {
                    "1", "true" -> true
                    "0", "false" -> false
                    else -> null
                }
            else -> null
        }
    }

    override fun serialize(encoder: Encoder, value: Boolean?) {
        if (encoder is JsonEncoder) {
            encoder.encodeJsonElement(value?.let { JsonPrimitive(it) } ?: JsonNull)
        } else {
            when (value) {
                true -> encoder.encodeBoolean(true)
                false -> encoder.encodeBoolean(false)
                null -> encoder.encodeNull()
            }
        }
    }
}

/** snapshot/list 数组项：单个快照。 */
@Serializable
data class SnapshotItemDto(
    /** 快照文件名（delete / restore / toggleSticky / export 时使用）。 */
    @SerialName("fileName") val fileName: String? = null,
    /** 快照所属操作系统模板。 */
    @SerialName("os") val os: String? = null,
    /** 创建时填写的描述；线上以 base64 编码返回（mapper 尝试解码，失败回退原文）。 */
    @SerialName("description") val description: String? = null,
    /** 快照大小（压缩后字节数；线上为字符串，isLenient 兼容）。 */
    @SerialName("size") val size: Long? = null,
    /** 未压缩大小（字节；线上实测存在，暂无 UI 用途）。 */
    @SerialName("uncompressed") val uncompressed: Long? = null,
    /** 校验和。 */
    @SerialName("md5") val md5: String? = null,
    /** true = sticky（永不清理），false = 会被自动清理；兼容 0/1 形态。 */
    @Serializable(with = StickySerializer::class)
    @SerialName("sticky") val sticky: Boolean? = null,
    /** 距自动清理的剩余**秒**数（线上实测；sticky 快照无此字段）。 */
    @SerialName("purgesIn") val purgesIn: Int? = null,
    /** HTTP 下载链接。 */
    @SerialName("downloadLink") val downloadLink: String? = null,
    /** HTTPS 下载链接。 */
    @SerialName("downloadLinkSSL") val downloadLinkSSL: String? = null,
)

/** snapshot/list 的响应 DTO。`snapshots` 为数组或以 fileName 为键的对象，由 mapper 归一。 */
@Serializable
data class SnapshotListDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("snapshots") val snapshots: JsonElement? = null,
) : KiwiVmResponse

/** snapshot/create 的响应 DTO（完成后通过邮件通知）。 */
@Serializable
data class SnapshotCreateDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 快照完成后的通知邮箱。 */
    @SerialName("notificationEmail") val notificationEmail: String? = null,
) : KiwiVmResponse

/** snapshot/export 的响应 DTO：跨实例导入用的 token。 */
@Serializable
data class SnapshotExportDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 导入 token（在目标实例上通过 snapshot/import 使用）。 */
    @SerialName("token") val token: String? = null,
) : KiwiVmResponse

/** backup/list 数组项：单个自动备份。 */
@Serializable
data class BackupItemDto(
    /** 备份 token（copyToSnapshot 时使用）。 */
    @SerialName("backupToken") val backupToken: String? = null,
    /** 备份大小（字节）。 */
    @SerialName("size") val size: Long? = null,
    /** 备份所属操作系统模板。 */
    @SerialName("os") val os: String? = null,
    /** 校验和。 */
    @SerialName("md5") val md5: String? = null,
    /** 创建时间（UNIX 秒）。 */
    @SerialName("timestamp") val timestamp: Long? = null,
)

/** backup/list 的响应 DTO。`backups` 为数组或以 backupToken 为键的对象，由 mapper 归一。 */
@Serializable
data class BackupListDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("backups") val backups: JsonElement? = null,
) : KiwiVmResponse

/** snapshot/delete / restore / toggleSticky / import 及 backup/copyToSnapshot 的响应 DTO。 */
@Serializable
data class SnapshotActionDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse