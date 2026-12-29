package pro.junjie.kiwipocket.ui.instances.credentials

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

/** [CredentialsViewModel] 测试：密钥加载、更新提交流程与 root 密码重置的错误路径。 */
@OptIn(ExperimentalCoroutinesApi::class)
class CredentialsViewModelTest {

    private class FakeVpsControlRepository(
        val sshKeys: SshKeysInfo = SshKeysInfo(),
        val loadError: KiwiVmException? = null,
        val updateError: KiwiVmException? = null,
        val resetError: KiwiVmException? = null,
        val newPassword: String = "fresh-password",
    ) : VpsControlRepository {
        var updatedKeys: String? = null
        var updateCalls = 0
        var resetCalls = 0
        var fetchCalls = 0

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo =
            throw UnsupportedOperationException()

        override suspend fun performPowerAction(instanceId: Long, action: PowerAction) =
            throw UnsupportedOperationException()

        override suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo =
            throw UnsupportedOperationException()

        override suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult =
            throw UnsupportedOperationException()

        override suspend fun fetchSshKeys(instanceId: Long): SshKeysInfo {
            fetchCalls++
            loadError?.let { throw it }
            return sshKeys
        }

        override suspend fun updateSshKeys(instanceId: Long, sshKeys: String) {
            updateCalls++
            updatedKeys = sshKeys
            updateError?.let { throw it }
        }

        override suspend fun resetRootPassword(instanceId: Long): String {
            resetCalls++
            resetError?.let { throw it }
            return newPassword
        }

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
    fun `bind 后加载 SSH 密钥`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    sshKeys =
                        SshKeysInfo(
                            preferredKeys = "vm-key",
                            veidKeys = "veid-key",
                            userKeys = "user-key",
                        ),
                )
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("vm-key", state.sshKeys?.preferredKeys)
            assertEquals("veid-key", state.sshKeys?.veidKeys)
            assertEquals("user-key", state.sshKeys?.userKeys)
        }

    @Test
    fun `密钥加载失败时展示错误信息`() =
        runTest {
            val vm =
                CredentialsViewModel(
                    FakeVpsControlRepository(loadError = KiwiVmException(1, "load failed")),
                )
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("load failed", state.errorMessage)
        }

    @Test
    fun `提交更新后透传密钥并标记成功且重新拉取`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            vm.updateSshKeys("ssh-rsa AAAA... updated")
            val state = vm.uiState.value
            assertEquals(1, repo.updateCalls)
            assertEquals("ssh-rsa AAAA... updated", repo.updatedKeys)
            assertTrue(state.keysUpdated)
            assertFalse(state.isUpdatingKeys)
            // 成功后重新拉取密钥列表
            assertEquals(2, repo.fetchCalls)
        }

    @Test
    fun `空白密钥不发起更新`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            vm.updateSshKeys("   ")
            assertEquals(0, repo.updateCalls)
        }

    @Test
    fun `更新失败时展示错误且不标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository(updateError = KiwiVmException(2, "invalid key"))
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            vm.updateSshKeys("garbage")
            val state = vm.uiState.value
            assertFalse(state.isUpdatingKeys)
            assertFalse(state.keysUpdated)
            assertEquals("invalid key", state.errorMessage)
        }

    @Test
    fun `重置密码成功后携带一次性新密码`() =
        runTest {
            val repo = FakeVpsControlRepository(newPassword = "fresh-password")
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            vm.resetRootPassword()
            val state = vm.uiState.value
            assertEquals(1, repo.resetCalls)
            assertFalse(state.isResettingPassword)
            assertEquals("fresh-password", state.newPassword)
        }

    @Test
    fun `重置密码失败时展示错误且不产出密码`() =
        runTest {
            val repo = FakeVpsControlRepository(resetError = KiwiVmException(3, "too many requests"))
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            vm.resetRootPassword()
            val state = vm.uiState.value
            assertFalse(state.isResettingPassword)
            assertNull(state.newPassword)
            assertEquals("too many requests", state.errorMessage)
        }

    @Test
    fun `消费新密码与更新提示后状态被清除`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = CredentialsViewModel(repo)
            vm.bind(1)
            vm.resetRootPassword()
            vm.updateSshKeys("k")
            assertTrue(vm.uiState.value.newPassword != null)
            assertTrue(vm.uiState.value.keysUpdated)
            vm.consumeNewPassword()
            vm.consumeKeysUpdated()
            assertNull(vm.uiState.value.newPassword)
            assertFalse(vm.uiState.value.keysUpdated)
        }
}