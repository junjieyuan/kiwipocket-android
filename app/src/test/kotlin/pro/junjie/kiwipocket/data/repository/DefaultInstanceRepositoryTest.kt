package pro.junjie.kiwipocket.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import pro.junjie.kiwipocket.data.local.db.InstanceEntity
import pro.junjie.kiwipocket.domain.model.VpsInstance

/**
 * [DefaultInstanceRepository] 测试。
 *
 * 重点验证凭证处理语义：新增必加密、更新留空（null）保持原密文、
 * 领域模型绝不携带凭证。
 */
class DefaultInstanceRepositoryTest {

    private class FakeInstanceDao : InstanceDao {
        private val _items = MutableStateFlow(listOf<InstanceEntity>())
        val items: List<InstanceEntity> get() = _items.value
        private var nextId = 1L

        override fun observeAll(): MutableStateFlow<List<InstanceEntity>> = _items

        override suspend fun getById(id: Long): InstanceEntity? = _items.value.find { it.id == id }

        override suspend fun getByVeid(veid: String): InstanceEntity? = _items.value.find { it.veid == veid }

        override suspend fun insert(entity: InstanceEntity): Long {
            val withId = entity.copy(id = nextId++)
            _items.value = _items.value + withId
            return withId.id
        }

        override suspend fun update(entity: InstanceEntity) {
            _items.value = _items.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun delete(entity: InstanceEntity) {
            _items.value = _items.value.filterNot { it.id == entity.id }
        }
    }

    /** 记录加密调用的假实现：密文加前缀便于断言。 */
    private class RecordingCipher : CredentialCipher {
        var encryptCalls = 0

        override fun encrypt(plaintext: String): String {
            encryptCalls++
            return "enc($plaintext)"
        }

        override fun decrypt(ciphertext: String): String =
            ciphertext.removePrefix("enc(").removeSuffix(")")
    }

    private fun repository(dao: FakeInstanceDao = FakeInstanceDao(), cipher: CredentialCipher = RecordingCipher()) =
        DefaultInstanceRepository(dao, cipher)

    @Test
    fun `addInstance 加密凭证后落盘并返回新 id`() =
        runTest {
            val dao = FakeInstanceDao()
            val cipher = RecordingCipher()
            val id = repository(dao, cipher).addInstance("Tokyo", "1234567", "private_key")
            assertEquals(1L, id)
            assertEquals(1, cipher.encryptCalls)
            val stored = dao.getById(id)!!
            assertEquals("enc(private_key)", stored.encryptedApiKey)
            assertEquals("Tokyo", stored.nickname)
            assertEquals("1234567", stored.veid)
        }

    @Test
    fun `updateInstance 传 null 时保持原密文不变`() =
        runTest {
            val dao = FakeInstanceDao()
            val repo = repository(dao)
            val id = repo.addInstance("Tokyo", "1234567", "private_key")
            val cipher = RecordingCipher()
            // 用带记录的 cipher 重建仓库以观察加密调用
            val repo2 = DefaultInstanceRepository(dao, cipher)
            repo2.updateInstance(id, "New Name", "7654321", null)
            val stored = dao.getById(id)!!
            assertEquals("New Name", stored.nickname)
            assertEquals("7654321", stored.veid)
            assertEquals("enc(private_key)", stored.encryptedApiKey)
            assertEquals(0, cipher.encryptCalls)
        }

    @Test
    fun `updateInstance 传新 Key 时重新加密`() =
        runTest {
            val dao = FakeInstanceDao()
            val repo = repository(dao)
            val id = repo.addInstance("Tokyo", "1234567", "old_key")
            repo.updateInstance(id, "Tokyo", "1234567", "new_key")
            assertEquals("enc(new_key)", dao.getById(id)!!.encryptedApiKey)
        }

    @Test
    fun `updateInstance 实例不存在时静默不处理`() =
        runTest {
            val dao = FakeInstanceDao()
            repository(dao).updateInstance(99, "x", "1", "k")
            assertEquals(0, dao.items.size)
        }

    @Test
    fun `deleteInstance 删除对应实体`() =
        runTest {
            val dao = FakeInstanceDao()
            val repo = repository(dao)
            val id = repo.addInstance("Tokyo", "1234567", "k")
            repo.deleteInstance(id)
            assertEquals(0, dao.items.size)
            assertNull(dao.getById(id))
        }

    @Test
    fun `领域模型不包含任何凭证字段`() =
        runTest {
            val dao = FakeInstanceDao()
            val repo = repository(dao)
            repo.addInstance("Tokyo", "1234567", "private_key")
            val instance: VpsInstance = repo.getInstance(1)!!
            // VpsInstance 仅有 id / nickname / veid / createdAt，凭证不可达
            assertEquals(1L, instance.id)
            assertEquals("Tokyo", instance.nickname)
            assertEquals("1234567", instance.veid)
        }

    @Test
    fun `instances 流随增删实时更新且不含凭证`() =
        runTest {
            val repo = repository()
            repo.addInstance("A", "1", "secret-a")
            repo.addInstance("B", "2", "secret-b")
            val afterAdd = repo.instances.first()
            assertEquals(listOf("A", "B"), afterAdd.map { it.nickname })
            repo.deleteInstance(afterAdd.first { it.nickname == "A" }.id)
            val afterDelete = repo.instances.first()
            assertEquals(listOf("B"), afterDelete.map { it.nickname })
        }
}