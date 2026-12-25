package pro.junjie.kiwipocket.domain.model

/**
 * 实例的服务信息（资源用量与状态），对应 KiwiVM 的 getServiceInfo / getLiveServiceInfo。
 *
 * @param mainIp 主 IP（ip_addresses 首项）。
 * @param dataUsedBytes 已用数据流量（字节）。
 * @param monthlyDataQuotaBytes 每月数据流量配额（字节）。
 * @param dataNextResetEpochSeconds 流量配额重置时间（Unix 秒）。
 * @param loadAverage 系统负载（来自实时接口，完整 loadavg 字符串，
 *   如 "0.11 0.10 0.14 1/203 78947"，可能为 null）。
 * @param memoryTotalBytes 总内存（字节，plan_ram）。
 * @param memoryUsedBytes 已用内存（字节，由 plan_ram - mem_available_kb 推导，仅实时接口有值）。
 * @param diskTotalBytes 磁盘配额（字节，plan_disk）。
 * @param diskUsedBytes 已用磁盘空间（字节，ve_used_disk_space_b，仅实时接口有值）。
 */
data class ServiceInfo(
    val hostname: String? = null,
    val vmType: String? = null,
    val mainIp: String? = null,
    val dataUsedBytes: Long? = null,
    val monthlyDataQuotaBytes: Long? = null,
    val dataNextResetEpochSeconds: Long? = null,
    val loadAverage: String? = null,
    val memoryTotalBytes: Long? = null,
    val memoryUsedBytes: Long? = null,
    val diskTotalBytes: Long? = null,
    val diskUsedBytes: Long? = null,
    val status: InstanceStatus = InstanceStatus.UNKNOWN,
)