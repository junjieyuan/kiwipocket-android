package pro.junjie.kiwipocket.ui.instances.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import javax.inject.Inject

data class AddInstanceUiState(
    val nickname: String = "",
    val veid: String = "",
    val apiKey: String = "",
    /** 编辑模式：API Key 可留空（表示保持原凭证不变）。 */
    val isEditMode: Boolean = false,
) {
    val isVeidNumeric: Boolean get() = veid.isNotBlank() && veid.all(Char::isDigit)

    val canSave: Boolean
        get() = nickname.isNotBlank() && isVeidNumeric && (isEditMode || apiKey.isNotBlank())

    /** 刻意隐藏 veid 与 apiKey，避免该状态对象被记录时泄漏凭证。 */
    override fun toString(): String =
        "AddInstanceUiState(nickname=$nickname, veid=***, apiKey=***, isEditMode=$isEditMode)"
}

@HiltViewModel
class AddInstanceViewModel @Inject constructor(
    private val instanceRepository: InstanceRepository,
) : ViewModel() {

    private var editingInstanceId: Long? = null

    private val _uiState = MutableStateFlow(AddInstanceUiState())
    val uiState: StateFlow<AddInstanceUiState> = _uiState.asStateFlow()

    /**
     * 进入编辑模式：预填昵称与 VEID。
     *
     * 安全说明：故意不解密、不预填已有 API Key，避免明文凭证进入 UI 状态；
     * 用户留空即表示保持原凭证不变。
     */
    fun bindForEdit(id: Long) {
        if (editingInstanceId == id) return
        editingInstanceId = id
        viewModelScope.launch {
            val instance: VpsInstance? = instanceRepository.getInstance(id)
            _uiState.update {
                it.copy(
                    nickname = instance?.nickname.orEmpty(),
                    veid = instance?.veid.orEmpty(),
                    isEditMode = true,
                )
            }
        }
    }

    fun onNicknameChange(value: String) = _uiState.update { it.copy(nickname = value) }

    fun onVeidChange(value: String) = _uiState.update { it.copy(veid = value) }

    fun onApiKeyChange(value: String) = _uiState.update { it.copy(apiKey = value) }

    /** 保存（新增或编辑；凭证加密后落盘），成功后回调 [onDone]。 */
    fun save(onDone: () -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return
        viewModelScope.launch {
            val id = editingInstanceId
            if (id != null) {
                instanceRepository.updateInstance(
                    id = id,
                    nickname = state.nickname.trim(),
                    veid = state.veid.trim(),
                    // 留空 = 保持原凭证不变（仓库层 null 语义）
                    apiKey = state.apiKey.trim().ifBlank { null },
                )
            } else {
                instanceRepository.addInstance(
                    nickname = state.nickname.trim(),
                    veid = state.veid.trim(),
                    apiKey = state.apiKey.trim(),
                )
            }
            onDone()
        }
    }
}