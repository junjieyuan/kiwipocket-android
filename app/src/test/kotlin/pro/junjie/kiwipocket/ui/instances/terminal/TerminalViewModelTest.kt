package pro.junjie.kiwipocket.ui.instances.terminal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.AvailableOsInfo
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationResult
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.domain.model.NotificationPreferences
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.ShellExecResult
import pro.junjie.kiwipocket.domain.model.Snapshot
import pro.junjie.kiwipocket.domain.model.SshKeysInfo
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.model.UsageStatPoint
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository

/** [TerminalViewModel] 测试：命令执行、cd 切换与错误处理。 */
@OptIn(ExperimentalCoroutinesApi::class)
class TerminalViewModelTest {

    private class FakeVpsControlRepository(
        val execResult: ShellExecResult = ShellExecResult(exitCode = 0, output = "ok"),
        val execError: KiwiVmException? = null,
        val cdPwd: String = "/root",
        val cdError: KiwiVmException? = null,
        val scriptLog: String = "shell-script.log",
        val scriptError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var lastCommand: String? = null
        var lastCdCurrentDir: String? = null
        var lastCdNewDir: String? = null
        var lastScript: String? = null

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult {
            lastCommand = command
            execError?.let { throw it }
            return execResult
        }

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String {
            lastCdCurrentDir = currentDir
            lastCdNewDir = newDir
            cdError?.let { throw it }
            return cdPwd
        }

        override suspend fun shellScriptExec(instanceId: Long, script: String): String {
            lastScript = script
            scriptError?.let { throw it }
            return scriptLog
        }

        override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo = error("unused")

        override suspend fun startMigration(instanceId: Long, location: String): MigrationResult = error("unused")

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) = error("unused")

        override suspend fun fetchSnapshots(instanceId: Long): List<Snapshot> = error("unused")

        override suspend fun createSnapshot(instanceId: Long, description: String?) = error("unused")

        override suspend fun deleteSnapshot(instanceId: Long, fileName: String) = error("unused")

        override suspend fun restoreSnapshot(instanceId: Long, fileName: String) = error("unused")

        override suspend fun toggleSnapshotSticky(instanceId: Long, fileName: String, sticky: Boolean) = error("unused")

        override suspend fun exportSnapshot(instanceId: Long, fileName: String): String = error("unused")

        override suspend fun importSnapshot(instanceId: Long, sourceVeid: String, sourceToken: String) = error("unused")

        override suspend fun fetchBackups(instanceId: Long): List<Backup> = error("unused")

        override suspend fun copyBackupToSnapshot(instanceId: Long, backupToken: String) = error("unused")

        override suspend fun fetchNotificationPreferences(instanceId: Long): NotificationPreferences = error("unused")

        override suspend fun setNotificationPreferences(instanceId: Long, preferences: List<NotificationPreference>) = error("unused")

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo = error("unused")

        override suspend fun performPowerAction(instanceId: Long, action: PowerAction) = error("unused")

        override suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo = error("unused")

        override suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult = error("unused")

        override suspend fun fetchSshKeys(instanceId: Long): SshKeysInfo = error("unused")

        override suspend fun updateSshKeys(instanceId: Long, sshKeys: String) = error("unused")

        override suspend fun resetRootPassword(instanceId: Long): String = error("unused")

        override suspend fun fetchRawUsageStats(instanceId: Long): List<UsageStatPoint> = error("unused")

        override suspend fun fetchAuditLog(instanceId: Long): List<AuditLogEntry> = error("unused")

        override suspend fun fetchSuspensionDetails(instanceId: Long): SuspensionDetails = error("unused")

        override suspend fun fetchPolicyViolations(instanceId: Long): List<PolicyViolation> = error("unused")

        override suspend fun unsuspend(instanceId: Long, recordId: Long) = error("unused")

        override suspend fun resolvePolicyViolation(instanceId: Long, recordId: Long) = error("unused")

        override suspend fun fetchRateLimitStatus(instanceId: Long): RateLimitStatus = error("unused")

        override suspend fun setHostname(instanceId: Long, hostname: String) = error("unused")

        override suspend fun setPtr(instanceId: Long, ip: String, ptr: String) = error("unused")

        override suspend fun addIpv6(instanceId: Long): String = error("unused")

        override suspend fun deleteIpv6(instanceId: Long, subnet: String) = error("unused")

        override suspend fun fetchAvailablePrivateIps(instanceId: Long): List<String> = error("unused")

        override suspend fun assignPrivateIp(instanceId: Long, ip: String?): List<String> = error("unused")

        override suspend fun deletePrivateIp(instanceId: Long, ip: String) = error("unused")

        override suspend fun mountIso(instanceId: Long, iso: String) = error("unused")

        override suspend fun unmountIso(instanceId: Long) = error("unused")
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `普通命令透传并追加输出行`() =
        runTest {
            val repo = FakeVpsControlRepository(execResult = ShellExecResult(exitCode = 0, output = "total 0"))
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("df -h /")
            assertEquals("df -h /", repo.lastCommand)
            val state = vm.uiState.value
            assertFalse(state.isSending)
            assertEquals(1, state.lines.size)
            assertEquals("df -h /", state.lines[0].command)
            assertEquals("total 0", state.lines[0].output)
            assertEquals(0, state.lines[0].exitCode)
            assertFalse(state.lines[0].isError)
        }

    @Test
    fun `非零退出码不抛异常且标记错误行`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    execResult = ShellExecResult(exitCode = 2, output = "ls: cannot access '/x'"),
                )
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("ls /x")
            val line = vm.uiState.value.lines.single()
            assertEquals(2, line.exitCode)
            assertTrue(line.isError)
            assertEquals("ls: cannot access '/x'", line.output)
        }

    @Test
    fun `请求失败时以错误行展示异常信息`() =
        runTest {
            val repo = FakeVpsControlRepository(execError = KiwiVmException(null, "网络请求失败，请检查连接"))
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("uptime")
            val line = vm.uiState.value.lines.single()
            assertTrue(line.isError)
            assertNull(line.exitCode)
            assertEquals("网络请求失败，请检查连接", line.output)
            assertFalse(vm.uiState.value.isSending)
        }

    @Test
    fun `cd 走专用接口并更新工作目录`() =
        runTest {
            val repo = FakeVpsControlRepository(cdPwd = "/var/log")
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("cd /var/log")
            // 工作目录未知时 currentDir 传空串，由服务端按默认目录处理
            assertEquals("", repo.lastCdCurrentDir)
            assertEquals("/var/log", repo.lastCdNewDir)
            assertEquals("/var/log", vm.uiState.value.currentDir)
            val line = vm.uiState.value.lines.single()
            assertEquals("/var/log", line.output)
            assertEquals(0, line.exitCode)
            // 第二次 cd 携带上次返回的工作目录
            vm.submit("cd nginx")
            assertEquals("/var/log", repo.lastCdCurrentDir)
            assertEquals("/var/log", vm.uiState.value.currentDir)
        }

    @Test
    fun `cd 失败时展示错误行且不更新工作目录`() =
        runTest {
            val repo = FakeVpsControlRepository(cdError = KiwiVmException(1, "No such file or directory"))
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("cd /nonexistent")
            assertNull(vm.uiState.value.currentDir)
            val line = vm.uiState.value.lines.single()
            assertTrue(line.isError)
            assertEquals("No such file or directory", line.output)
        }

    @Test
    fun `cd 缺参数时展示用法提示且不发起请求`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("cd")
            assertNull(repo.lastCdNewDir)
            val line = vm.uiState.value.lines.single()
            assertTrue(line.isError)
            assertTrue(line.usageHint)
        }

    @Test
    fun `空命令与未绑定时忽略`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = TerminalViewModel(repo)
            vm.submit("uptime") // 未 bind
            assertNull(repo.lastCommand)
            vm.bind(1)
            vm.submit("   ")
            assertNull(repo.lastCommand)
            assertTrue(vm.uiState.value.lines.isEmpty())
        }

    @Test
    fun `脚本提交成功时追加脚本行并回显日志文件名`() =
        runTest {
            val repo = FakeVpsControlRepository(scriptLog = "shell-script-8f3a1c.log")
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submitScript("apt update\napt upgrade -y")
            assertEquals("apt update\napt upgrade -y", repo.lastScript)
            val line = vm.uiState.value.lines.single()
            assertTrue(line.script)
            assertEquals("shell-script-8f3a1c.log", line.output)
            assertEquals(0, line.exitCode)
            assertFalse(line.isError)
            assertFalse(vm.uiState.value.isSending)
        }

    @Test
    fun `脚本提交失败时以错误行展示`() =
        runTest {
            val repo = FakeVpsControlRepository(scriptError = KiwiVmException(null, "网络请求失败，请检查连接"))
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submitScript("echo hi")
            val line = vm.uiState.value.lines.single()
            assertTrue(line.script)
            assertTrue(line.isError)
            assertEquals("网络请求失败，请检查连接", line.output)
            assertFalse(vm.uiState.value.isSending)
        }

    @Test
    fun `空白脚本与请求进行中时忽略提交`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submitScript("   \n  ")
            assertNull(repo.lastScript)
            assertTrue(vm.uiState.value.lines.isEmpty())
        }

    @Test
    fun `重新绑定同一实例不重置会话`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = TerminalViewModel(repo)
            vm.bind(1)
            vm.submit("uptime")
            vm.bind(1)
            assertEquals(1, vm.uiState.value.lines.size)
        }
}