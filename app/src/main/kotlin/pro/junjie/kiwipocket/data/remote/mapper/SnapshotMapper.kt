package pro.junjie.kiwipocket.data.remote.mapper

import pro.junjie.kiwipocket.data.remote.dto.BackupItemDto
import pro.junjie.kiwipocket.data.remote.dto.BackupListDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotItemDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotListDto
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.Snapshot

/**
 * 将快照 / 备份 DTO 映射为领域模型。
 *
 * 无 fileName / backupToken 的条目无法用于后续操作，予以过滤。
 */
fun SnapshotListDto.toDomain(): List<Snapshot> = snapshots.mapNotNull { it.toDomainOrNull() }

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

/** 将备份 DTO 映射为领域模型（无 backupToken 的条目无法用于后续操作，予以过滤）。 */
fun BackupListDto.toDomain(): List<Backup> = backups.mapNotNull { it.toDomainOrNull() }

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