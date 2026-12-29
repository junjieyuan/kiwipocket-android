package pro.junjie.kiwipocket.ui.instances.network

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

/** [NetworkViewModel] 测试：IP 分类加载、各写操作透传与错误路径。 */
@OptIn(ExperimentalCoroutinesApi::class)
class NetworkViewModelTest {

    private class FakeVpsControlRepository(
        val serviceInfo: ServiceInfo = ServiceInfo(),
        val availablePrivateIps: List<String> = emptyList(),
        val serviceInfoError: KiwiVmException? = null,
        val availableIpsError: KiwiVmException? = null,
        val writeError: KiwiVmException? = null,
    ) : VpsControlRepository {
        var lastHostname: String? = null
        var lastPtrIp: String? = null
        var lastPtr: String? = null
        var deleteIpv6Subnet: String? = null
        var lastAssignIp: String? = null
        var assignCalls = 0
        var availableIpsCalls = 0
        var deletePrivateIpTarget: String? = null

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo {
            serviceInfoError?.let { throw it }
            return serviceInfo
        }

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

        override suspend fun fetchSuspensionDetails(instanceId: Long): SuspensionDetails = error("unused")

        override suspend fun fetchPolicyViolations(instanceId: Long): List<PolicyViolation> = error("unused")

        override suspend fun unsuspend(instanceId: Long, recordId: Long) = error("unused")

        override suspend fun resolvePolicyViolation(instanceId: Long, recordId: Long) = error("unused")

        override suspend fun fetchRateLimitStatus(instanceId: Long): RateLimitStatus = error("unused")

        override suspend fun setHostname(instanceId: Long, hostname: String) {
            lastHostname = hostname
            writeError?.let { throw it }
        }

        override suspend fun setPtr(instanceId: Long, ip: String, ptr: String) {
            lastPtrIp = ip
            lastPtr = ptr
            writeError?.let { throw it }
        }

        override suspend fun addIpv6(instanceId: Long): String {
            writeError?.let { throw it }
            return "2001:db8:9::/64"
        }

        override suspend fun deleteIpv6(instanceId: Long, subnet: String) {
            deleteIpv6Subnet = subnet
            writeError?.let { throw it }
        }

        override suspend fun fetchAvailablePrivateIps(instanceId: Long): List<String> {
            availableIpsCalls++
            availableIpsError?.let { throw it }
            return availablePrivateIps
        }

        override suspend fun assignPrivateIp(instanceId: Long, ip: String?): List<String> {
            lastAssignIp = ip
            assignCalls++
            writeError?.let { throw it }
            return listOf(ip ?: "10.0.0.9")
        }

        override suspend fun deletePrivateIp(instanceId: Long, ip: String) {
            deletePrivateIpTarget = ip
            writeError?.let { throw it }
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
        override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo = error("unused")

        override suspend fun startMigration(instanceId: Long, location: String): MigrationResult = error("unused")

        override suspend fun mountIso(instanceId: Long, iso: String) = error("unused")

        override suspend fun unmountIso(instanceId: Long) = error("unused")

        override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) = error("unused")

        override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult = error("unused")

        override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String = error("unused")

        override suspend fun shellScriptExec(instanceId: Long, script: String): String = error("unused")
    }

    private val sampleInfo =
        ServiceInfo(
            hostname = "demo-vps",
            ipAddresses = listOf("198.51.100.100", "2001:db8::/64"),
            privateIpAddresses = listOf("10.0.0.2"),
            ptrRecords = mapOf("198.51.100.100" to "demo.example.com"),
            maxIpv6Count = 2,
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
    fun `bind 后加载服务信息并按是否含冒号分类 IPv4 与 IPv6`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    serviceInfo = sampleInfo,
                    availablePrivateIps = listOf("10.0.0.3"),
                )
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertEquals("demo-vps", state.hostname)
            assertEquals(listOf("198.51.100.100"), state.ipv4Addresses)
            assertEquals(listOf("2001:db8::/64"), state.ipv6Subnets)
            assertEquals(listOf("10.0.0.2"), state.privateIpAddresses)
            assertEquals(listOf("10.0.0.3"), state.availablePrivateIps)
            assertEquals("demo.example.com", state.ptrRecords["198.51.100.100"])
            assertEquals(2L, state.maxIpv6Count)
        }

    @Test
    fun `服务信息失败时仍展示可分配私有 IP 并提示错误`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    availablePrivateIps = listOf("10.0.0.3"),
                    serviceInfoError = KiwiVmException(1, "info failed"),
                )
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertNull(state.hostname)
            assertEquals(listOf("10.0.0.3"), state.availablePrivateIps)
            assertEquals("info failed", state.errorMessage)
        }

    @Test
    fun `setHostname 去除首尾空白后透传并标记成功`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.setHostname("  new.example.com  ")
            assertEquals("new.example.com", repo.lastHostname)
            assertEquals(NetworkAction.SET_HOSTNAME, vm.uiState.value.lastAction)
        }

    @Test
    fun `空白主机名不发起请求`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.setHostname("   ")
            assertNull(repo.lastHostname)
        }

    @Test
    fun `setPtr 透传 ip 与 ptr`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.setPtr("198.51.100.100", "ptr.example.com")
            assertEquals("198.51.100.100", repo.lastPtrIp)
            assertEquals("ptr.example.com", repo.lastPtr)
            assertEquals(NetworkAction.SET_PTR, vm.uiState.value.lastAction)
        }

    @Test
    fun `deleteIpv6 透传子网`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.deleteIpv6("2001:db8::/64")
            assertEquals("2001:db8::/64", repo.deleteIpv6Subnet)
            assertEquals(NetworkAction.DELETE_IPV6, vm.uiState.value.lastAction)
        }

    @Test
    fun `assignPrivateIp 支持指定与随机两种模式`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.assignPrivateIp("10.0.0.3")
            assertEquals("10.0.0.3", repo.lastAssignIp)
            vm.assignPrivateIp(null)
            assertNull(repo.lastAssignIp)
            assertEquals(2, repo.assignCalls)
            assertEquals(NetworkAction.ASSIGN_PRIVATE_IP, vm.uiState.value.lastAction)
        }

    @Test
    fun `deletePrivateIp 透传 ip`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.deletePrivateIp("10.0.0.2")
            assertEquals("10.0.0.2", repo.deletePrivateIpTarget)
            assertEquals(NetworkAction.DELETE_PRIVATE_IP, vm.uiState.value.lastAction)
        }

    @Test
    fun `写操作失败时展示错误且不标记成功`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    serviceInfo = sampleInfo,
                    writeError = KiwiVmException(12, "Private network not available"),
                )
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.deletePrivateIp("10.0.0.2")
            val state = vm.uiState.value
            assertFalse(state.isWorking)
            assertNull(state.lastAction)
            assertTrue(state.errorMessage!!.contains("Private network not available"))
        }

    @Test
    fun `不支持私有网络时跳过可分配 IP 拉取且状态标记为不支持`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    serviceInfo = sampleInfo.copy(privateNetworkSupported = false),
                    availablePrivateIps = listOf("10.0.0.3"),
                )
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            val state = vm.uiState.value
            assertFalse(state.privateNetworkSupported)
            assertEquals(0, repo.availableIpsCalls)
            assertTrue(state.availablePrivateIps.isEmpty())
            assertNull(state.errorMessage)
        }

    @Test
    fun `服务信息失败时默认视为支持并仍拉取可分配 IP`() =
        runTest {
            val repo = FakeVpsControlRepository(availablePrivateIps = listOf("10.0.0.3"))
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            assertTrue(vm.uiState.value.privateNetworkSupported)
            assertEquals(1, repo.availableIpsCalls)
        }

    @Test
    fun `消费 lastAction 后提示被清除`() =
        runTest {
            val repo = FakeVpsControlRepository(serviceInfo = sampleInfo)
            val vm = NetworkViewModel(repo)
            vm.bind(1)
            vm.addIpv6()
            vm.consumeLastAction()
            assertNull(vm.uiState.value.lastAction)
        }
}