package pro.junjie.kiwipocket.ui.instances.snapshots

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

/** [SnapshotsViewModel] 测试：列表加载、部分失败降级与快照/备份写操作。 */
@OptIn(ExperimentalCoroutinesApi::class)
class SnapshotsViewModelTest {

    private class FakeVpsControlRepository(
        val snapshots: List<Snapshot> = emptyList(),
        val backups: List<Backup> = emptyList(),
        val snapshotsError: KiwiVmException? = null,
        val backupsError: KiwiVmException? = null,
        val writeError: KiwiVmException? = null,
        val exportToken: String = "export-tok",
    ) : VpsControlRepository {
        var createCalls = 0
        var lastDescription: String? = null
        var deleteCalls = 0
        var lastDeletedName: String? = null
        var restoreCalls = 0
        var lastRestoredName: String? = null
        var stickyCalls = 0
        var lastSticky: Boolean? = null
        var exportCalls = 0
        var importCalls = 0
        var lastImportSourceVeid: String? = null
        var lastImportSourceToken: String? = null
        var copyBackupCalls = 0
        var lastBackupToken: String? = null

        override suspend fun fetchSnapshots(instanceId: Long): List<Snapshot> {
            snapshotsError?.let { throw it }
            return snapshots
        }

        override suspend fun createSnapshot(instanceId: Long, description: String?) {
            createCalls++
            lastDescription = description
            writeError?.let { throw it }
        }

        override suspend fun deleteSnapshot(instanceId: Long, fileName: String) {
            deleteCalls++
            lastDeletedName = fileName
            writeError?.let { throw it }
        }

        override suspend fun restoreSnapshot(instanceId: Long, fileName: String) {
            restoreCalls++
            lastRestoredName = fileName
            writeError?.let { throw it }
        }

        override suspend fun toggleSnapshotSticky(instanceId: Long, fileName: String, sticky: Boolean) {
            stickyCalls++
            lastSticky = sticky
            writeError?.let { throw it }
        }

        override suspend fun exportSnapshot(instanceId: Long, fileName: String): String {
            exportCalls++
            writeError?.let { throw it }
            return exportToken
        }

        override suspend fun importSnapshot(instanceId: Long, sourceVeid: String, sourceToken: String) {
            importCalls++
            lastImportSourceVeid = sourceVeid
            lastImportSourceToken = sourceToken
            writeError?.let { throw it }
        }

        override suspend fun fetchBackups(instanceId: Long): List<Backup> {
            backupsError?.let { throw it }
            return backups
        }

        override suspend fun copyBackupToSnapshot(instanceId: Long, backupToken: String) {
            copyBackupCalls++
            lastBackupToken = backupToken
            writeError?.let { throw it }
        }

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
        override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo = error("unused")

        override suspend fun startMigration(instanceId: Long, location: String): MigrationResult = error("unused")

        override suspend fun mountIso(instanceId: Long, iso: String) = error("unused")

        override suspend fun unmountIso(instanceId: Long) = error("unused")

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) = error("unused")

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult = error("unused")

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String = error("unused")

        override suspend fun shellScriptExec(instanceId: Long, script: String): String = error("unused")
    }

    private val sampleSnapshots =
        listOf(
            Snapshot(fileName = "snap-1.tar.gz", os = "debian-12", sticky = false, purgesInDays = 6),
            Snapshot(fileName = "snap-2.tar.gz", os = "ubuntu-24.04", sticky = true),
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
    fun `bind 后并行加载快照与备份列表`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    snapshots = sampleSnapshots,
                    backups = listOf(Backup(backupToken = "tok-1", sizeBytes = 1024)),
                )
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals(2, state.snapshots.size)
            assertEquals(1, state.backups.size)
            assertNull(state.errorMessage)
        }

    @Test
    fun `备份加载失败时仍展示快照并提示错误`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    snapshots = sampleSnapshots,
                    backupsError = KiwiVmException(1, "backup failed"),
                )
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals(2, state.snapshots.size)
            assertTrue(state.backups.isEmpty())
            assertEquals("backup failed", state.errorMessage)
        }

    @Test
    fun `createSnapshot 去除空白描述并在空描述时传 null`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.createSnapshot("  before reinstall  ")
            assertEquals("before reinstall", repo.lastDescription)
            vm.createSnapshot("   ")
            assertNull(repo.lastDescription)
            assertEquals(2, repo.createCalls)
            assertEquals(SnapshotAction.CREATE, vm.uiState.value.lastAction)
        }

    @Test
    fun `deleteSnapshot 与 restoreSnapshot 透传 fileName 并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.deleteSnapshot("snap-1.tar.gz")
            assertEquals("snap-1.tar.gz", repo.lastDeletedName)
            assertEquals(SnapshotAction.DELETE, vm.uiState.value.lastAction)
            vm.restoreSnapshot("snap-2.tar.gz")
            assertEquals("snap-2.tar.gz", repo.lastRestoredName)
            assertEquals(SnapshotAction.RESTORE, vm.uiState.value.lastAction)
        }

    @Test
    fun `toggleSticky 透传目标状态并区分成功提示`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.toggleSticky("snap-1.tar.gz", sticky = true)
            assertEquals(true, repo.lastSticky)
            assertEquals(SnapshotAction.STICKY_ON, vm.uiState.value.lastAction)
            vm.toggleSticky("snap-1.tar.gz", sticky = false)
            assertEquals(false, repo.lastSticky)
            assertEquals(SnapshotAction.STICKY_OFF, vm.uiState.value.lastAction)
        }

    @Test
    fun `exportSnapshot 成功后展示 token`() =
        runTest {
            val repo = FakeVpsControlRepository(exportToken = "export-tok")
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.exportSnapshot("snap-1.tar.gz")
            assertEquals(1, repo.exportCalls)
            val state = vm.uiState.value
            assertEquals(SnapshotAction.EXPORT, state.lastAction)
            assertEquals("export-tok", state.exportToken)
            vm.consumeExportToken()
            assertNull(vm.uiState.value.exportToken)
        }

    @Test
    fun `importSnapshot 去除首尾空白，全空白时不发起请求`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.importSnapshot("  7654321  ", "  tok  ")
            assertEquals(1, repo.importCalls)
            assertEquals("7654321", repo.lastImportSourceVeid)
            assertEquals("tok", repo.lastImportSourceToken)
            vm.importSnapshot("  ", "tok")
            assertEquals(1, repo.importCalls)
            assertEquals(SnapshotAction.IMPORT, vm.uiState.value.lastAction)
        }

    @Test
    fun `copyBackupToSnapshot 透传 backupToken`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.copyBackupToSnapshot("tok-1")
            assertEquals(1, repo.copyBackupCalls)
            assertEquals("tok-1", repo.lastBackupToken)
            assertEquals(SnapshotAction.COPY_BACKUP, vm.uiState.value.lastAction)
        }

    @Test
    fun `写操作失败时展示错误且不标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository(writeError = KiwiVmException(9, "Snapshot not found"))
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.deleteSnapshot("missing.tar.gz")
            val state = vm.uiState.value
            assertFalse(state.isActing)
            assertNull(state.lastAction)
            assertEquals("Snapshot not found", state.errorMessage)
        }

    @Test
    fun `消费 lastAction 后提示被清除`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = SnapshotsViewModel(repo)
            vm.bind(1)
            vm.deleteSnapshot("snap-1.tar.gz")
            vm.consumeLastAction()
            assertNull(vm.uiState.value.lastAction)
        }
}