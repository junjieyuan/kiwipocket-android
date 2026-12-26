package pro.junjie.kiwipocket.domain.model

/**
 * 单个采样点的详细用量数据（对应 KiwiVM getRawUsageStats 的 data 数组项）。
 *
 * @param timestampEpochSeconds 采样时间（UNIX 秒）。
 * @param cpuUsagePercent CPU 使用率（百分比）。
 * @param networkInBytes 该采样周期内流入字节数。
 * @param networkOutBytes 该采样周期内流出字节数。
 * @param diskReadBytes 该采样周期内磁盘读取字节数。
 * @param diskWriteBytes 该采样周期内磁盘写入字节数。
 */
data class UsageStatPoint(
    val timestampEpochSeconds: Long,
    val cpuUsagePercent: Long? = null,
    val networkInBytes: Long? = null,
    val networkOutBytes: Long? = null,
    val diskReadBytes: Long? = null,
    val diskWriteBytes: Long? = null,
)

/**
 * 单条审计日志（对应 KiwiVM getAuditLog）。
 *
 * @param timestampEpochSeconds 事件时间（UNIX 秒）。
 * @param type 事件类型（如 power / reinstall）。
 * @param ip 关联的 IP 地址。
 * @param description 事件描述（服务端 details / description 字段的归一值）。
 */
data class AuditLogEntry(
    val timestampEpochSeconds: Long? = null,
    val type: String? = null,
    val ip: String? = null,
    val description: String? = null,
)