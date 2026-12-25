package pro.junjie.kiwipocket.domain.model

/**
 * 实例的服务信息（资源用量与状态），对应 KiwiVM 的 getServiceInfo / getLiveServiceInfo。
 *
 * @param dataUsedBytes 已用数据流量（字节）。
 * @param monthlyDataQuotaBytes 每月数据流量配额（字节）。
 * @param dataNextResetEpochSeconds 流量配额重置时间（Unix 秒）。
 * @param loadAverage 系统负载均值（来自实时接口，可能为 null）。
 */
data class ServiceInfo(
    val hostname: String? = null,
    val vmType: String? = null,
    val mainIp: String? = null,
    val dataUsedBytes: Long? = null,
    val monthlyDataQuotaBytes: Long? = null,
    val dataNextResetEpochSeconds: Long? = null,
    val loadAverage: Double? = null,
    val status: InstanceStatus = InstanceStatus.UNKNOWN,
)