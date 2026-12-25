package pro.junjie.kiwipocket.ui.instances.reinstall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class ReinstallUiState(
    val isLoading: Boolean = true,
    val isReinstalling: Boolean = false,
    /** 当前已安装的操作系统模板名。 */
    val installed: String? = null,
    /** 可重装的操作系统模板列表。 */
    val templates: List<String> = emptyList(),
    /** 用户选中的目标模板；默认选中当前已安装项。 */
    val selectedOs: String? = null,
    /** 重装任务提交成功后的结果；[ReinstallResult.rootPassword] 为敏感凭证，仅在此一次性展示。 */
    val result: ReinstallResult? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class ReinstallViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(ReinstallUiState())
    val uiState: StateFlow<ReinstallUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        loadAvailableOs()
    }

    fun selectOs(os: String) = _uiState.update { it.copy(selectedOs = os) }

    /** 提交重装任务；成功后 [ReinstallUiState.result] 携带一次性 root 密码。 */
    fun reinstall() {
        val state = _uiState.value
        val os = state.selectedOs
        if (instanceId == 0L || os == null || state.isReinstalling) return
        viewModelScope.launch {
            _uiState.update { it.copy(isReinstalling = true, errorMessage = null) }
            try {
                val result = vpsControlRepository.reinstallOs(instanceId, os)
                _uiState.update { it.copy(result = result, isReinstalling = false) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isReinstalling = false) }
            }
        }
    }

    private fun loadAvailableOs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val info = vpsControlRepository.fetchAvailableOs(instanceId)
                loaded = true
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        installed = info.installed,
                        templates = info.templates,
                        selectedOs = info.installed ?: info.templates.firstOrNull(),
                    )
                }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }
}