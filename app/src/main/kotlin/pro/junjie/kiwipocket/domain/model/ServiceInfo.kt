package pro.junjie.kiwipocket.domain.model

/**
 * 实例的服务信息（资源用量与状态），对应 KiwiVM 的 getServiceInfo / getLiveServiceInfo。
 *
 * @param mainIp 主 IP（ip_addresses 首项）。
 * @param dataUsedBytes 已用数据流量（字节）。
 * @param monthlyDataQuotaBytes 每月数据流量配额（字节）。
 * @param dataNextResetEpochSeconds 流量配额重置时间（Unix 秒）。
 * @param loadAverage 系统负载均值（来自实时接口，由 loadavg 字符串解析，
 *   如 "0.11 0.10 0.14 1/203 78947"；接口未返回或无有效字段时为 null）。
 * @param memoryTotalBytes 总内存（字节，plan_ram）。
 * @param memoryUsedBytes 已用内存（字节，由 plan_ram - mem_available_kb 推导，仅实时接口有值）。
 * @param diskTotalBytes 磁盘配额（字节，plan_disk）。
 * @param diskUsedBytes 已用磁盘空间（字节，ve_used_disk_space_b，仅实时接口有值）。
 * @param ipAddresses 全部公网地址（IPv4 与 IPv6 /64 子网混合，来自 ip_addresses）。
 * @param privateIpAddresses 已分配的私有 IPv4 地址（private_ip_addresses）。
 * @param ptrRecords rDNS（PTR）记录，键为 IP（ptr 字段）。
 * @param maxIpv6Count 套餐允许的最大 IPv6 /64 子网数（plan_max_ipv6s）。
 * @param privateNetworkSupported 是否支持私有网络（套餐与机房位置均需支持；
 *   接口未返回相应字段时视为支持）。
 * @param vzQuota OVZ 磁盘配额（vz_quota，仅 OVZ 实时接口返回；单位未核实，原样保留字符串）。
 * @param cpuThrottled CPU 是否被限流（is_cpu_throttled；null = 接口未返回）。
 * @param diskThrottled 磁盘 I/O 是否被限流（is_disk_throttled，仅 KVM；null = 接口未返回）。
 */
data class ServiceInfo(
    val hostname: String? = null,
    val vmType: String? = null,
    val mainIp: String? = null,
    val ipAddresses: List<String> = emptyList(),
    val privateIpAddresses: List<String> = emptyList(),
    val ptrRecords: Map<String, String> = emptyMap(),
    val maxIpv6Count: Long? = null,
    val privateNetworkSupported: Boolean = true,
    val dataUsedBytes: Long? = null,
    val monthlyDataQuotaBytes: Long? = null,
    val dataNextResetEpochSeconds: Long? = null,
    val loadAverage: LoadAverage? = null,
    val memoryTotalBytes: Long? = null,
    val memoryUsedBytes: Long? = null,
    val diskTotalBytes: Long? = null,
    val diskUsedBytes: Long? = null,
    val status: InstanceStatus = InstanceStatus.UNKNOWN,
    val vzQuota: String? = null,
    val cpuThrottled: Boolean? = null,
    val diskThrottled: Boolean? = null,
)