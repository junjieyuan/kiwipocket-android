package pro.junjie.kiwipocket.ui.instances.add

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
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository

/**
 * [AddInstanceViewModel] 新增 / 编辑模式测试。
 *
 * 重点验证编辑模式的安全语义：不预填 API Key，留空保存时传 null（保持原凭证）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AddInstanceViewModelTest {

    private class FakeInstanceRepository(
        private val items: List<VpsInstance>,
    ) : InstanceRepository {
        override val instances = MutableStateFlow(items)

        var addedArgs: Triple<String, String, String>? = null
        var updateCalled = false
        var updatedId: Long? = null
        var updatedNickname: String? = null
        var updatedVeid: String? = null
        var updatedApiKey: String? = null
        var deleteCalled = false

        override suspend fun getInstance(id: Long): VpsInstance? = items.find { it.id == id }

        override suspend fun addInstance(nickname: String, veid: String, apiKey: String): Long {
            addedArgs = Triple(nickname, veid, apiKey)
            return items.size + 1L
        }

        override suspend fun updateInstance(id: Long, nickname: String, veid: String, apiKey: String?) {
            updateCalled = true
            updatedId = id
            updatedNickname = nickname
            updatedVeid = veid
            updatedApiKey = apiKey
        }

        override suspend fun deleteInstance(id: Long) {
            deleteCalled = true
        }
    }

    private val existing =
        VpsInstance(id = 7, nickname = "LA VPS", veid = "7654321", createdAt = 0L)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `bindForEdit 预填昵称与 VEID 且不预填 API Key`() =
        runTest {
            val vm = AddInstanceViewModel(FakeInstanceRepository(listOf(existing)))
            vm.bindForEdit(7)
            val state = vm.uiState.value
            assertEquals("LA VPS", state.nickname)
            assertEquals("7654321", state.veid)
            assertTrue(state.isEditMode)
            // 安全要求：明文凭证不得进入 UI 状态
            assertEquals("", state.apiKey)
        }

    @Test
    fun `编辑模式下 API Key 留空也可保存`() =
        runTest {
            val vm = AddInstanceViewModel(FakeInstanceRepository(listOf(existing)))
            vm.bindForEdit(7)
            assertTrue(vm.uiState.value.canSave)
        }

    @Test
    fun `新增模式下 API Key 留空不可保存`() {
        val state = AddInstanceUiState(nickname = "x", veid = "123")
        assertFalse(state.canSave)
    }

    @Test
    fun `编辑保存且 Key 留空时 updateInstance 收到 null`() =
        runTest {
            val repo = FakeInstanceRepository(listOf(existing))
            val vm = AddInstanceViewModel(repo)
            vm.bindForEdit(7)
            vm.onNicknameChange("  New Name  ")
            var done = false
            vm.save { done = true }
            assertTrue(done)
            assertTrue(repo.updateCalled)
            assertEquals(7L, repo.updatedId)
            assertEquals("New Name", repo.updatedNickname)
            assertEquals("7654321", repo.updatedVeid)
            // null = 保持原凭证不变
            assertNull(repo.updatedApiKey)
        }

    @Test
    fun `编辑保存且填入新 Key 时透传新 Key`() =
        runTest {
            val repo = FakeInstanceRepository(listOf(existing))
            val vm = AddInstanceViewModel(repo)
            vm.bindForEdit(7)
            vm.onApiKeyChange("private_newkey")
            vm.save {}
            assertEquals("private_newkey", repo.updatedApiKey)
        }

    @Test
    fun `新增模式保存调用 addInstance`() =
        runTest {
            val repo = FakeInstanceRepository(emptyList())
            val vm = AddInstanceViewModel(repo)
            vm.onNicknameChange("Tokyo")
            vm.onVeidChange("1234567")
            vm.onApiKeyChange("private_key")
            vm.save {}
            assertEquals(Triple("Tokyo", "1234567", "private_key"), repo.addedArgs)
            assertFalse(repo.updateCalled)
        }

    @Test
    fun `重复绑定同一实例不会重置已输入内容`() =
        runTest {
            val vm = AddInstanceViewModel(FakeInstanceRepository(listOf(existing)))
            vm.bindForEdit(7)
            vm.onNicknameChange("Edited")
            vm.bindForEdit(7)
            assertEquals("Edited", vm.uiState.value.nickname)
        }
}