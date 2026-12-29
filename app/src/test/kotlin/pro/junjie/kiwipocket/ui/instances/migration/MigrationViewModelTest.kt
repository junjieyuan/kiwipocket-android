package pro.junjie.kiwipocket.ui.instances.migration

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
import pro.junjie.kiwipocket.domain.model.MigrationLocation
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

/** [MigrationViewModel] 测试：地点加载与迁移启动。 */
@OptIn(ExperimentalCoroutinesApi::class)
class MigrationViewModelTest {

    private class FakeVpsControlRepository(
        val info: MigrationInfo = MigrationInfo(),
        val loadError: KiwiVmException? = null,
        val migrateResult: MigrationResult = MigrationResult(),
        val migrateError: KiwiVmException? = null,
        val serviceInfo: ServiceInfo = ServiceInfo(),
        val serviceInfoError: KiwiVmException? = null,
        val cloneError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var lastMigratedLocation: String? = null
        var lastClonedIp: String? = null
        var lastClonedSshPort: Int? = null
        var lastClonedRootPassword: String? = null

        override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo {
            loadError?.let { throw it }
            return info
        }

        override suspend fun startMigration(instanceId: Long, location: String): MigrationResult {
            lastMigratedLocation = location
            migrateError?.let { throw it }
            return migrateResult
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

        override suspend fun fetchNotificationPreferences(instanceId: Long): NotificationPreferences = error("unused")

        override suspend fun setNotificationPreferences(instanceId: Long, preferences: List<NotificationPreference>) = error("unused")

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo {
            serviceInfoError?.let { throw it }
            return serviceInfo
        }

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

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) {
            lastClonedIp = ip
            lastClonedSshPort = sshPort
            lastClonedRootPassword = rootPassword
            cloneError?.let { throw it }
        }

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult = error("unused")

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String = error("unused")

        override suspend fun shellScriptExec(instanceId: Long, script: String): String = error("unused")
    }

    private val sampleInfo =
        MigrationInfo(
            currentLocation = "USCA_2",
            locations =
                listOf(
                    MigrationLocation("USCA_2", "Los Angeles", 1.0),
                    MigrationLocation("USCM_1", "Seattle", 1.0),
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
    fun `bind 后加载地点列表`() =
        runTest {
            val repo = FakeVpsControlRepository(info = sampleInfo)
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("USCA_2", state.migrationInfo?.currentLocation)
            assertEquals(2, state.migrationInfo?.locations?.size)
            assertNull(state.errorMessage)
        }

    @Test
    fun `加载失败时展示错误`() =
        runTest {
            val repo = FakeVpsControlRepository(loadError = KiwiVmException(1, "load failed"))
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertNull(state.migrationInfo)
            assertEquals("load failed", state.errorMessage)
        }

    @Test
    fun `startMigration 透传地点代码并记录结果`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    info = sampleInfo,
                    migrateResult = MigrationResult(notificationEmail = "demo@example.com", newIps = listOf("203.0.113.50")),
                )
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            vm.startMigration(MigrationLocation("USCM_1"))
            assertEquals("USCM_1", repo.lastMigratedLocation)
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertEquals("demo@example.com", state.lastMigration?.notificationEmail)
            assertEquals(listOf("203.0.113.50"), state.lastMigration?.newIps)
            vm.consumeLastMigration()
            assertNull(vm.uiState.value.lastMigration)
        }

    @Test
    fun `startMigration 失败时展示错误`() =
        runTest {
            val repo = FakeVpsControlRepository(info = sampleInfo, migrateError = KiwiVmException(3, "migrate failed"))
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            vm.startMigration(MigrationLocation("USCM_1"))
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertNull(state.lastMigration)
            assertEquals("migrate failed", state.errorMessage)
        }

    @Test
    fun `bind 后尽力获取虚拟化类型并转小写`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    info = sampleInfo,
                    serviceInfo = ServiceInfo(vmType = "OVZ"),
                )
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            assertEquals("ovz", vm.uiState.value.vmType)
        }

    @Test
    fun `虚拟化类型获取失败不影响主流程`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    info = sampleInfo,
                    serviceInfoError = KiwiVmException(1, "info failed"),
                )
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("USCA_2", state.migrationInfo?.currentLocation)
            assertNull(state.vmType)
            assertNull(state.errorMessage)
        }

    @Test
    fun `cloneFromExternalServer 透传参数并标记提交成功`() =
        runTest {
            val repo = FakeVpsControlRepository(info = sampleInfo)
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            vm.cloneFromExternalServer("203.0.113.200", 2222, "remote-pw")
            assertEquals("203.0.113.200", repo.lastClonedIp)
            assertEquals(2222, repo.lastClonedSshPort)
            assertEquals("remote-pw", repo.lastClonedRootPassword)
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertTrue(state.isCloneSubmitted)
            vm.consumeCloneSubmitted()
            assertFalse(vm.uiState.value.isCloneSubmitted)
        }

    @Test
    fun `cloneFromExternalServer 失败时展示错误`() =
        runTest {
            val repo = FakeVpsControlRepository(info = sampleInfo, cloneError = KiwiVmException(300, "OVZ only"))
            val vm = MigrationViewModel(repo)
            vm.bind(1)
            vm.cloneFromExternalServer("203.0.113.200", 22, "pw")
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertFalse(state.isCloneSubmitted)
            assertEquals("OVZ only", state.errorMessage)
        }
}