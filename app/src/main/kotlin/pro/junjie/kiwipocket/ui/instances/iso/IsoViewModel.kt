package pro.junjie.kiwipocket.ui.instances.iso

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

/** 最近一次成功提交的操作（用于展示对应的本地化成功提示）。 */
enum class IsoAction { MOUNT, UNMOUNT }

data class IsoUiState(
    /** 挂载 / 卸载请求执行中。 */
    val isActing: Boolean = false,
    val errorMessage: String? = null,
    /** 最近一次成功提交的操作；提示由 UI 层解析为本地化文案，消费后清除。 */
    val lastAction: IsoAction? = null,
)

@HiltViewModel
class IsoViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L

    private val _uiState = MutableStateFlow(IsoUiState())
    val uiState: StateFlow<IsoUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        instanceId = id
    }

    /** 清除操作成功提示。 */
    fun consumeLastAction() = _uiState.update { it.copy(lastAction = null) }

    /** 挂载指定 ISO（调用后须完全关机再重启才会从镜像启动）。 */
    fun mountIso(iso: String) {
        val path = iso.trim()
        if (instanceId == 0L || path.isEmpty() || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                vpsControlRepository.mountIso(instanceId, path)
                _uiState.update { it.copy(isActing = false, lastAction = IsoAction.MOUNT) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    /** 卸载 ISO，恢复从主存储启动。 */
    fun unmountIso() {
        if (instanceId == 0L || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                vpsControlRepository.unmountIso(instanceId)
                _uiState.update { it.copy(isActing = false, lastAction = IsoAction.UNMOUNT) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }
}