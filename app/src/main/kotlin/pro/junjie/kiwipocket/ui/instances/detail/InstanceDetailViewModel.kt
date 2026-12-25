package pro.junjie.kiwipocket.ui.instances.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class InstanceDetailUiState(
    val instance: VpsInstance? = null,
    /** 缓存接口（getServiceInfo）数据：响应快，但无运行状态 / 内存 / 负载。 */
    val cachedInfo: ServiceInfo? = null,
    /** 实时接口（getLiveServiceInfo）数据：后台查询，后到。 */
    val liveInfo: ServiceInfo? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    /** 缓存接口查询进行中：本地实例已渲染，服务信息字段显示骨架屏。 */
    val isCachedLoading: Boolean = false,
    /** 实时查询进行中：缓存已展示，实时字段显示骨架屏。 */
    val isLiveLoading: Boolean = false,
    val isActionInProgress: Boolean = false,
    val liveError: String? = null,
    val errorMessage: String? = null,
) {
    /** UI 合并视图：实时字段可用时覆盖缓存。 */
    val serviceInfo: ServiceInfo?
        get() = mergeServiceInfo(cachedInfo, liveInfo)
}

/**
 * 合并缓存与实时数据：实时接口是缓存的超集，仅对实时独有的字段做
 * 「有则用实时、无则回退缓存」的覆盖；实时查询失败时页面保持缓存数据。
 */
internal fun mergeServiceInfo(cached: ServiceInfo?, live: ServiceInfo?): ServiceInfo? {
    if (live == null) return cached
    if (cached == null) return live
    return live.copy(
        status = live.status.takeIf { it != InstanceStatus.UNKNOWN } ?: cached.status,
        memoryUsedBytes = live.memoryUsedBytes ?: cached.memoryUsedBytes,
        diskUsedBytes = live.diskUsedBytes ?: cached.diskUsedBytes,
        loadAverage = live.loadAverage ?: cached.loadAverage,
    )
}

@HiltViewModel
class InstanceDetailViewModel @Inject constructor(
    private val instanceRepository: InstanceRepository,
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loadJob: Job? = null

    private val _uiState = MutableStateFlow(InstanceDetailUiState())
    val uiState: StateFlow<InstanceDetailUiState> = _uiState.asStateFlow()

    /** 绑定要展示的实例。重复绑定同一已加载实例时不会重新加载。 */
    fun bind(id: Long) {
        if (instanceId == id && _uiState.value.instance != null) return
        instanceId = id
        refresh()
    }

    /**
     * 刷新：先读本地实例渲染页面框架，再拉缓存接口快速首屏，最后后台查实时接口并合并。
     * 重复调用会取消上一次未完成的加载。
     */
    fun refresh() {
        if (instanceId == 0L) return
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isLoading = it.instance == null,
                        isRefreshing = it.instance != null,
                        errorMessage = null,
                    )
                }
                try {
                    // 本地实例（Room）可立即取得：先渲染页面框架，
                    // 避免冷启动期间整页等待网络往返的加载指示器
                    val instance = instanceRepository.getInstance(instanceId)
                    _uiState.update {
                        it.copy(
                            instance = instance ?: it.instance,
                            isLoading = false,
                            isCachedLoading = true,
                        )
                    }
                    val cached = vpsControlRepository.fetchServiceInfo(instanceId, live = false)
                    _uiState.update {
                        it.copy(
                            cachedInfo = cached,
                            isLoading = false,
                            isCachedLoading = false,
                            isRefreshing = false,
                        )
                    }
                } catch (e: KiwiVmException) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isCachedLoading = false,
                            isRefreshing = false,
                            errorMessage = e.message,
                        )
                    }
                    return@launch
                }
                // 缓存已展示，后台查实时数据
                _uiState.update { it.copy(isLiveLoading = true, liveError = null) }
                try {
                    val live = vpsControlRepository.fetchServiceInfo(instanceId, live = true)
                    _uiState.update { it.copy(liveInfo = live, isLiveLoading = false) }
                } catch (e: KiwiVmException) {
                    // 实时失败不打断页面：保持缓存数据，仅提示
                    _uiState.update { it.copy(isLiveLoading = false, liveError = e.message) }
                }
            }
    }

    fun performPowerAction(action: PowerAction) {
        if (instanceId == 0L || _uiState.value.isActionInProgress) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, errorMessage = null) }
            try {
                vpsControlRepository.performPowerAction(instanceId, action)
                refresh()
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message) }
            } finally {
                _uiState.update { it.copy(isActionInProgress = false) }
            }
        }
    }

    /** 删除当前实例，成功后回调 [onDone]（通常用于返回列表页）。 */
    fun deleteInstance(onDone: () -> Unit) {
        if (instanceId == 0L) return
        viewModelScope.launch {
            instanceRepository.deleteInstance(instanceId)
            onDone()
        }
    }
}