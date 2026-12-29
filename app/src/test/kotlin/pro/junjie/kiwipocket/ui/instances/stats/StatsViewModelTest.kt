package pro.junjie.kiwipocket.ui.instances.stats

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/** [StatsViewModel] 测试：并行加载、部分失败降级与错误展示。 */
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private class FakeVpsControlRepository(
        val usagePoints: List<UsageStatPoint> = emptyList(),
        val auditEntries: List<AuditLogEntry> = emptyList(),
        val usageError: KiwiVmException? = null,
        val auditError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var usageCalls = 0
        var auditCalls = 0

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo =
            throw UnsupportedOperationException()

        override suspend fun performPowerAction(instanceId: Long, action: PowerAction) =
            throw UnsupportedOperationException()

        override suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo =
            throw UnsupportedOperationException()

        override suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult =
            throw UnsupportedOperationException()

        override suspend fun fetchSshKeys(instanceId: Long): SshKeysInfo = error("unused")

        override suspend fun updateSshKeys(instanceId: Long, sshKeys: String) = error("unused")

        override suspend fun resetRootPassword(instanceId: Long): String = error("unused")

        override suspend fun fetchRawUsageStats(instanceId: Long): List<UsageStatPoint> {
            usageCalls++
            usageError?.let { throw it }
            return usagePoints
        }

        override suspend fun fetchAuditLog(instanceId: Long): List<AuditLogEntry> {
            auditCalls++
            auditError?.let { throw it }
            return auditEntries
        }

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

    private val samplePoints =
        listOf(
            UsageStatPoint(timestampEpochSeconds = 100, networkInBytes = 10, networkOutBytes = 5),
            UsageStatPoint(timestampEpochSeconds = 200, networkInBytes = 20, networkOutBytes = 15),
        )

    private val sampleEntries =
        listOf(
            AuditLogEntry(timestampEpochSeconds = 300, type = "power", description = "restarted"),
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
    fun `bind 后并行加载用量统计与审计日志`() =
        runTest {
            val repo = FakeVpsControlRepository(usagePoints = samplePoints, auditEntries = sampleEntries)
            val vm = StatsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals(1, repo.usageCalls)
            assertEquals(1, repo.auditCalls)
            assertEquals(samplePoints, state.usagePoints)
            assertEquals(sampleEntries, state.auditEntries)
        }

    @Test
    fun `用量统计失败时仍展示审计日志并提示错误`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    auditEntries = sampleEntries,
                    usageError = KiwiVmException(1, "usage failed"),
                )
            val vm = StatsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertTrue(state.usagePoints.isEmpty())
            assertEquals(sampleEntries, state.auditEntries)
            assertEquals("usage failed", state.errorMessage)
        }

    @Test
    fun `审计日志失败时仍展示用量统计`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    usagePoints = samplePoints,
                    auditError = KiwiVmException(2, "audit failed"),
                )
            val vm = StatsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertEquals(samplePoints, state.usagePoints)
            assertTrue(state.auditEntries.isEmpty())
            assertEquals("audit failed", state.errorMessage)
        }

    @Test
    fun `两者都失败时展示错误信息`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    usageError = KiwiVmException(1, "usage failed"),
                    auditError = KiwiVmException(2, "audit failed"),
                )
            val vm = StatsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertTrue(state.usagePoints.isEmpty())
            assertTrue(state.auditEntries.isEmpty())
            assertEquals("usage failed", state.errorMessage)
        }

    @Test
    fun `重复 bind 同一实例不重复加载`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = StatsViewModel(repo)
            vm.bind(1)
            vm.bind(1)
            assertEquals(1, repo.usageCalls)
        }
}