package pro.junjie.kiwipocket.ui.instances.iso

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

/** [IsoViewModel] 测试：挂载 / 卸载操作与输入校验。 */
@OptIn(ExperimentalCoroutinesApi::class)
class IsoViewModelTest {

    private class FakeVpsControlRepository(
        val writeError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var mountCalls = 0
        var lastIso: String? = null
        var unmountCalls = 0

        override suspend fun mountIso(instanceId: Long, iso: String) {
            mountCalls++
            lastIso = iso
            writeError?.let { throw it }
        }

        override suspend fun unmountIso(instanceId: Long) {
            unmountCalls++
            writeError?.let { throw it }
        }

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) = error("unused")

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult = error("unused")

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String = error("unused")

        override suspend fun shellScriptExec(instanceId: Long, script: String): String = error("unused")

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
    fun `mountIso 去除首尾空白后提交并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = IsoViewModel(repo)
            vm.bind(1)
            vm.mountIso("  /root/custom.iso  ")
            assertEquals(1, repo.mountCalls)
            assertEquals("/root/custom.iso", repo.lastIso)
            assertEquals(IsoAction.MOUNT, vm.uiState.value.lastAction)
        }

    @Test
    fun `mountIso 输入全空白或未绑定时不发起请求`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = IsoViewModel(repo)
            vm.bind(1)
            vm.mountIso("   ")
            assertEquals(0, repo.mountCalls)
            val unbound = IsoViewModel(repo)
            unbound.mountIso("/root/custom.iso")
            assertEquals(0, repo.mountCalls)
        }

    @Test
    fun `unmountIso 提交并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = IsoViewModel(repo)
            vm.bind(1)
            vm.unmountIso()
            assertEquals(1, repo.unmountCalls)
            assertEquals(IsoAction.UNMOUNT, vm.uiState.value.lastAction)
            vm.consumeLastAction()
            assertNull(vm.uiState.value.lastAction)
        }

    @Test
    fun `操作失败时展示错误且不标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository(writeError = KiwiVmException(4, "mount failed"))
            val vm = IsoViewModel(repo)
            vm.bind(1)
            vm.mountIso("/root/custom.iso")
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertNull(state.lastAction)
            assertEquals("mount failed", state.errorMessage)
        }
}