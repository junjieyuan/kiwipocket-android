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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.AvailableOsInfo
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.domain.model.ServiceInfo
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
        val powerError: KiwiVmException? = null,
    ) : VpsControlRepository {
        /** 每次 fetchServiceInfo 调用的 live 参数序列。 */
        val liveFlags = mutableListOf<Boolean>()
        val powerActions = mutableListOf<PowerAction>()

        override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo {
            liveFlags.add(live)
            loadError?.let { throw it }
            return serviceInfo
        }

        override suspend fun performPowerAction(instanceId: Long, action: PowerAction) {
            powerActions.add(action)
            powerError?.let { throw it }
        }

        override suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo = error("unused")

        override suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult = error("unused")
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
            // 默认走基础接口
            assertEquals(listOf(false), repo.liveFlags)
        }

    @Test
    fun `重复绑定同一实例不重复加载`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.bind(1)
            assertEquals(1, repo.liveFlags.size)
        }

    @Test
    fun `开启实时模式后按 live 参数刷新`() =
        runTest {
            val repo =
                FakeVpsControlRepository(
                    serviceInfo = ServiceInfo(status = InstanceStatus.RUNNING, loadAverage = "0.1 0.1 0.1"),
                )
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.setLiveMode(true)
            assertTrue(vm.uiState.value.isLiveMode)
            assertEquals(InstanceStatus.RUNNING, vm.uiState.value.serviceInfo?.status)
            assertEquals(listOf(false, true), repo.liveFlags)
        }

    @Test
    fun `切换到相同模式不触发刷新`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.setLiveMode(false)
            assertEquals(1, repo.liveFlags.size)
        }

    @Test
    fun `电源操作后按当前模式重新加载`() =
        runTest {
            val repo = FakeVpsControlRepository()
            val vm = InstanceDetailViewModel(FakeInstanceRepository(testInstance), repo)
            vm.bind(1)
            vm.performPowerAction(PowerAction.RESTART)
            assertEquals(listOf(PowerAction.RESTART), repo.powerActions)
            // bind + 操作后重载 = 2 次
            assertEquals(2, repo.liveFlags.size)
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