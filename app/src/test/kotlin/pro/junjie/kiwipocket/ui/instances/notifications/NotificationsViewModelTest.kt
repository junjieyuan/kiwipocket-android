package pro.junjie.kiwipocket.ui.instances.notifications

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

/** [NotificationsViewModel] 测试：偏好加载、乐观切换与失败回滚。 */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {

    private class FakeVpsControlRepository(
        val preferences: NotificationPreferences = NotificationPreferences(),
        val loadError: KiwiVmException? = null,
        val saveError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var submitted: List<NotificationPreference>? = null

        override suspend fun fetchNotificationPreferences(instanceId: Long): NotificationPreferences {
            loadError?.let { throw it }
            return preferences
        }

        override suspend fun setNotificationPreferences(instanceId: Long, preferences: List<NotificationPreference>) {
            submitted = preferences
            saveError?.let { throw it }
        }

        override suspend fun fetchSnapshots(instanceId: Long): List<Snapshot> = error("unused")

        override suspend fun createSnapshot(instanceId: Long, description: String?) = error("unused")

        override suspend fun deleteSnapshot(instanceId: Long, fileName: String) = error("unused")

        override suspend fun restoreSnapshot(instanceId: Long, fileName: String) = error("unused")

        override suspend fun toggleSnapshotSticky(instanceId: Long, fileName: String, sticky: Boolean) = error("unused")

        override suspend fun exportSnapshot(instanceId: Long, fileName: String): String = error("unused")

        override suspend fun importSnapshot(instanceId: Long, sourceVeid: String, sourceToken: String) = error("unused")

        override suspend fun fetchBackups(instanceId: Long): List<Backup> = error("unused")

        override suspend fun copyBackupToSnapshot(instanceId: Long, backupToken: String) = error("unused")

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
        override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo = error("unused")

        override suspend fun startMigration(instanceId: Long, location: String): MigrationResult = error("unused")

        override suspend fun mountIso(instanceId: Long, iso: String) = error("unused")

        override suspend fun unmountIso(instanceId: Long) = error("unused")

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) = error("unused")

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult = error("unused")

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String = error("unused")

        override suspend fun shellScriptExec(instanceId: Long, script: String): String = error("unused")
    }

    private val samplePrefs =
        NotificationPreferences(
            notificationEmail = "demo@example.com",
            preferences =
                listOf(
                    NotificationPreference(preferenceId = "0", category = "System", name = "重装通知", enabled = true),
                    NotificationPreference(preferenceId = "1", category = "System", name = "快照通知", enabled = false),
                ),
        )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `bind 后加载偏好与接收邮箱`() =
        runTest {
            val repo = FakeVpsControlRepository(preferences = samplePrefs)
            val vm = NotificationsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("demo@example.com", state.notificationEmail)
            assertEquals(2, state.preferences.size)
            assertNull(state.errorMessage)
        }

    @Test
    fun `加载失败时展示错误`() =
        runTest {
            val repo = FakeVpsControlRepository(loadError = KiwiVmException(1, "load failed"))
            val vm = NotificationsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertTrue(state.preferences.isEmpty())
            assertEquals("load failed", state.errorMessage)
        }

    @Test
    fun `切换开关提交完整偏好列表并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository(preferences = samplePrefs)
            val vm = NotificationsViewModel(repo)
            vm.bind(1)
            vm.togglePreference("1", enabled = true)
            val state = vm.uiState.value
            assertFalse(state.isSaving)
            assertTrue(state.saveSucceeded)
            // 提交的是切换后的完整列表
            assertEquals(
                listOf(
                    NotificationPreference(preferenceId = "0", category = "System", name = "重装通知", enabled = true),
                    NotificationPreference(preferenceId = "1", category = "System", name = "快照通知", enabled = true),
                ),
                repo.submitted,
            )
            assertTrue(state.preferences[1].enabled)
        }

    @Test
    fun `切换为相同状态时不发起提交`() =
        runTest {
            val repo = FakeVpsControlRepository(preferences = samplePrefs)
            val vm = NotificationsViewModel(repo)
            vm.bind(1)
            vm.togglePreference("0", enabled = true)
            assertNull(repo.submitted)
        }

    @Test
    fun `提交失败时回滚状态并展示错误`() =
        runTest {
            val repo = FakeVpsControlRepository(preferences = samplePrefs, saveError = KiwiVmException(5, "save failed"))
            val vm = NotificationsViewModel(repo)
            vm.bind(1)
            vm.togglePreference("1", enabled = true)
            val state = vm.uiState.value
            assertFalse(state.isSaving)
            assertFalse(state.saveSucceeded)
            // 回滚为切换前的状态
            assertFalse(state.preferences[1].enabled)
            assertEquals("save failed", state.errorMessage)
        }

    @Test
    fun `消费保存结果后提示被清除`() =
        runTest {
            val repo = FakeVpsControlRepository(preferences = samplePrefs)
            val vm = NotificationsViewModel(repo)
            vm.bind(1)
            vm.togglePreference("1", enabled = true)
            vm.consumeSaveResult()
            assertFalse(vm.uiState.value.saveSucceeded)
        }
}