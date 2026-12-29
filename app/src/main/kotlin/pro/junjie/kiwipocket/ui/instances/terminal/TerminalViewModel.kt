package pro.junjie.kiwipocket.ui.instances.terminal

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

/** 终端历史记录中的一条：命令行 + 输出。 */
data class TerminalLine(
    val id: Long,
    val command: String,
    val output: String?,
    /** 命令退出码（0 = 成功）；请求失败时为 null。 */
    val exitCode: Int?,
    val isError: Boolean = false,
    /** cd 缺参数时的用法提示行（非服务端输出）。 */
    val usageHint: Boolean = false,
    /** shellScript/exec 提交行：output 为服务端返回的日志文件名（异步执行，无输出回显）。 */
    val script: Boolean = false,
)

data class TerminalUiState(
    val isSending: Boolean = false,
    /** 最近一次 basicShell/cd 返回的工作目录；未知时为 null。 */
    val currentDir: String? = null,
    val lines: List<TerminalLine> = emptyList(),
)

/**
 * 终端（基础 Shell）ViewModel：命令控制台。
 *
 * KiwiVM basicShell 为单条命令同步执行（无会话 / 交互式 TTY）：
 * - `cd <目录>` 走 basicShell/cd（服务端按 currentDir/newDir 切换并返回 pwd）；
 * - 其余命令走 basicShell/exec，退出码与输出原样追加到历史。
 */
@HiltViewModel
class TerminalViewModel @Inject constructor(
    private val vpsControlRepository: VpsControlRepository,
) : ViewModel() {

    private var instanceId: Long = 0L
    private var nextLineId = 0L

    private val _uiState = MutableStateFlow(TerminalUiState())
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    fun bind(id: Long) {
        if (instanceId == id) return
        instanceId = id
        _uiState.value = TerminalUiState()
    }

    /**
     * 提交 Shell 脚本（shellScript/exec，异步 fire-and-forget）。
     *
     * 接口设计上不提供输出读取途径，仅将服务端返回的日志文件名追加到历史。
     */
    fun submitScript(script: String) {
        if (script.isBlank() || instanceId == 0L || _uiState.value.isSending) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true) }
            try {
                val log = vpsControlRepository.shellScriptExec(instanceId, script)
                appendLine(command = script, output = log, exitCode = 0, script = true)
            } catch (e: KiwiVmException) {
                appendLine(command = script, output = e.message, exitCode = null, isError = true, script = true)
            } finally {
                _uiState.update { it.copy(isSending = false) }
            }
        }
    }

    /** 提交一条命令；空命令与请求进行中时忽略。 */
    fun submit(rawCommand: String) {
        val command = rawCommand.trim()
        if (command.isEmpty() || instanceId == 0L || _uiState.value.isSending) return
        // cd 由专用接口处理：basicShell/exec 不携带目录参数。
        if (command == "cd" || command.startsWith("cd ")) {
            val target = command.removePrefix("cd").trim()
            if (target.isEmpty()) {
                appendLine(command, output = null, exitCode = null, isError = true, usageHint = true)
                return
            }
            launchCd(command, target)
        } else {
            launchExec(command)
        }
    }

    private fun launchExec(command: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true) }
            try {
                val result = vpsControlRepository.execShellCommand(instanceId, command)
                appendLine(command, result.output, result.exitCode, isError = result.exitCode != 0)
            } catch (e: KiwiVmException) {
                appendLine(command, e.message, exitCode = null, isError = true)
            } finally {
                _uiState.update { it.copy(isSending = false) }
            }
        }
    }

    private fun launchCd(command: String, target: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true) }
            try {
                // 工作目录未知时传空串，由服务端按默认目录处理。
                val pwd = vpsControlRepository.shellCd(instanceId, _uiState.value.currentDir ?: "", target)
                _uiState.update { it.copy(currentDir = pwd) }
                appendLine(command, pwd, exitCode = 0)
            } catch (e: KiwiVmException) {
                appendLine(command, e.message, exitCode = null, isError = true)
            } finally {
                _uiState.update { it.copy(isSending = false) }
            }
        }
    }

    private fun appendLine(
        command: String,
        output: String?,
        exitCode: Int?,
        isError: Boolean = false,
        usageHint: Boolean = false,
        script: Boolean = false,
    ) {
        _uiState.update { state ->
            state.copy(
                lines =
                    state.lines +
                        TerminalLine(
                            id = nextLineId++,
                            command = command,
                            // cd 缺参数时展示用法提示而非服务端输出。
                            output = if (usageHint) null else output,
                            exitCode = exitCode,
                            isError = isError,
                            usageHint = usageHint,
                            script = script,
                        ),
            )
        }
    }
}