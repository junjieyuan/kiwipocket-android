package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * getRawUsageStats 的响应 DTO（对应 KiwiVM 面板 Detailed Statistics）。
 *
 * 字段结构经多个第三方 KiwiVM 客户端实现交叉核实；所有字段可空以容忍
 * 服务端版本差异（Json 已启用 ignoreUnknownKeys）。
 */
@Serializable
data class RawUsageStatsDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("vm_type") val vmType: String? = null,
    @SerialName("data") val data: List<RawUsageStatDto> = emptyList(),
) : KiwiVmResponse

/** 单个采样点的用量数据。 */
@Serializable
data class RawUsageStatDto(
    /** UNIX 秒时间戳。 */
    @SerialName("timestamp") val timestamp: Long? = null,
    /** CPU 使用率（百分比）。 */
    @SerialName("cpu_usage") val cpuUsage: Long? = null,
    @SerialName("network_in_bytes") val networkInBytes: Long? = null,
    @SerialName("network_out_bytes") val networkOutBytes: Long? = null,
    @SerialName("disk_read_bytes") val diskReadBytes: Long? = null,
    @SerialName("disk_write_bytes") val diskWriteBytes: Long? = null,
)

/**
 * getAuditLog 的响应 DTO（对应 KiwiVM 面板 Audit Log）。
 *
 * 不同第三方实现报告的数组键名不一致（`log` / `audit_log`），
 * 此处同时解析两个键，由仓库层取非空者。
 */
@Serializable
data class AuditLogDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("log") val log: List<AuditLogEntryDto> = emptyList(),
    @SerialName("audit_log") val auditLog: List<AuditLogEntryDto> = emptyList(),
) : KiwiVmResponse

/**
 * 单条审计记录。
 *
 * 各实现报告的描述字段不一致（`details` / `description`），全部解析、由仓库层归一。
 */
@Serializable
data class AuditLogEntryDto(
    /** UNIX 秒时间戳。 */
    @SerialName("timestamp") val timestamp: Long? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("ip") val ip: String? = null,
    @SerialName("details") val details: String? = null,
    @SerialName("description") val description: String? = null,
)