package pro.junjie.kiwipocket.ui.instances.stats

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
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.UsageStatPoint
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

data class StatsUiState(
    val isLoading: Boolean = true,
    /** 详细用量采样点（按时间升序）。 */
    val usagePoints: List<UsageStatPoint> = emptyList(),
    /** 审计日志（最新在前）。 */
    val auditEntries: List<AuditLogEntry> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        load()
    }

    fun refresh() = load()

    /** 并行拉取用量统计与审计日志；任一失败即展示错误（两者相互独立，失败不互相掩盖）。 */
    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val usageDeferred = async { runCatching { vpsControlRepository.fetchRawUsageStats(instanceId) } }
            val auditDeferred = async { runCatching { vpsControlRepository.fetchAuditLog(instanceId) } }
            val usageResult = usageDeferred.await()
            val auditResult = auditDeferred.await()
            loaded = usageResult.isSuccess || auditResult.isSuccess
            _uiState.update {
                it.copy(
                    isLoading = false,
                    usagePoints = usageResult.getOrDefault(emptyList()),
                    auditEntries = auditResult.getOrDefault(emptyList()),
                    // 优先展示用量统计的错误；两者都失败时展示用量统计错误（更常见）
                    errorMessage =
                        (usageResult.exceptionOrNull() as? KiwiVmException)?.message
                            ?: (auditResult.exceptionOrNull() as? KiwiVmException)?.message,
                )
            }
        }
    }
}