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
 * 数组键名兼容 `log` / `audit_log`；描述字段兼容 `details` / `description`。
 */
fun AuditLogDto.toDomain(): List<AuditLogEntry> {
    val entries = log.ifEmpty { auditLog }
    return entries.map { it.toDomain() }
}

private fun AuditLogEntryDto.toDomain(): AuditLogEntry =
    AuditLogEntry(
        timestampEpochSeconds = timestamp,
        type = type,
        ip = ip,
        description = details ?: description,
    )