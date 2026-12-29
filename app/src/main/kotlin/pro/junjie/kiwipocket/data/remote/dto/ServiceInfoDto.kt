package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * KiwiVM 服务信息端点（getServiceInfo / getLiveServiceInfo）的响应 DTO。
 *
 * 字段命名已于真实 VPS（KVM 实例）响应核实：
 * - 无 `main_ip` / `node_ip` 字段，主 IP 为 `ip_addresses` 的首项；
 * - `ve_status`、`load_average`、`mem_available_kb` 仅 getLiveServiceInfo 返回，
 *   getServiceInfo 时保持 null。
 *
 * `ignoreUnknownKeys = true` 保证服务端新增字段不会导致解析失败。
 */
@Serializable
data class ServiceInfoDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("vm_type") val vmType: String? = null,
    @SerialName("hostname") val hostname: String? = null,
    @SerialName("plan_monthly_data") val planMonthlyData: Long? = null,
    @SerialName("monthly_data_multiplier") val monthlyDataMultiplier: Double? = null,
    @SerialName("plan_ram") val planRam: Long? = null,
    @SerialName("plan_disk") val planDisk: Long? = null,
    @SerialName("data_counter") val dataCounter: Long? = null,
    @SerialName("data_next_reset") val dataNextReset: Long? = null,
    @SerialName("ip_addresses") val ipAddresses: List<String> = emptyList(),
    /** 已分配的私有 IPv4 地址。 */
    @SerialName("private_ip_addresses") val privateIpAddresses: List<String> = emptyList(),
    /** rDNS（PTR）记录；键为 IP，值为 PTR 主机名。 */
    @SerialName("ptr") val ptr: Map<String, String> = emptyMap(),
    /** 套餐允许的最大 IPv6 /64 子网数。 */
    @SerialName("plan_max_ipv6s") val planMaxIpv6s: Long? = null,
    /** 套餐是否支持私有网络；缺省视为支持。 */
    @SerialName("plan_private_network_available") val planPrivateNetworkAvailable: Boolean = true,
    /** 机房位置是否支持私有网络；缺省视为支持。 */
    @SerialName("location_private_network_available") val locationPrivateNetworkAvailable: Boolean = true,
    @SerialName("suspended") val suspended: Boolean = false,
    @SerialName("policy_violation") val policyViolation: Boolean = false,
    // 以下字段仅 getLiveServiceInfo 返回（KVM 实例）。
    @SerialName("ve_status") val veStatus: String? = null,
    /**
     * CPU 是否被限流（KVM 每 2 小时自动重置，OVZ 同样返回）。
     *
     * 线上实测：限流时为 1，未限流时为**空字符串** `""` 而非 0，
     * 故以 [JsonElement] 原样接收，由 mapper 归一（非数字视为未知）。
     */
    @SerialName("is_cpu_throttled") val isCpuThrottled: JsonElement? = null,
    /**
     * 磁盘 I/O 是否被限流（仅 KVM；视持续 I/O 负载每 15–180 分钟重置）。
     *
     * 形态与 [isCpuThrottled] 相同：1 / 空字符串。
     */
    @SerialName("is_disk_throttled") val isDiskThrottled: JsonElement? = null,
    @SerialName("load_average") val loadAverage: String? = null, // 完整 loadavg 字符串，如 "0.11 0.10 0.14 1/203 78947"
    @SerialName("mem_available_kb") val memAvailableKb: Long? = null,
    @SerialName("ve_used_disk_space_b") val veUsedDiskSpaceB: Long? = null,
    @SerialName("ve_disk_quota_gb") val veDiskQuotaGb: String? = null, // 磁盘镜像实际大小（GB），线上为字符串
    @SerialName("ssh_port") val sshPort: Int? = null,
    @SerialName("live_hostname") val liveHostname: String? = null,
    // 以下字段仅 getLiveServiceInfo 返回（OVZ 实例）。
    /** OVZ 运行状态；与 KVM 的 ve_status 互斥，取值大小写不敏感。 */
    @SerialName("vz_status") val vzStatus: String? = null,
    /** OVZ 磁盘配额；服务端形态未核实，以 [JsonElement] 原样接收由 mapper 归一为字符串。 */
    @SerialName("vz_quota") val vzQuota: JsonElement? = null,
) : KiwiVmResponse