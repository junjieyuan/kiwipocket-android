package pro.junjie.kiwipocket.data.remote.mapper

import pro.junjie.kiwipocket.data.remote.dto.GetPolicyViolationsDto
import pro.junjie.kiwipocket.data.remote.dto.GetSuspensionDetailsDto
import pro.junjie.kiwipocket.data.remote.dto.PolicyViolationRecordDto
import pro.junjie.kiwipocket.data.remote.dto.RateLimitStatusDto
import pro.junjie.kiwipocket.data.remote.dto.SuspensionRecordDto
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.model.SuspensionRecord

/**
 * 将暂停详情 DTO 映射为领域模型。
 *
 * 无 record_id 的记录无法用于 unsuspend，予以过滤；
 * evidence 映射的键（evidence_record_id 字符串）解析为 Long，无法解析的条目丢弃。
 */
fun GetSuspensionDetailsDto.toDomain(): SuspensionDetails {
    val evidenceById =
        evidence.mapNotNull { (key, text) ->
            key.toLongOrNull()?.let { it to text }
        }.toMap()
    return SuspensionDetails(
        suspensionCount = suspensionCount,
        totalAbusePoints = totalAbusePoints,
        maxAbusePoints = maxAbusePoints,
        suspensions = suspensions.mapNotNull { it.toDomainOrNull() },
        evidence = evidenceById,
    )
}

private fun SuspensionRecordDto.toDomainOrNull(): SuspensionRecord? {
    val id = recordId ?: return null
    return SuspensionRecord(
        recordId = id,
        flag = flag,
        // is_soft 为 0/1 标志；缺失时保守视为不可 API 解除
        isSoft = isSoft == 1,
        evidenceRecordId = evidenceRecordId,
        abusePoints = abusePoints,
    )
}

/** 将政策违规 DTO 映射为领域模型（无 record_id 的记录无法用于 resolve，予以过滤）。 */
fun GetPolicyViolationsDto.toDomain(): List<PolicyViolation> =
    policyViolations.mapNotNull { it.toDomainOrNull() }

private fun PolicyViolationRecordDto.toDomainOrNull(): PolicyViolation? {
    val id = recordId ?: return null
    return PolicyViolation(
        recordId = id,
        timestampEpochSeconds = timestamp,
        suspendAtEpochSeconds = suspendAt,
        flag = flag,
        isSoft = isSoft == 1,
        abusePoints = abusePoints,
        evidenceData = evidenceData,
    )
}

/** 将速率限制 DTO 映射为领域模型。 */
fun RateLimitStatusDto.toDomain(): RateLimitStatus =
    RateLimitStatus(
        remainingPoints15min = remainingPoints15min,
        remainingPoints24h = remainingPoints24h,
    )