package pro.junjie.kiwipocket.ui.instances.reinstall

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

/** [ReinstallViewModel] 测试：OS 列表加载、默认选中、重装提交与错误路径。 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReinstallViewModelTest {

    private class FakeVpsControlRepository(
        val availableOs: AvailableOsInfo = AvailableOsInfo(),
        val reinstallResult: ReinstallResult? = null,
        val loadError: KiwiVmException? = null,
        val reinstallError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var requestedOs: String? = null
        var reinstallCalls = 0

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo =
            throw UnsupportedOperationException()

        override suspend fun performPowerAction(instanceId: Long, action: PowerAction) =
            throw UnsupportedOperationException()

        override suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo {
            loadError?.let { throw it }
            return availableOs
        }

        override suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult {
            reinstallCalls++
            requestedOs = os
            reinstallError?.let { throw it }
            return reinstallResult ?: error("no result configured")
        }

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
        override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo = error("unused")

        override suspend fun startMigration(instanceId: Long, location: String): MigrationResult = error("unused")

        override suspend fun mountIso(instanceId: Long, iso: String) = error("unused")

        override suspend fun unmountIso(instanceId: Long) = error("unused")

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) = error("unused")

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult = error("unused")

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String = error("unused")

        override suspend fun shellScriptExec(instanceId: Long, script: String): String = error("unused")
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
    fun `加载 OS 列表并默认选中当前已安装项`() =
        runTest {
            val vm =
                ReinstallViewModel(
                    FakeVpsControlRepository(
                        availableOs =
                            AvailableOsInfo(
                                installed = "almalinux-10-x86_64",
                                templates = listOf("almalinux-10-x86_64", "debian-12"),
                            ),
                    ),
                )
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("almalinux-10-x86_64", state.installed)
            assertEquals(2, state.templates.size)
            assertEquals("almalinux-10-x86_64", state.selectedOs)
        }

    @Test
    fun `无已安装项时默认选中首个模板`() =
        runTest {
            val vm =
                ReinstallViewModel(
                    FakeVpsControlRepository(
                        availableOs = AvailableOsInfo(installed = null, templates = listOf("debian-12", "ubuntu-24.04")),
                    ),
                )
            vm.bind(1)
            assertEquals("debian-12", vm.uiState.value.selectedOs)
        }

    @Test
    fun `选择 OS 后提交重装并携带结果`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    availableOs = AvailableOsInfo(installed = "a", templates = listOf("a", "b")),
                    reinstallResult = ReinstallResult(rootPassword = "pw", sshPort = 22),
                )
            val vm = ReinstallViewModel(repo)
            vm.bind(1)
            vm.selectOs("b")
            vm.reinstall()
            val state = vm.uiState.value
            assertFalse(state.isReinstalling)
            assertEquals(1, repo.reinstallCalls)
            assertEquals("b", repo.requestedOs)
            assertEquals("pw", state.result?.rootPassword)
            assertEquals(22, state.result?.sshPort)
        }

    @Test
    fun `未选中 OS 时不发起重装`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    availableOs = AvailableOsInfo(installed = null, templates = emptyList()),
                )
            val vm = ReinstallViewModel(repo)
            vm.bind(1)
            assertNull(vm.uiState.value.selectedOs)
            vm.reinstall()
            assertEquals(0, repo.reinstallCalls)
        }

    @Test
    fun `加载失败时展示错误信息`() =
        runTest {
            val vm =
                ReinstallViewModel(
                    FakeVpsControlRepository(loadError = KiwiVmException(1, "load failed")),
                )
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("load failed", state.errorMessage)
        }

    @Test
    fun `重装失败时展示错误且不产出结果`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    availableOs = AvailableOsInfo(installed = "a", templates = listOf("a")),
                    reinstallError = KiwiVmException(2, "invalid os"),
                )
            val vm = ReinstallViewModel(repo)
            vm.bind(1)
            vm.reinstall()
            val state = vm.uiState.value
            assertFalse(state.isReinstalling)
            assertNull(state.result)
            assertEquals("invalid os", state.errorMessage)
        }
}