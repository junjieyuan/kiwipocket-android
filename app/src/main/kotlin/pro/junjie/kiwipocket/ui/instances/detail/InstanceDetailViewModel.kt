package pro.junjie.kiwipocket.ui.instances.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class InstanceDetailUiState(
    val instance: VpsInstance? = null,
    val serviceInfo: ServiceInfo? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isActionInProgress: Boolean = false,
    /** 是否使用实时接口（getLiveServiceInfo）；关闭时用轻量缓存接口。 */
    val isLiveMode: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class InstanceDetailViewModel @Inject constructor(
    private val instanceRepository: InstanceRepository,
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L

    private val _uiState = MutableStateFlow(InstanceDetailUiState())
    val uiState: StateFlow<InstanceDetailUiState> = _uiState.asStateFlow()

    /** 绑定要展示的实例。重复绑定同一已加载实例时不会重新加载。 */
    fun bind(id: Long) {
        if (instanceId == id && _uiState.value.instance != null) return
        instanceId = id
        refresh()
    }

    fun refresh(live: Boolean = _uiState.value.isLiveMode) {
        if (instanceId == 0L) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.instance == null,
                    isRefreshing = it.instance != null,
                    errorMessage = null,
                )
            }
            loadData(live)
        }
    }

    /** 切换实时 / 缓存数据模式，并立即按新模式刷新。 */
    fun setLiveMode(enabled: Boolean) {
        if (_uiState.value.isLiveMode == enabled) return
        _uiState.update { it.copy(isLiveMode = enabled) }
        refresh(live = enabled)
    }

    fun performPowerAction(action: PowerAction) {
        if (instanceId == 0L || _uiState.value.isActionInProgress) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, errorMessage = null) }
            try {
                vpsControlRepository.performPowerAction(instanceId, action)
                loadData(_uiState.value.isLiveMode)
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

    private suspend fun loadData(live: Boolean) {
        try {
            val instance = instanceRepository.getInstance(instanceId)
            val info = vpsControlRepository.fetchServiceInfo(instanceId, live)
            _uiState.update {
                it.copy(
                    instance = instance,
                    serviceInfo = info,
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = null,
                )
            }
        } catch (e: KiwiVmException) {
            _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = e.message) }
        }
    }
}