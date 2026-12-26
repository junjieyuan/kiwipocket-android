package pro.junjie.kiwipocket.ui.instances.abuse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

/** 最近一次成功提交的操作（用于展示对应的本地化成功提示）。 */
enum class AbuseAction { UNSUSPEND, RESOLVE_VIOLATION }

data class AbuseUiState(
    val isLoading: Boolean = true,
    val rateLimit: RateLimitStatus? = null,
    val suspensionDetails: SuspensionDetails? = null,
    val policyViolations: List<PolicyViolation> = emptyList(),
    val errorMessage: String? = null,
    /** unsuspend / resolvePolicyViolation 执行中。 */
    val isActing: Boolean = false,
    /** 最近一次成功提交的操作；提示由 UI 层解析为本地化文案，消费后清除。 */
    val lastAction: AbuseAction? = null,
)

@HiltViewModel
class AbuseViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(AbuseUiState())
    val uiState: StateFlow<AbuseUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        load()
    }

    /** 清除操作成功提示。 */
    fun consumeLastAction() = _uiState.update { it.copy(lastAction = null) }

    /** 清除指定滥用记录并尝试恢复 VPS；成功后重新加载。 */
    fun unsuspend(recordId: Long) {
        if (instanceId == 0L || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                vpsControlRepository.unsuspend(instanceId, recordId)
                _uiState.update { it.copy(isActing = false, lastAction = AbuseAction.UNSUSPEND) }
                load()
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    /** 将指定违规标记为已处理；成功后重新加载。 */
    fun resolvePolicyViolation(recordId: Long) {
        if (instanceId == 0L || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                vpsControlRepository.resolvePolicyViolation(instanceId, recordId)
                _uiState.update { it.copy(isActing = false, lastAction = AbuseAction.RESOLVE_VIOLATION) }
                load()
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    /** 并行拉取三类数据；任一失败不影响其余部分展示。 */
    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val rateLimitDeferred = async { runCatching { vpsControlRepository.fetchRateLimitStatus(instanceId) } }
            val suspensionDeferred = async { runCatching { vpsControlRepository.fetchSuspensionDetails(instanceId) } }
            val violationsDeferred = async { runCatching { vpsControlRepository.fetchPolicyViolations(instanceId) } }
            val rateLimitResult = rateLimitDeferred.await()
            val suspensionResult = suspensionDeferred.await()
            val violationsResult = violationsDeferred.await()
            loaded =
                rateLimitResult.isSuccess || suspensionResult.isSuccess || violationsResult.isSuccess
            _uiState.update {
                it.copy(
                    isLoading = false,
                    rateLimit = rateLimitResult.getOrNull(),
                    suspensionDetails = suspensionResult.getOrNull(),
                    policyViolations = violationsResult.getOrDefault(emptyList()),
                    errorMessage =
                        firstKiwiVmMessage(
                            suspensionResult.exceptionOrNull(),
                            violationsResult.exceptionOrNull(),
                            rateLimitResult.exceptionOrNull(),
                        ),
                )
            }
        }
    }

    private fun firstKiwiVmMessage(vararg errors: Throwable?): String? =
        errors.asSequence()
            .mapNotNull { it as? KiwiVmException }
            .firstOrNull()
            ?.message
}