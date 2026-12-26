package pro.junjie.kiwipocket.ui.instances.credentials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.SshKeysInfo
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class CredentialsUiState(
    val isLoading: Boolean = true,
    /** SSH 密钥信息；敏感凭证，仅在内存中一次性展示，不持久化。 */
    val sshKeys: SshKeysInfo? = null,
    val isUpdatingKeys: Boolean = false,
    val isResettingPassword: Boolean = false,
    /** resetRootPassword 返回的新密码；敏感凭证，仅一次性展示。 */
    val newPassword: String? = null,
    /** SSH 密钥更新成功的提示标记（展示后由 UI 消费清除）。 */
    val keysUpdated: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class CredentialsViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(CredentialsUiState())
    val uiState: StateFlow<CredentialsUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        loadSshKeys()
    }

    /** 清除“更新成功”提示。 */
    fun consumeKeysUpdated() = _uiState.update { it.copy(keysUpdated = false) }

    /** 清除一次性展示的新密码（用户关闭结果卡片时调用）。 */
    fun consumeNewPassword() = _uiState.update { it.copy(newPassword = null) }

    /** 更新实例级（per-VM）SSH 密钥；成功后重新拉取密钥列表。 */
    fun updateSshKeys(sshKeys: String) {
        val trimmed = sshKeys.trim()
        if (instanceId == 0L || trimmed.isEmpty() || _uiState.value.isUpdatingKeys) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingKeys = true, errorMessage = null) }
            try {
                vpsControlRepository.updateSshKeys(instanceId, trimmed)
                _uiState.update { it.copy(isUpdatingKeys = false, keysUpdated = true) }
                loadSshKeys()
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isUpdatingKeys = false) }
            }
        }
    }

    /** 重置 root 密码；[CredentialsUiState.newPassword] 携带一次性新密码。 */
    fun resetRootPassword() {
        if (instanceId == 0L || _uiState.value.isResettingPassword) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResettingPassword = true, errorMessage = null, newPassword = null) }
            try {
                val password = vpsControlRepository.resetRootPassword(instanceId)
                _uiState.update { it.copy(newPassword = password, isResettingPassword = false) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isResettingPassword = false) }
            }
        }
    }

    private fun loadSshKeys() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val info = vpsControlRepository.fetchSshKeys(instanceId)
                loaded = true
                _uiState.update { it.copy(isLoading = false, sshKeys = info) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }
}