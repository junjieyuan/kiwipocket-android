package pro.junjie.kiwipocket.ui.instances.migration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationLocation
import pro.junjie.kiwipocket.domain.model.MigrationResult
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class MigrationUiState(
    val isLoading: Boolean = true,
    val migrationInfo: MigrationInfo? = null,
    val errorMessage: String? = null,
    /** 迁移 / 克隆启动请求执行中。 */
    val isActing: Boolean = false,
    /** 最近一次成功启动的迁移；提示与结果由 UI 层展示，消费后清除。 */
    val lastMigration: MigrationResult? = null,
    /** 实例虚拟化类型（小写，如 kvm / ovz）；获取失败时为 null。 */
    val vmType: String? = null,
    /** 最近一次成功提交的克隆请求；由 UI 层展示后消费清除。 */
    val isCloneSubmitted: Boolean = false,
)

@HiltViewModel
class MigrationViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(MigrationUiState())
    val uiState: StateFlow<MigrationUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        load()
    }

    /** 手动刷新地点列表。 */
    fun refresh() {
        if (instanceId == 0L) return
        load()
    }

    /** 清除迁移提交结果提示。 */
    fun consumeLastMigration() = _uiState.update { it.copy(lastMigration = null) }

    /** 清除克隆提交结果提示。 */
    fun consumeCloneSubmitted() = _uiState.update { it.copy(isCloneSubmitted = false) }

    /**
     * 从远程服务器克隆到本实例（**仅 OVZ**；**本实例全部数据会被覆盖**，
     * 确认弹窗由 UI 层负责）。
     */
    fun cloneFromExternalServer(ip: String, sshPort: Int, rootPassword: String) {
        if (instanceId == 0L || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                vpsControlRepository.cloneFromExternalServer(instanceId, ip.trim(), sshPort, rootPassword)
                _uiState.update { it.copy(isActing = false, isCloneSubmitted = true) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    /** 启动迁移到指定地点；成功后展示结果提示（IP 变化与通知邮箱）。 */
    fun startMigration(location: MigrationLocation) {
        if (instanceId == 0L || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                val result = vpsControlRepository.startMigration(instanceId, location.code)
                _uiState.update { it.copy(isActing = false, lastMigration = result) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val info = vpsControlRepository.fetchMigrationLocations(instanceId)
                loaded = true
                _uiState.update { it.copy(isLoading = false, migrationInfo = info) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
        // 尽力获取虚拟化类型（轻量 getServiceInfo）：仅用于决定是否展示
        // 「从外部服务器克隆」区（cloneFromExternalServer 仅 OVZ 支持），失败不影响主流程。
        viewModelScope.launch {
            val vmType =
                runCatching { vpsControlRepository.fetchServiceInfo(instanceId) }
                    .getOrNull()
                    ?.vmType
                    ?.lowercase()
            _uiState.update { it.copy(vmType = vmType) }
        }
    }
}