package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * KiwiVM 服务信息端点（getServiceInfo / getLiveServiceInfo）的响应 DTO。
 *
 * 字段命名基于官方文档结构；标注 TODO(verify) 的字段仍需在接入真实 VPS 后核对实际响应。
 * `ignoreUnknownKeys = true` 保证服务端新增字段不会导致解析失败。
 */
@Serializable
data class ServiceInfoDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("vm_type") val vmType: String? = null,
    @SerialName("hostname") val hostname: String? = null,
    @SerialName("node_ip") val nodeIp: String? = null,
    @SerialName("main_ip") val mainIp: String? = null, // TODO(verify)
    @SerialName("plan_monthly_data") val planMonthlyData: Long? = null,
    @SerialName("data_counter") val dataCounter: Long? = null,
    @SerialName("data_next_reset") val dataNextReset: Long? = null,
    @SerialName("ip_addresses") val ipAddresses: List<String> = emptyList(),
    @SerialName("load_average") val loadAverage: Double? = null, // TODO(verify)：getLiveServiceInfo 才返回
    // TODO(verify)：运行状态（running）与内存用量字段需对照真实响应补充
) : KiwiVmResponse