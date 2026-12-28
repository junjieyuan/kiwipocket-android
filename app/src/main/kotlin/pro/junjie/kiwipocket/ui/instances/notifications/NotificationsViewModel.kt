package pro.junjie.kiwipocket.ui.instances.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val notificationEmail: String? = null,
    val preferences: List<NotificationPreference> = emptyList(),
    val errorMessage: String? = null,
    /** 偏好提交中（提交期间禁用开关，避免并发覆盖）。 */
    val isSaving: Boolean = false,
    /** 最近一次成功提交；提示由 UI 层解析为本地化文案，消费后清除。 */
    val saveSucceeded: Boolean = false,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        load()
    }

    /** 手动刷新偏好列表。 */
    fun refresh() {
        if (instanceId == 0L) return
        load()
    }

    /** 清除保存成功提示。 */
    fun consumeSaveResult() = _uiState.update { it.copy(saveSucceeded = false) }

    /**
     * 切换指定偏好的开关状态：本地先乐观更新，再提交完整偏好列表；
     * 提交失败时回滚并展示错误。
     *
     * @param preferenceId 偏好 ID（线上为字符串键，如 bandwidth-usage-alert-40）。
     */
    fun togglePreference(preferenceId: String, enabled: Boolean) {
        if (instanceId == 0L || _uiState.value.isSaving) return
        val previous = _uiState.value.preferences
        if (previous.none { it.preferenceId == preferenceId && it.enabled != enabled }) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    preferences = it.preferences.map { pref ->
                        if (pref.preferenceId == preferenceId) pref.copy(enabled = enabled) else pref
                    },
                    isSaving = true,
                    errorMessage = null,
                    saveSucceeded = false,
                )
            }
            try {
                vpsControlRepository.setNotificationPreferences(instanceId, _uiState.value.preferences)
                _uiState.update { it.copy(isSaving = false, saveSucceeded = true) }
            } catch (e: KiwiVmException) {
                // 提交失败：回滚为切换前的状态
                _uiState.update { it.copy(preferences = previous, errorMessage = e.message, isSaving = false) }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val prefs = vpsControlRepository.fetchNotificationPreferences(instanceId)
                loaded = true
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        notificationEmail = prefs.notificationEmail,
                        preferences = prefs.preferences,
                    )
                }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }
}