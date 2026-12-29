package pro.junjie.kiwipocket.ui.instances.abuse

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
import pro.junjie.kiwipocket.domain.model.SuspensionRecord
import pro.junjie.kiwipocket.domain.model.UsageStatPoint
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository

/** [AbuseViewModel] 测试：三类数据并行加载、部分失败降级与解除/标记操作。 */
@OptIn(ExperimentalCoroutinesApi::class)
class AbuseViewModelTest {

    private class FakeVpsControlRepository(
        val rateLimit: RateLimitStatus = RateLimitStatus(),
        val suspensionDetails: SuspensionDetails = SuspensionDetails(),
        val violations: List<PolicyViolation> = emptyList(),
        val rateLimitError: KiwiVmException? = null,
        val suspensionError: KiwiVmException? = null,
        val violationsError: KiwiVmException? = null,
        val unsuspendError: KiwiVmException? = null,
        val resolveError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var unsuspendCalls = 0
        var lastUnsuspendedId: Long? = null
        var resolveCalls = 0
        var lastResolvedId: Long? = null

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

        override suspend fun fetchRawUsageStats(instanceId: Long): List<UsageStatPoint> = error("unused")

        override suspend fun fetchAuditLog(instanceId: Long): List<AuditLogEntry> = error("unused")

        override suspend fun fetchSuspensionDetails(instanceId: Long): SuspensionDetails {
            suspensionError?.let { throw it }
            return suspensionDetails
        }

        override suspend fun fetchPolicyViolations(instanceId: Long): List<PolicyViolation> {
            violationsError?.let { throw it }
            return violations
        }

        override suspend fun unsuspend(instanceId: Long, recordId: Long) {
            unsuspendCalls++
            lastUnsuspendedId = recordId
            unsuspendError?.let { throw it }
        }

        override suspend fun resolvePolicyViolation(instanceId: Long, recordId: Long) {
            resolveCalls++
            lastResolvedId = recordId
            resolveError?.let { throw it }
        }

        override suspend fun fetchRateLimitStatus(instanceId: Long): RateLimitStatus {
            rateLimitError?.let { throw it }
            return rateLimit
        }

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

    private val sampleDetails =
        SuspensionDetails(
            suspensionCount = 1,
            totalAbusePoints = 10,
            maxAbusePoints = 50,
            suspensions = listOf(SuspensionRecord(recordId = 101, flag = "spam", isSoft = true)),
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
    fun `bind 后并行加载速率限制、暂停详情与违规记录`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    rateLimit = RateLimitStatus(remainingPoints15min = 90, remainingPoints24h = 850),
                    suspensionDetails = sampleDetails,
                )
            val vm = AbuseViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals(90L, state.rateLimit?.remainingPoints15min)
            assertEquals(1, state.suspensionDetails?.suspensions?.size)
            assertTrue(state.policyViolations.isEmpty())
            assertNull(state.errorMessage)
        }

    @Test
    fun `暂停详情失败时仍展示其余数据并提示错误`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    rateLimit = RateLimitStatus(remainingPoints15min = 50),
                    suspensionError = KiwiVmException(1, "suspension failed"),
                )
            val vm = AbuseViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals(50L, state.rateLimit?.remainingPoints15min)
            assertNull(state.suspensionDetails)
            assertEquals("suspension failed", state.errorMessage)
        }

    @Test
    fun `unsuspend 透传 record_id 并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = AbuseViewModel(repo)
            vm.bind(1)
            vm.unsuspend(101)
            val state = vm.uiState.value
            assertEquals(1, repo.unsuspendCalls)
            assertEquals(101L, repo.lastUnsuspendedId)
            assertFalse(state.isActing)
            assertEquals(AbuseAction.UNSUSPEND, state.lastAction)
        }

    @Test
    fun `unsuspend 失败时展示错误且不标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository(unsuspendError = KiwiVmException(7, "not soft"))
            val vm = AbuseViewModel(repo)
            vm.bind(1)
            vm.unsuspend(101)
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertNull(state.lastAction)
            assertEquals("not soft", state.errorMessage)
        }

    @Test
    fun `resolvePolicyViolation 透传 record_id 并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = AbuseViewModel(repo)
            vm.bind(1)
            vm.resolvePolicyViolation(301)
            val state = vm.uiState.value
            assertEquals(1, repo.resolveCalls)
            assertEquals(301L, repo.lastResolvedId)
            assertEquals(AbuseAction.RESOLVE_VIOLATION, state.lastAction)
        }

    @Test
    fun `消费 lastAction 后提示被清除`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = AbuseViewModel(repo)
            vm.bind(1)
            vm.unsuspend(101)
            vm.consumeLastAction()
            assertNull(vm.uiState.value.lastAction)
        }
}