package pro.junjie.kiwipocket.ui.instances.snapshots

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
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.Snapshot
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import javax.inject.Inject

/** 最近一次成功提交的操作（用于展示对应的本地化成功提示）。 */
enum class SnapshotAction {
    CREATE,
    DELETE,
    RESTORE,
    STICKY_ON,
    STICKY_OFF,
    EXPORT,
    IMPORT,
    COPY_BACKUP,
}

data class SnapshotsUiState(
    val isLoading: Boolean = true,
    val snapshots: List<Snapshot> = emptyList(),
    val backups: List<Backup> = emptyList(),
    val errorMessage: String? = null,
    /** 写操作（创建 / 删除 / 恢复等）执行中。 */
    val isActing: Boolean = false,
    /** 最近一次成功提交的操作；提示由 UI 层解析为本地化文案，消费后清除。 */
    val lastAction: SnapshotAction? = null,
    /** 最近一次导出生成的导入 token，仅供 UI 一次性展示，消费后清除、不持久化。 */
    val exportToken: String? = null,
)

@HiltViewModel
class SnapshotsViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var loaded = false

    private val _uiState = MutableStateFlow(SnapshotsUiState())
    val uiState: StateFlow<SnapshotsUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id && loaded) return
        instanceId = id
        load()
    }

    /** 手动刷新快照与备份列表。 */
    fun refresh() {
        if (instanceId == 0L) return
        load()
    }

    /** 清除操作成功提示。 */
    fun consumeLastAction() = _uiState.update { it.copy(lastAction = null) }

    /** 清除导出 token 展示。 */
    fun consumeExportToken() = _uiState.update { it.copy(exportToken = null) }

    /** 创建快照；成功后重新加载列表。 */
    fun createSnapshot(description: String?) {
        if (instanceId == 0L || _uiState.value.isActing) return
        mutate(
            SnapshotAction.CREATE,
        ) { vpsControlRepository.createSnapshot(instanceId, description?.trim()?.takeIf { it.isNotEmpty() }) }
    }

    /** 删除指定快照；成功后重新加载列表。 */
    fun deleteSnapshot(fileName: String) {
        if (instanceId == 0L || _uiState.value.isActing) return
        mutate(SnapshotAction.DELETE) { vpsControlRepository.deleteSnapshot(instanceId, fileName) }
    }

    /** 从指定快照恢复（覆盖全部数据）；成功后重新加载列表。 */
    fun restoreSnapshot(fileName: String) {
        if (instanceId == 0L || _uiState.value.isActing) return
        mutate(SnapshotAction.RESTORE) { vpsControlRepository.restoreSnapshot(instanceId, fileName) }
    }

    /** 切换快照 sticky 状态；成功后重新加载列表。 */
    fun toggleSticky(fileName: String, sticky: Boolean) {
        if (instanceId == 0L || _uiState.value.isActing) return
        val action = if (sticky) SnapshotAction.STICKY_ON else SnapshotAction.STICKY_OFF
        mutate(action) { vpsControlRepository.toggleSnapshotSticky(instanceId, fileName, sticky) }
    }

    /** 导出指定快照，成功后展示导入 token。 */
    fun exportSnapshot(fileName: String) {
        if (instanceId == 0L || _uiState.value.isActing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                val token = vpsControlRepository.exportSnapshot(instanceId, fileName)
                _uiState.update { it.copy(isActing = false, lastAction = SnapshotAction.EXPORT, exportToken = token) }
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    /** 从另一实例导入快照；成功后重新加载列表。 */
    fun importSnapshot(sourceVeid: String, sourceToken: String) {
        if (instanceId == 0L || _uiState.value.isActing) return
        val veid = sourceVeid.trim()
        val token = sourceToken.trim()
        if (veid.isEmpty() || token.isEmpty()) return
        mutate(SnapshotAction.IMPORT) { vpsControlRepository.importSnapshot(instanceId, veid, token) }
    }

    /** 将自动备份转为可恢复快照；成功后重新加载列表。 */
    fun copyBackupToSnapshot(backupToken: String) {
        if (instanceId == 0L || _uiState.value.isActing) return
        mutate(SnapshotAction.COPY_BACKUP) { vpsControlRepository.copyBackupToSnapshot(instanceId, backupToken) }
    }

    /** 执行写操作：成功后标记 [action] 并重新加载；失败仅展示错误。 */
    private fun mutate(action: SnapshotAction, block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActing = true, errorMessage = null) }
            try {
                block()
                _uiState.update { it.copy(isActing = false, lastAction = action) }
                load()
            } catch (e: KiwiVmException) {
                _uiState.update { it.copy(errorMessage = e.message, isActing = false) }
            }
        }
    }

    /** 并行拉取快照与备份列表；任一失败不影响其余部分展示。 */
    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val snapshotsDeferred = async { runCatching { vpsControlRepository.fetchSnapshots(instanceId) } }
            val backupsDeferred = async { runCatching { vpsControlRepository.fetchBackups(instanceId) } }
            val snapshotsResult = snapshotsDeferred.await()
            val backupsResult = backupsDeferred.await()
            loaded = snapshotsResult.isSuccess || backupsResult.isSuccess
            _uiState.update {
                it.copy(
                    isLoading = false,
                    snapshots = snapshotsResult.getOrDefault(emptyList()),
                    backups = backupsResult.getOrDefault(emptyList()),
                    errorMessage =
                        firstKiwiVmMessage(
                            snapshotsResult.exceptionOrNull(),
                            backupsResult.exceptionOrNull(),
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