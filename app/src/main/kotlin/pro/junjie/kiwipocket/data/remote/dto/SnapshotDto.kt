package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * 快照与备份相关 DTO。
 *
 * 响应结构参考官方 KiwiVM API 文档与第三方客户端实现。
 * `size` 在不同实现中可能为数字或字符串，Json 配置了 `isLenient` 可兼容两者；
 * `sticky` 为 0/1 标志：1 = 永不清理。
 *
 * 线上核实（2026-12）：`backup/list` 的 `backups` 实际为
 * **以 backupToken 为键的对象**（`{"tok": {"size":...}}`）而非数组；
 * `snapshot/list` 空列表时返回 `[]`，非空形态未核实（与 backups 同源，
 * 大概率为以 fileName 为键的对象）。故容器字段一律用 [JsonElement] 承接，
 * 由 mapper 归一数组 / 对象两种形态。
 */

/** snapshot/list 数组项：单个快照。 */
@Serializable
data class SnapshotItemDto(
    /** 快照文件名（delete / restore / toggleSticky / export 时使用）。 */
    @SerialName("fileName") val fileName: String? = null,
    /** 快照所属操作系统模板。 */
    @SerialName("os") val os: String? = null,
    /** 创建时填写的描述。 */
    @SerialName("description") val description: String? = null,
    /** 快照大小（字节）。 */
    @SerialName("size") val size: Long? = null,
    /** 校验和。 */
    @SerialName("md5") val md5: String? = null,
    /** 1 = sticky（永不清理），0 = 会被自动清理。 */
    @SerialName("sticky") val sticky: Int? = null,
    /** 距自动清理的剩余天数（sticky 快照无此限制）。 */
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