package pro.junjie.kiwipocket.ui.instances.detail

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.AvailableOsInfo
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.LoadAverage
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
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository

/** [InstanceDetailViewModel] 测试：加载、实时模式切换、电源操作与删除。 */
@OptIn(ExperimentalCoroutinesApi::class)
class InstanceDetailViewModelTest {

    private val testInstance = VpsInstance(id = 1, nickname = "Tokyo", veid = "1234567", createdAt = 0L)

    private class FakeInstanceRepository(
        private val instance: VpsInstance?,
    ) : InstanceRepository {
        override val instances = MutableStateFlow(listOfNotNull(instance))

        override suspend fun getInstance(id: Long): VpsInstance? = instance?.takeIf { it.id == id }

        override suspend fun addInstance(nickname: String, veid: String, apiKey: String): Long = error("unused")

        override suspend fun updateInstance(id: Long, nickname: String, veid: String, apiKey: String?) = error("unused")

        override suspend fun deleteInstance(id: Long) {
            deletedId = id
        }

        var deletedId: Long? = null
    }

    private class FakeVpsControlRepository(
        val serviceInfo: ServiceInfo = ServiceInfo(),
        val loadError: KiwiVmException? = null,
        /** 仅实时调用（live=true）失败，用于验证缓存兜底。 */
        val liveError: KiwiVmException? = null,
        val powerError: KiwiVmException? = null,
    ) : VpsControlRepository {
        /** 每次 fetchServiceInfo 调用的 live 参数序列。 */
        val liveFlags = mutableListOf<Boolean>()
        val powerActions = mutableListOf<PowerAction>()

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo {
            liveFlags.add(live)
            loadError?.let { throw it }
            if (live && liveError != null) throw liveError
            return serviceInfo
        }

        override suspend fun performPowerAction(instanceId: Long, action: PowerAction) {
            powerActions.add(action)
            powerError?.let { throw it }
        }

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
    fun `bind 加载实例与基础服务信息`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals(testInstance, state.instance)
            assertNull(state.errorMessage)
            // 先缓存后实时，后台自动查实时
            assertEquals(listOf(false, true), repo.liveFlags)
            assertNotNull(state.cachedInfo)
            assertNotNull(state.liveInfo)
        }

    @Test
    fun `重复绑定同一实例不重复加载`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.bind(1)
            // 一次 bind = 缓存 + 实时各一次
            assertEquals(2, repo.liveFlags.size)
        }

    @Test
    fun `实时数据到达后覆盖缓存字段`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    serviceInfo = ServiceInfo(status = InstanceStatus.RUNNING, loadAverage = LoadAverage(0.1f, 0.1f, 0.1f)),
                )
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            assertEquals(InstanceStatus.RUNNING, vm.uiState.value.serviceInfo?.status)
            assertEquals(LoadAverage(0.1f, 0.1f, 0.1f), vm.uiState.value.serviceInfo?.loadAverage)
        }

    @Test
    fun `实时失败时保留缓存数据并提示`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    serviceInfo = ServiceInfo(dataUsedBytes = 1024),
                    liveError = KiwiVmException(null, "实时查询超时"),
                )
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            val state = vm.uiState.value
            // 缓存数据仍在，实时失败仅提示不报错
            assertEquals(1024L, state.serviceInfo?.dataUsedBytes)
            assertNull(state.liveInfo)
            assertEquals("实时查询超时", state.liveError)
            assertNull(state.errorMessage)
            assertFalse(state.isLiveLoading)
        }

    @Test
    fun `mergeServiceInfo 实时状态 UNKNOWN 时回退缓存`() {
        val cached = ServiceInfo(status = InstanceStatus.STOPPED)
        val live = ServiceInfo(status = InstanceStatus.UNKNOWN)
        assertEquals(InstanceStatus.STOPPED, mergeServiceInfo(cached, live)?.status)
        assertEquals(cached, mergeServiceInfo(cached, null))
    }

    @Test
    fun `电源操作后按当前模式重新加载`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.performPowerAction(PowerAction.RESTART)
            assertEquals(listOf(PowerAction.RESTART), repo.powerActions)
            // bind（缓存+实时）+ 操作后重载（缓存+实时）= 4 次
            assertEquals(4, repo.liveFlags.size)
            assertFalse(vm.uiState.value.isActionInProgress)
            assertNull(vm.uiState.value.errorMessage)
        }

    @Test
    fun `电源操作失败时展示错误信息`() =
        runTest {
            val repo = FakeVpsControlRepository(powerError = KiwiVmException(300, "failed"))
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.performPowerAction(PowerAction.STOP)
            assertFalse(vm.uiState.value.isActionInProgress)
            assertEquals("failed", vm.uiState.value.errorMessage)
        }

    @Test
    fun `加载失败时展示错误并结束 loading`() =
        runTest {
            val repo = FakeVpsControlRepository(loadError = KiwiVmException(null, "网络请求失败，请检查连接"))
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("网络请求失败，请检查连接", state.errorMessage)
        }

    @Test
    fun `删除实例调用仓库并回调`() =
        runTest {
            val instanceRepo = FakeInstanceRepository(testInstance)
            val vm = InstanceDetailViewModel(instanceRepo, FakeVpsControlRepository())
            vm.bind(1)
            var done = false
            vm.deleteInstance { done = true }
            assertTrue(done)
            assertEquals(1L, instanceRepo.deletedId)
        }
}