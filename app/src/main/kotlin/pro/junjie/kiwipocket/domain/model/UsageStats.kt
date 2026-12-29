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
 * @param type 事件类型（线上为数字码字符串，如 "111"；早期实现为 power / reinstall 等）。
 * @param ip 关联的 IP 地址（线上 requestor_ipv4 整数归一为点分十进制；系统操作为 null）。
 * @param description 事件描述（服务端 summary / details / description 字段的归一值）。
 */
data class AuditLogEntry(
    val timestampEpochSeconds: Long? = null,
    val type: String? = null,
    val ip: String? = null,
    val description: String? = null,
)