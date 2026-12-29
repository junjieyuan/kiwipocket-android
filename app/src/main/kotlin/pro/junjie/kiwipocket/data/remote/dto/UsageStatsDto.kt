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
 * 数组键名存在多种形态：线上实测（2026-12）为 `log_entries`，
 * 早期第三方实现报告 `log` / `audit_log`；此处三者同时解析，由 mapper 取首个非空者。
 */
@Serializable
data class AuditLogDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("log") val log: List<AuditLogEntryDto> = emptyList(),
    @SerialName("audit_log") val auditLog: List<AuditLogEntryDto> = emptyList(),
    /** 线上实测（2026-12）的真实数组键。 */
    @SerialName("log_entries") val logEntries: List<AuditLogEntryDto> = emptyList(),
) : KiwiVmResponse

/**
 * 单条审计记录。
 *
 * 线上实测（2026-12）形态：`{"timestamp": int, "requestor_ipv4": uint32,
 * "type": int, "summary": str}`；早期实现报告 `ip`（字符串）/ `details` /
 * `description` / `type`（字符串）。各形态全部解析，由 mapper 归一。
 */
@Serializable
data class AuditLogEntryDto(
    /** UNIX 秒时间戳。 */
    @SerialName("timestamp") val timestamp: Long? = null,
    /** 事件类型：线上为数字码（如 111 / 33），早期实现为字符串（power 等）；lenient 模式均归一为字符串。 */
    @SerialName("type") val type: String? = null,
    @SerialName("ip") val ip: String? = null,
    /** 线上实测的操作者 IP：uint32 整数（0 表示系统操作）；由 mapper 转为点分十进制。 */
    @SerialName("requestor_ipv4") val requestorIpv4: Long? = null,
    @SerialName("details") val details: String? = null,
    @SerialName("description") val description: String? = null,
    /** 线上实测的描述字段。 */
    @SerialName("summary") val summary: String? = null,
)
