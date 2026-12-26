package pro.junjie.kiwipocket.domain.model

/**
 * 单条暂停（滥用）记录（对应 KiwiVM getSuspensionDetails 的 suspensions 数组项）。
 *
 * @param recordId 案件 ID（unsuspend 时使用）。
 * @param flag 滥用类型（如 copyright / spam / phishing）。
 * @param isSoft true = 可通过 API 解除；false = 需联系客服。
 * @param evidenceRecordId 关联的投诉详情 ID。
 * @param abusePoints 本次事件计入的滥用积分。
 */
data class SuspensionRecord(
    val recordId: Long,
    val flag: String? = null,
    val isSoft: Boolean = false,
    val evidenceRecordId: Long? = null,
    val abusePoints: Long? = null,
)

/**
 * 暂停详情（对应 KiwiVM getSuspensionDetails）。
 *
 * @param suspensionCount 本年度暂停次数。
 * @param totalAbusePoints 本年度累计滥用积分。
 * @param maxAbusePoints 套餐允许的本年度滥用积分上限。
 * @param suspensions 待处理的暂停记录。
 * @param evidence 投诉完整文本，键为 [SuspensionRecord.evidenceRecordId]。
 */
data class SuspensionDetails(
    val suspensionCount: Int? = null,
    val totalAbusePoints: Long? = null,
    val maxAbusePoints: Long? = null,
    val suspensions: List<SuspensionRecord> = emptyList(),
    val evidence: Map<Long, String> = emptyMap(),
)

/**
 * 单条政策违规记录（对应 KiwiVM getPolicyViolations）。
 *
 * @param recordId 案件 ID（resolvePolicyViolation 时使用）。
 * @param timestampEpochSeconds 创建时间（UNIX 秒）。
 * @param suspendAtEpochSeconds 若不处理将被暂停的时间（UNIX 秒）。
 * @param flag 滥用类型。
 * @param isSoft true = 可通过 API 标记已处理；false = 需联系客服。
 * @param abusePoints 计入的滥用积分。
 * @param evidenceData 违规详情文本。
 */
data class PolicyViolation(
    val recordId: Long,
    val timestampEpochSeconds: Long? = null,
    val suspendAtEpochSeconds: Long? = null,
    val flag: String? = null,
    val isSoft: Boolean = false,
    val abusePoints: Long? = null,
    val evidenceData: String? = null,
)

/**
 * API 速率限制状态（对应 KiwiVM getRateLimitStatus）。
 *
 * @param remainingPoints15min 当前 15 分钟窗口内剩余可用积分。
 * @param remainingPoints24h 当前 24 小时窗口内剩余可用积分。
 */
data class RateLimitStatus(
    val remainingPoints15min: Long? = null,
    val remainingPoints24h: Long? = null,
)