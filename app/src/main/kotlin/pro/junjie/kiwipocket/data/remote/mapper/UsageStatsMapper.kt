package pro.junjie.kiwipocket.data.remote.mapper

import pro.junjie.kiwipocket.data.remote.dto.AuditLogEntryDto
import pro.junjie.kiwipocket.data.remote.dto.AuditLogDto
import pro.junjie.kiwipocket.data.remote.dto.RawUsageStatDto
import pro.junjie.kiwipocket.data.remote.dto.RawUsageStatsDto
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.UsageStatPoint

/** 将详细用量统计 DTO 映射为领域模型（过滤无时间戳的残缺采样点，按时间升序）。 */
fun RawUsageStatsDto.toDomain(): List<UsageStatPoint> =
    data
        .mapNotNull { it.toDomainOrNull() }
        .sortedBy { it.timestampEpochSeconds }

private fun RawUsageStatDto.toDomainOrNull(): UsageStatPoint? {
    val ts = timestamp ?: return null
    return UsageStatPoint(
        timestampEpochSeconds = ts,
        cpuUsagePercent = cpuUsage,
        networkInBytes = networkInBytes,
        networkOutBytes = networkOutBytes,
        diskReadBytes = diskReadBytes,
        diskWriteBytes = diskWriteBytes,
    )
}

/**
 * 将审计日志 DTO 映射为领域模型。
 *
 * 数组键名兼容 `log_entries`（线上实测）/ `log` / `audit_log`（取首个非空者）；
 * IP 兼容 `ip`（字符串）/ `requestor_ipv4`（uint32 整数）；
 * 描述字段兼容 `details` / `description` / `summary`（线上实测）。
 */
fun AuditLogDto.toDomain(): List<AuditLogEntry> {
    val entries = log.ifEmpty { auditLog.ifEmpty { logEntries } }
    return entries.map { it.toDomain() }
}

private fun AuditLogEntryDto.toDomain(): AuditLogEntry =
    AuditLogEntry(
        timestampEpochSeconds = timestamp,
        type = type,
        // 线上实测 IP 为 requestor_ipv4（uint32 整数）；0 为系统操作，视为无关联 IP。
        ip = ip ?: requestorIpv4?.toIpv4OrNull(),
        description = details ?: description ?: summary,
    )

/** uint32 整数转点分十进制 IPv4；0（系统操作）与超出 uint32 范围的值视为无效。 */
private fun Long.toIpv4OrNull(): String? {
    if (this <= 0 || this > 0xFFFF_FFFFL) return null
    return (0..3).joinToString(".") { octet ->
        ((this shr (8 * (3 - octet))) and 0xFF).toString()
    }
}
