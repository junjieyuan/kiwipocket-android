package pro.junjie.kiwipocket.ui.instances.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import javax.inject.Inject

data class AddInstanceUiState(
    val nickname: String = "",
    val veid: String = "",
    val apiKey: String = "",
) {
    val isVeidNumeric: Boolean get() = veid.isNotBlank() && veid.all(Char::isDigit)

    val canSave: Boolean
        get() = nickname.isNotBlank() && isVeidNumeric && apiKey.isNotBlank()

    /** 刻意隐藏 veid 与 apiKey，避免该状态对象被记录时泄漏凭证。 */
    override fun toString(): String =
        "AddInstanceUiState(nickname=$nickname, veid=***, apiKey=***)"
}

@HiltViewModel
class AddInstanceViewModel @Inject constructor(
    private val instanceRepository: InstanceRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddInstanceUiState())
    val uiState: StateFlow<AddInstanceUiState> = _uiState.asStateFlow()

    fun onNicknameChange(value: String) = _uiState.update { it.copy(nickname = value) }

    fun onVeidChange(value: String) = _uiState.update { it.copy(veid = value) }

    fun onApiKeyChange(value: String) = _uiState.update { it.copy(apiKey = value) }

    /** 保存新实例（凭证会被加密后落盘），成功后回调 [onDone]。 */
    fun save(onDone: () -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return
        viewModelScope.launch {
            instanceRepository.addInstance(
                nickname = state.nickname.trim(),
                veid = state.veid.trim(),
                apiKey = state.apiKey.trim(),
            )
            onDone()
        }
    }
}