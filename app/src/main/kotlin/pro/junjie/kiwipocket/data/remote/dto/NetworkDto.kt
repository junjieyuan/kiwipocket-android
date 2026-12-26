package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 网络设置相关 DTO（rDNS / 主机名 / IPv6 / 私有网络）。
 *
 * 参数与响应结构经官方文档与第三方客户端（mushroom-cn/kiwivm-api-types）交叉核实。
 */

/** setHostname / setPTR / ipv6/delete / privateIp/delete 的响应 DTO（仅关心成功与否）。 */
@Serializable
data class NetworkActionDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse

/** ipv6/add 的响应 DTO。 */
@Serializable
data class Ipv6AddDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 新分配的 IPv6 /64 子网。 */
    @SerialName("assigned_subnet") val assignedSubnet: String? = null,
) : KiwiVmResponse

/** privateIp/getAvailableIps 的响应 DTO。 */
@Serializable
data class PrivateIpAvailableDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    @SerialName("available_ips") val availableIps: List<String> = emptyList(),
) : KiwiVmResponse

/** privateIp/assign 的响应 DTO。 */
@Serializable
data class PrivateIpAssignDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 成功分配的私有 IP 列表。 */
    @SerialName("assigned_ips") val assignedIps: List<String> = emptyList(),
) : KiwiVmResponse