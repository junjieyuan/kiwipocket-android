package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 滥用与暂停相关 DTO。
 *
 * 响应结构经官方文档与第三方 KiwiVM 客户端实现（mushroom-cn/kiwivm-api-types）交叉核实。
 * `is_soft` 为 0/1 标志：0 = 需联系客服，1 = 可通过 API 解除 / 标记已处理。
 */

/** 单条暂停（滥用）记录。 */
@Serializable
data class SuspensionRecordDto(
    /** 案件 ID（unsuspend 时使用）。 */
    @SerialName("record_id") val recordId: Long? = null,
    /** 滥用类型（如 copyright / spam / phishing）。 */
    @SerialName("flag") val flag: String? = null,
    /** 0 = 需联系客服，1 = 可通过 API 解除。 */
    @SerialName("is_soft") val isSoft: Int? = null,
    /** 关联的滥用投诉详情 ID（对应 evidence 映射的键）。 */
    @SerialName("evidence_record_id") val evidenceRecordId: Long? = null,
    /** 本次事件计入的滥用积分。 */
    @SerialName("abuse_points") val abusePoints: Long? = null,
)

/** getSuspensionDetails 的响应 DTO。 */
@Serializable
data class GetSuspensionDetailsDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 本年度暂停次数。 */
    @SerialName("suspension_count") val suspensionCount: Int? = null,
    /** 本年度累计滥用积分。 */
    @SerialName("total_abuse_points") val totalAbusePoints: Long? = null,
    /** 套餐允许的本年度滥用积分上限。 */
    @SerialName("max_abuse_points") val maxAbusePoints: Long? = null,
    /** 待处理的暂停记录。 */
    @SerialName("suspensions") val suspensions: List<SuspensionRecordDto> = emptyList(),
    /** 投诉完整文本；键为 evidence_record_id（字符串形式）。 */
    @SerialName("evidence") val evidence: Map<String, String> = emptyMap(),
) : KiwiVmResponse

/** 单条政策违规记录。 */
@Serializable
data class PolicyViolationRecordDto(
    /** 案件 ID（resolvePolicyViolation 时使用）。 */
    @SerialName("record_id") val recordId: Long? = null,
    /** 创建时间（UNIX 秒）。 */
    @SerialName("timestamp") val timestamp: Long? = null,
    /** 若不处理将被暂停的时间（UNIX 秒）。 */
    @SerialName("suspend_at") val suspendAt: Long? = null,
    @SerialName("flag") val flag: String? = null,
    /** 0 = 需联系客服，1 = 可通过 API 标记已处理。 */
    @SerialName("is_soft") val isSoft: Int? = null,
    @SerialName("abuse_points") val abusePoints: Long? = null,
    /** 违规详情文本。 */
    @SerialName("evidence_data") val evidenceData: String? = null,
)

/** getPolicyViolations 的响应 DTO。 */
@Serializable
data class GetPolicyViolationsDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("total_abuse_points") val totalAbusePoints: Long? = null,
    @SerialName("max_abuse_points") val maxAbusePoints: Long? = null,
    @SerialName("policy_violations") val policyViolations: List<PolicyViolationRecordDto> = emptyList(),
) : KiwiVmResponse

/** getRateLimitStatus 的响应 DTO。 */
@Serializable
data class RateLimitStatusDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 当前 15 分钟窗口内剩余可用积分。 */
    @SerialName("remaining_points_15min") val remainingPoints15min: Long? = null,
    /** 当前 24 小时窗口内剩余可用积分。 */
    @SerialName("remaining_points_24h") val remainingPoints24h: Long? = null,
) : KiwiVmResponse

/** unsuspend / resolvePolicyViolation 的响应 DTO（仅关心成功与否）。 */
@Serializable
data class AbuseActionDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse