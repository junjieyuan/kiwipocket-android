package pro.junjie.kiwipocket.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import pro.junjie.kiwipocket.data.local.db.InstanceEntity
import pro.junjie.kiwipocket.data.remote.api.KiwiVmApi
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.PowerAction
import java.io.IOException

/**
 * [DefaultVpsControlRepository] 单元测试。
 *
 * 使用轻量 fake（无 mock 框架依赖）覆盖：
 * - 实时 / 基础接口路由与凭证传递；
 * - 服务端 error 码、解析失败、IO 异常、凭证缺失等错误路径；
 * - 预留接口（forceStop / fetchAvailableOs / reinstallOs）的透传与映射。
 */
class DefaultVpsControlRepositoryTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private class FakeInstanceDao(private var entity: InstanceEntity?) : InstanceDao {
        override fun observeAll(): Flow<List<InstanceEntity>> = flowOf(listOfNotNull(entity))

        override suspend fun getById(id: Long): InstanceEntity? = entity?.takeIf { it.id == id }

        override suspend fun getByVeid(veid: String): InstanceEntity? = entity?.takeIf { it.veid == veid }

        override suspend fun insert(entity: InstanceEntity): Long = error("unused")

        override suspend fun update(entity: InstanceEntity) = error("unused")

        override suspend fun delete(entity: InstanceEntity) = error("unused")
    }

    private class FakeCipher(
        private val plaintext: String?,
    ) : CredentialCipher {
        override fun encrypt(plaintext: String): String = plaintext

        override fun decrypt(ciphertext: String): String =
            plaintext ?: throw IllegalStateException("decryption failed")
    }

    /** 记录调用参数并按预设返回响应体；响应为 null 时抛 IOException 模拟网络失败。 */
    private class FakeKiwiVmApi : KiwiVmApi {
        var lastVeid: String? = null
        var lastApiKey: String? = null
        var lastOs: String? = null
        var getServiceInfoCalls = 0
        var getLiveServiceInfoCalls = 0
        var startCalls = 0
        var stopCalls = 0
        var restartCalls = 0
        var killCalls = 0
        var getAvailableOSCalls = 0
        var reinstallOSCalls = 0

        var serviceInfoResponse: String? = "{}"
        var liveServiceInfoResponse: String? = "{}"
        var powerResponse: String? = """{"error":0}"""
        var availableOsResponse: String? = "{}"
        var reinstallResponse: String? = "{}"

        private fun record(veid: String, apiKey: String) {
            lastVeid = veid
            lastApiKey = apiKey
        }

        private fun respond(body: String?): ResponseBody {
            val text = body ?: throw IOException("network down")
            return text.toResponseBody()
        }

        override suspend fun getServiceInfo(veid: String, apiKey: String): ResponseBody {
            getServiceInfoCalls++
            record(veid, apiKey)
            return respond(serviceInfoResponse)
        }

        override suspend fun getLiveServiceInfo(veid: String, apiKey: String): ResponseBody {
            getLiveServiceInfoCalls++
            record(veid, apiKey)
            return respond(liveServiceInfoResponse)
        }

        override suspend fun start(veid: String, apiKey: String): ResponseBody {
            startCalls++
            record(veid, apiKey)
            return respond(powerResponse)
        }

        override suspend fun stop(veid: String, apiKey: String): ResponseBody {
            stopCalls++
            record(veid, apiKey)
            return respond(powerResponse)
        }

        override suspend fun restart(veid: String, apiKey: String): ResponseBody {
            restartCalls++
            record(veid, apiKey)
            return respond(powerResponse)
        }

        override suspend fun kill(veid: String, apiKey: String): ResponseBody {
            killCalls++
            record(veid, apiKey)
            return respond(powerResponse)
        }

        override suspend fun getAvailableOS(veid: String, apiKey: String): ResponseBody {
            getAvailableOSCalls++
            record(veid, apiKey)
            return respond(availableOsResponse)
        }

        override suspend fun reinstallOS(veid: String, apiKey: String, os: String): ResponseBody {
            reinstallOSCalls++
            lastOs = os
            record(veid, apiKey)
            return respond(reinstallResponse)
        }
    }

    private val testEntity =
        InstanceEntity(
            id = 1,
            nickname = "Test",
            veid = "1234567",
            encryptedApiKey = "encrypted-blob",
            createdAt = 0,
            updatedAt = 0,
        )

    private fun repository(
        dao: InstanceDao = FakeInstanceDao(testEntity),
        cipher: CredentialCipher = FakeCipher("private_testkey"),
        api: FakeKiwiVmApi = FakeKiwiVmApi(),
    ) = DefaultVpsControlRepository(dao, cipher, api, json)

    /** 在同步测试上下文中执行挂起调用；抛出异常时返回 (null, 异常)。 */
    private fun <T> runAndCatch(block: suspend () -> T): Pair<T?, Throwable?> =
        try {
            var result: T? = null
            runTest { result = block() }
            result to null
        } catch (e: Throwable) {
            null to e
        }

    private val basicServiceInfoJson =
        """
        {
          "error": 0,
          "vm_type": "kvm",
          "hostname": "demo.example.com",
          "plan_monthly_data": 100,
          "data_counter": 50,
          "ip_addresses": ["203.0.113.10"],
          "suspended": false
        }
        """.trimIndent()

    @Test
    fun `fetchServiceInfo 默认调用基础接口并正确映射`() =
        runTest {
            val api = FakeKiwiVmApi().apply { serviceInfoResponse = basicServiceInfoJson }
            val info = repository(api = api).fetchServiceInfo(instanceId = 1)
            assertEquals(1, api.getServiceInfoCalls)
            assertEquals(0, api.getLiveServiceInfoCalls)
            // 凭证正确解密后传递
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
            assertEquals("203.0.113.10", info.mainIp)
            assertEquals(50L, info.dataUsedBytes)
            assertEquals(InstanceStatus.UNKNOWN, info.status)
        }

    @Test
    fun `fetchServiceInfo live 模式调用实时接口并映射内存`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    // plan_ram = 4 MiB（字节），mem_available_kb = 1 MiB → 已用 3 MiB
                    liveServiceInfoResponse =
                        """{"error":0,"ve_status":"running","plan_ram":4194304,"mem_available_kb":1024}"""
                }
            val info = repository(api = api).fetchServiceInfo(instanceId = 1, live = true)
            assertEquals(0, api.getServiceInfoCalls)
            assertEquals(1, api.getLiveServiceInfoCalls)
            assertEquals(InstanceStatus.RUNNING, info.status)
            assertEquals(3_145_728L, info.memoryUsedBytes)
        }

    @Test
    fun `服务端返回非零 error 时抛出携带服务端信息的异常`() {
        val api =
            FakeKiwiVmApi().apply {
                serviceInfoResponse = """{"error":257,"message":"You must shutdown first"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).fetchServiceInfo(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertEquals(257, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("You must shutdown first"))
    }

    @Test
    fun `实例不存在时抛出异常且不发起请求`() {
        val api = FakeKiwiVmApi()
        val (_, e) = runAndCatch { repository(dao = FakeInstanceDao(null), api = api).fetchServiceInfo(instanceId = 99) }
        assertTrue(e is KiwiVmException)
        assertTrue(e!!.message!!.contains("实例不存在"))
        assertEquals(0, api.getServiceInfoCalls)
    }

    @Test
    fun `凭证解密失败时抛出异常且不发起请求`() {
        val api = FakeKiwiVmApi()
        val (_, e) = runAndCatch { repository(cipher = FakeCipher(null), api = api).fetchServiceInfo(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertTrue(e!!.message!!.contains("凭证解密失败"))
        assertEquals(0, api.getServiceInfoCalls)
    }

    @Test
    fun `网络异常转换为友好提示`() {
        val api = FakeKiwiVmApi().apply { serviceInfoResponse = null }
        val (_, e) = runAndCatch { repository(api = api).fetchServiceInfo(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertEquals("网络请求失败，请检查连接", e!!.message)
        assertTrue(e.cause is IOException)
    }

    @Test
    fun `响应非法 JSON 时抛出解析失败异常`() {
        val api = FakeKiwiVmApi().apply { serviceInfoResponse = "not-json{{" }
        val (_, e) = runAndCatch { repository(api = api).fetchServiceInfo(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertEquals("解析服务端响应失败", e!!.message)
    }

    @Test
    fun `performPowerAction 将各操作路由到对应接口`() =
        runTest {
            val api = FakeKiwiVmApi()
            val repo = repository(api = api)
            repo.performPowerAction(instanceId = 1, action = PowerAction.START)
            repo.performPowerAction(instanceId = 1, action = PowerAction.STOP)
            repo.performPowerAction(instanceId = 1, action = PowerAction.RESTART)
            repo.performPowerAction(instanceId = 1, action = PowerAction.KILL)
            assertEquals(1, api.startCalls)
            assertEquals(1, api.stopCalls)
            assertEquals(1, api.restartCalls)
            assertEquals(1, api.killCalls)
            // 凭证正确解密后传递
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
        }

    @Test
    fun `电源操作服务端报错时抛出异常`() {
        val api = FakeKiwiVmApi().apply { powerResponse = """{"error":300,"message":"Instance not running"}""" }
        val (_, e) = runAndCatch {
            repository(api = api).performPowerAction(instanceId = 1, action = PowerAction.KILL)
        }
        assertTrue(e is KiwiVmException)
        assertEquals(300, (e as KiwiVmException).errorCode)
    }

    @Test
    fun `fetchAvailableOs 正确映射 installed 与 templates`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    availableOsResponse =
                        """{"error":0,"installed":"almalinux-10-x86_64","templates":["debian-12","ubuntu-24.04"]}"""
                }
            val os = repository(api = api).fetchAvailableOs(instanceId = 1)
            assertEquals(1, api.getAvailableOSCalls)
            assertEquals("almalinux-10-x86_64", os.installed)
            assertEquals(listOf("debian-12", "ubuntu-24.04"), os.templates)
        }

    @Test
    fun `reinstallOs 透传 os 参数并映射结果`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    reinstallResponse =
                        """{"error":0,"rootPassword":"generated-pw","sshPort":22,"notificationEmail":"user@example.com"}"""
                }
            val result = repository(api = api).reinstallOs(instanceId = 1, os = "debian-12")
            assertEquals(1, api.reinstallOSCalls)
            assertEquals("debian-12", api.lastOs)
            assertEquals("generated-pw", result.rootPassword)
            assertEquals(22, result.sshPort)
            assertEquals("user@example.com", result.notificationEmail)
        }

    @Test
    fun `reinstallOs 服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                reinstallResponse = """{"error":1,"message":"Invalid OS template"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).reinstallOs(instanceId = 1, os = "no-such-os") }
        assertTrue(e is KiwiVmException)
        assertEquals(1, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("Invalid OS template"))
    }

}