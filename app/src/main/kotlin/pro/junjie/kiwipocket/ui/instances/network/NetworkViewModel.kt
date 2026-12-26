package pro.junjie.kiwipocket.ui.instances.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

/** 最近一次成功提交的网络操作（用于展示对应的本地化成功提示）。 */
enum class NetworkAction { SET_HOSTNAME, SET_PTR, ADD_IPV6, DELETE_IPV6, ASSIGN_PRIVATE_IP, DELETE_PRIVATE_IP }

data class NetworkUiState(
    val isLoading: Boolean = true,
    val hostname: String? = null,
    /** 公网 IPv4 地址列表。 */
    val ipv4Addresses: List<String> = emptyList(),
    /** 已分配的 IPv6 /64 子网列表。 */
    val ipv6Subnets: List<String> = emptyList(),
    /** 已分配的私有 IPv4 地址列表。 */
    val privateIpAddresses: List<String> = emptyList(),
    /** 可分配的私有 IP 列表（privateIp/getAvailableIps）。 */
    val availablePrivateIps: List<String> = emptyList(),
    /** 当前 rDNS（PTR）记录，键为 IP。 */
    val ptrRecords: Map<String, String> = emptyMap(),
    /** 套餐允许的最大 IPv6 /64 子网数。 */
    val maxIpv6Count: Long? = null,
    /** 是否支持私有网络（套餐与机房位置）；不支持时隐藏分配入口并展示本地化提示。 */
    val privateNetworkSupported: Boolean = true,
    /** 任一写操作执行中。 */
    val isWorking: Boolean = false,
    /** 最近一次成功提交的操作；提示由 UI 层解析为本地化文案，消费后清除。 */
    val lastAction: NetworkAction? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class NetworkViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(NetworkUiState())
    val uiState: StateFlow<NetworkUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        load()
    }

    /** 清除操作成功提示。 */
    fun consumeLastAction() = _uiState.update { it.copy(lastAction = null) }

    fun setHostname(hostname: String) {
        val trimmed = hostname.trim()
        if (instanceId == 0L || trimmed.isEmpty() || _uiState.value.isWorking) return
        runAction(NetworkAction.SET_HOSTNAME) { vpsControlRepository.setHostname(instanceId, trimmed) }
    }

    fun setPtr(ip: String, ptr: String) {
        val trimmed = ptr.trim()
        if (instanceId == 0L || ip.isEmpty() || trimmed.isEmpty() || _uiState.value.isWorking) return
        runAction(NetworkAction.SET_PTR) { vpsControlRepository.setPtr(instanceId, ip, trimmed) }
    }

    fun addIpv6() {
        if (instanceId == 0L || _uiState.value.isWorking) return
        runAction(NetworkAction.ADD_IPV6) { vpsControlRepository.addIpv6(instanceId) }
    }

    fun deleteIpv6(subnet: String) {
        if (instanceId == 0L || subnet.isEmpty() || _uiState.value.isWorking) return
        runAction(NetworkAction.DELETE_IPV6) { vpsControlRepository.deleteIpv6(instanceId, subnet) }
    }

    /** 分配私有 IP；[ip] 为 null 时由服务端随机分配。 */
    fun assignPrivateIp(ip: String?) {
        if (instanceId == 0L || _uiState.value.isWorking) return
        runAction(NetworkAction.ASSIGN_PRIVATE_IP) { vpsControlRepository.assignPrivateIp(instanceId, ip) }
    }

    fun deletePrivateIp(ip: String) {
        if (instanceId == 0L || ip.isEmpty() || _uiState.value.isWorking) return
        runAction(NetworkAction.DELETE_PRIVATE_IP) { vpsControlRepository.deletePrivateIp(instanceId, ip) }
    }

    /** 执行写操作；成功后标记 lastAction 并重新加载数据。 */
    private fun runAction(
        action: NetworkAction,
        block: suspend () -> Any?,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, errorMessage = null) }
            try {
                block()
                _uiState.update { it.copy(isWorking = false, lastAction = action) }
                load()
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isWorking = false) }
            }
        }
    }

    /**
     * 拉取服务信息（主机名 / IP / PTR），随后拉取可分配私有 IP；任一失败不影响其余展示。
     * 若套餐 / 机房不支持私有网络，则跳过可分配 IP 拉取，避免透传服务端英文错误消息。
     */
    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val serviceInfoResult = runCatching { vpsControlRepository.fetchServiceInfo(instanceId) }
            val info = serviceInfoResult.getOrNull()
            val privateNetworkSupported = info?.privateNetworkSupported ?: true
            val availableIpsResult =
                if (privateNetworkSupported) {
                    runCatching { vpsControlRepository.fetchAvailablePrivateIps(instanceId) }
                } else {
                    Result.success(emptyList())
                }
            loaded = serviceInfoResult.isSuccess || availableIpsResult.isSuccess
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hostname = info?.hostname ?: it.hostname,
                    // ip_addresses 为 IPv4 与 IPv6 /64 子网混合，按是否含 ":" 分类
                    ipv4Addresses = info?.ipAddresses?.filterNot { ip -> ip.contains(':') } ?: it.ipv4Addresses,
                    ipv6Subnets = info?.ipAddresses?.filter { ip -> ip.contains(':') } ?: it.ipv6Subnets,
                    privateIpAddresses = info?.privateIpAddresses ?: it.privateIpAddresses,
                    ptrRecords = info?.ptrRecords ?: it.ptrRecords,
                    maxIpv6Count = info?.maxIpv6Count ?: it.maxIpv6Count,
                    privateNetworkSupported = privateNetworkSupported,
                    availablePrivateIps = availableIpsResult.getOrDefault(it.availablePrivateIps),
                    errorMessage =
                        (serviceInfoResult.exceptionOrNull() as? KiwiVmException)?.message
                            ?: (availableIpsResult.exceptionOrNull() as? KiwiVmException)?.message,
                )
            }
        }
    }
}