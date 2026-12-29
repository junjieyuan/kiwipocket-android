package pro.junjie.kiwipocket.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import pro.junjie.kiwipocket.data.local.db.InstanceEntity
import pro.junjie.kiwipocket.data.remote.api.KiwiVmApi
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.NotificationPreference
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
        var lastSshKeys: String? = null
        var lastRecordId: Long? = null
        var lastHostname: String? = null
        var lastPtrIp: String? = null
        var lastPtr: String? = null
        var lastPrivateIp: String? = null
        var lastAssignIp: String? = null
        var getServiceInfoCalls = 0
        var getLiveServiceInfoCalls = 0
        var startCalls = 0
        var stopCalls = 0
        var restartCalls = 0
        var killCalls = 0
        var getAvailableOSCalls = 0
        var reinstallOSCalls = 0
        var getSshKeysCalls = 0
        var updateSshKeysCalls = 0
        var resetRootPasswordCalls = 0
        var getRawUsageStatsCalls = 0
        var getAuditLogCalls = 0
        var getSuspensionDetailsCalls = 0
        var getPolicyViolationsCalls = 0
        var unsuspendCalls = 0
        var resolvePolicyViolationCalls = 0
        var getRateLimitStatusCalls = 0
        var setHostnameCalls = 0
        var setPTRCalls = 0
        var ipv6AddCalls = 0
        var ipv6DeleteCalls = 0
        var privateIpGetAvailableIpsCalls = 0
        var privateIpAssignCalls = 0
        var privateIpDeleteCalls = 0
        var snapshotCreateCalls = 0
        var snapshotListCalls = 0
        var snapshotDeleteCalls = 0
        var snapshotRestoreCalls = 0
        var snapshotToggleStickyCalls = 0
        var snapshotExportCalls = 0
        var snapshotImportCalls = 0
        var backupListCalls = 0
        var backupCopyToSnapshotCalls = 0
        var lastSnapshotName: String? = null
        var lastDescription: String? = null
        var lastSticky: Int? = null
        var lastSourceVeid: String? = null
        var lastSourceToken: String? = null
        var lastBackupToken: String? = null
        var getNotificationPreferencesCalls = 0
        var setNotificationPreferencesCalls = 0
        var lastJsonPreferences: String? = null
        var migrateGetLocationsCalls = 0
        var migrateStartCalls = 0
        var lastMigrationLocation: String? = null
        var cloneFromExternalServerCalls = 0
        var lastCloneIp: String? = null
        var lastCloneSshPort: Int? = null
        var lastCloneRootPassword: String? = null
        var isoMountCalls = 0
        var isoUnmountCalls = 0
        var lastIso: String? = null
        var basicShellExecCalls = 0
        var lastShellCommand: String? = null
        var basicShellCdCalls = 0
        var lastCdCurrentDir: String? = null
        var lastCdNewDir: String? = null
        var shellScriptExecCalls = 0
        var lastScript: String? = null

        var serviceInfoResponse: String? = "{}"
        var liveServiceInfoResponse: String? = "{}"
        var powerResponse: String? = """{"error":0}"""
        var availableOsResponse: String? = "{}"
        var reinstallResponse: String? = "{}"
        var sshKeysResponse: String? = "{}"
        var updateSshKeysResponse: String? = """{"error":0}"""
        var resetRootPasswordResponse: String? = "{}"
        var rawUsageStatsResponse: String? = "{}"
        var auditLogResponse: String? = "{}"
        var suspensionDetailsResponse: String? = "{}"
        var policyViolationsResponse: String? = "{}"
        var rateLimitStatusResponse: String? = "{}"
        var abuseActionResponse: String? = """{"error":0}"""
        var networkActionResponse: String? = """{"error":0}"""
        var ipv6AddResponse: String? = "{}"
        var privateIpAvailableResponse: String? = "{}"
        var privateIpAssignResponse: String? = "{}"
        var snapshotCreateResponse: String? = """{"error":0}"""
        var snapshotListResponse: String? = "{}"
        var snapshotActionResponse: String? = """{"error":0}"""
        var snapshotExportResponse: String? = "{}"
        var backupListResponse: String? = "{}"
        var notificationPreferencesResponse: String? = "{}"
        var setNotificationPreferencesResponse: String? = """{"error":0}"""
        var migrationLocationsResponse: String? = "{}"
        var migrateStartResponse: String? = """{"error":0}"""
        var cloneResponse: String? = """{"error":0}"""
        var shellExecResponse: String? = """{"error":0,"message":"ok"}"""
        var shellCdResponse: String? = """{"error":0,"pwd":"/root"}"""
        var shellScriptResponse: String? = """{"error":0,"log":"shell-script.log"}"""
        var actionResponse: String? = """{"error":0}"""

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

        override suspend fun resetRootPassword(veid: String, apiKey: String): ResponseBody {
            resetRootPasswordCalls++
            record(veid, apiKey)
            return respond(resetRootPasswordResponse)
        }

        override suspend fun getSshKeys(veid: String, apiKey: String): ResponseBody {
            getSshKeysCalls++
            record(veid, apiKey)
            return respond(sshKeysResponse)
        }

        override suspend fun updateSshKeys(veid: String, apiKey: String, sshKeys: String): ResponseBody {
            updateSshKeysCalls++
            lastSshKeys = sshKeys
            record(veid, apiKey)
            return respond(updateSshKeysResponse)
        }

        override suspend fun getRawUsageStats(veid: String, apiKey: String): ResponseBody {
            getRawUsageStatsCalls++
            record(veid, apiKey)
            return respond(rawUsageStatsResponse)
        }

        override suspend fun getAuditLog(veid: String, apiKey: String): ResponseBody {
            getAuditLogCalls++
            record(veid, apiKey)
            return respond(auditLogResponse)
        }

        override suspend fun getSuspensionDetails(veid: String, apiKey: String): ResponseBody {
            getSuspensionDetailsCalls++
            record(veid, apiKey)
            return respond(suspensionDetailsResponse)
        }

        override suspend fun getPolicyViolations(veid: String, apiKey: String): ResponseBody {
            getPolicyViolationsCalls++
            record(veid, apiKey)
            return respond(policyViolationsResponse)
        }

        override suspend fun unsuspend(veid: String, apiKey: String, recordId: Long): ResponseBody {
            unsuspendCalls++
            lastRecordId = recordId
            record(veid, apiKey)
            return respond(abuseActionResponse)
        }

        override suspend fun resolvePolicyViolation(veid: String, apiKey: String, recordId: Long): ResponseBody {
            resolvePolicyViolationCalls++
            lastRecordId = recordId
            record(veid, apiKey)
            return respond(abuseActionResponse)
        }

        override suspend fun getRateLimitStatus(veid: String, apiKey: String): ResponseBody {
            getRateLimitStatusCalls++
            record(veid, apiKey)
            return respond(rateLimitStatusResponse)
        }

        override suspend fun setHostname(veid: String, apiKey: String, newHostname: String): ResponseBody {
            setHostnameCalls++
            lastHostname = newHostname
            record(veid, apiKey)
            return respond(networkActionResponse)
        }

        override suspend fun setPTR(veid: String, apiKey: String, ip: String, ptr: String): ResponseBody {
            setPTRCalls++
            lastPtrIp = ip
            lastPtr = ptr
            record(veid, apiKey)
            return respond(networkActionResponse)
        }

        override suspend fun ipv6Add(veid: String, apiKey: String): ResponseBody {
            ipv6AddCalls++
            record(veid, apiKey)
            return respond(ipv6AddResponse)
        }

        override suspend fun ipv6Delete(veid: String, apiKey: String, ip: String): ResponseBody {
            ipv6DeleteCalls++
            lastPrivateIp = ip
            record(veid, apiKey)
            return respond(networkActionResponse)
        }

        override suspend fun privateIpGetAvailableIps(veid: String, apiKey: String): ResponseBody {
            privateIpGetAvailableIpsCalls++
            record(veid, apiKey)
            return respond(privateIpAvailableResponse)
        }

        override suspend fun privateIpAssign(veid: String, apiKey: String, ip: String?): ResponseBody {
            privateIpAssignCalls++
            lastAssignIp = ip
            record(veid, apiKey)
            return respond(privateIpAssignResponse)
        }

        override suspend fun privateIpDelete(veid: String, apiKey: String, ip: String): ResponseBody {
            privateIpDeleteCalls++
            lastPrivateIp = ip
            record(veid, apiKey)
            return respond(networkActionResponse)
        }

        override suspend fun snapshotCreate(veid: String, apiKey: String, description: String?): ResponseBody {
            snapshotCreateCalls++
            lastDescription = description
            record(veid, apiKey)
            return respond(snapshotCreateResponse)
        }

        override suspend fun snapshotList(veid: String, apiKey: String): ResponseBody {
            snapshotListCalls++
            record(veid, apiKey)
            return respond(snapshotListResponse)
        }

        override suspend fun snapshotDelete(veid: String, apiKey: String, snapshot: String): ResponseBody {
            snapshotDeleteCalls++
            lastSnapshotName = snapshot
            record(veid, apiKey)
            return respond(snapshotActionResponse)
        }

        override suspend fun snapshotRestore(veid: String, apiKey: String, snapshot: String): ResponseBody {
            snapshotRestoreCalls++
            lastSnapshotName = snapshot
            record(veid, apiKey)
            return respond(snapshotActionResponse)
        }

        override suspend fun snapshotToggleSticky(
            veid: String,
            apiKey: String,
            snapshot: String,
            sticky: Int,
        ): ResponseBody {
            snapshotToggleStickyCalls++
            lastSnapshotName = snapshot
            lastSticky = sticky
            record(veid, apiKey)
            return respond(snapshotActionResponse)
        }

        override suspend fun snapshotExport(veid: String, apiKey: String, snapshot: String): ResponseBody {
            snapshotExportCalls++
            lastSnapshotName = snapshot
            record(veid, apiKey)
            return respond(snapshotExportResponse)
        }

        override suspend fun snapshotImport(
            veid: String,
            apiKey: String,
            sourceVeid: String,
            sourceToken: String,
        ): ResponseBody {
            snapshotImportCalls++
            lastSourceVeid = sourceVeid
            lastSourceToken = sourceToken
            record(veid, apiKey)
            return respond(snapshotActionResponse)
        }

        override suspend fun backupList(veid: String, apiKey: String): ResponseBody {
            backupListCalls++
            record(veid, apiKey)
            return respond(backupListResponse)
        }

        override suspend fun backupCopyToSnapshot(veid: String, apiKey: String, backupToken: String): ResponseBody {
            backupCopyToSnapshotCalls++
            lastBackupToken = backupToken
            record(veid, apiKey)
            return respond(snapshotActionResponse)
        }

        override suspend fun getNotificationPreferences(veid: String, apiKey: String): ResponseBody {
            getNotificationPreferencesCalls++
            record(veid, apiKey)
            return respond(notificationPreferencesResponse)
        }

        override suspend fun setNotificationPreferences(
            veid: String,
            apiKey: String,
            jsonPreferences: String,
        ): ResponseBody {
            setNotificationPreferencesCalls++
            lastJsonPreferences = jsonPreferences
            record(veid, apiKey)
            return respond(setNotificationPreferencesResponse)
        }

        override suspend fun migrateGetLocations(veid: String, apiKey: String): ResponseBody {
            migrateGetLocationsCalls++
            record(veid, apiKey)
            return respond(migrationLocationsResponse)
        }

        override suspend fun migrateStart(veid: String, apiKey: String, location: String): ResponseBody {
            migrateStartCalls++
            lastMigrationLocation = location
            record(veid, apiKey)
            return respond(migrateStartResponse)
        }

        override suspend fun cloneFromExternalServer(
            veid: String,
            apiKey: String,
            externalServerIp: String,
            externalServerSshPort: Int,
            externalServerRootPassword: String,
        ): ResponseBody {
            cloneFromExternalServerCalls++
            lastCloneIp = externalServerIp
            lastCloneSshPort = externalServerSshPort
            lastCloneRootPassword = externalServerRootPassword
            record(veid, apiKey)
            return respond(cloneResponse)
        }

        override suspend fun isoMount(veid: String, apiKey: String, iso: String): ResponseBody {
            isoMountCalls++
            lastIso = iso
            record(veid, apiKey)
            return respond(actionResponse)
        }

        override suspend fun isoUnmount(veid: String, apiKey: String): ResponseBody {
            isoUnmountCalls++
            record(veid, apiKey)
            return respond(actionResponse)
        }

        override suspend fun basicShellExec(
            veid: String,
            apiKey: String,
            command: String,
        ): ResponseBody {
            basicShellExecCalls++
            lastShellCommand = command
            record(veid, apiKey)
            return respond(shellExecResponse)
        }

        override suspend fun basicShellCd(
            veid: String,
            apiKey: String,
            currentDir: String,
            newDir: String,
        ): ResponseBody {
            basicShellCdCalls++
            lastCdCurrentDir = currentDir
            lastCdNewDir = newDir
            record(veid, apiKey)
            return respond(shellCdResponse)
        }

        override suspend fun shellScriptExec(
            veid: String,
            apiKey: String,
            script: String,
        ): ResponseBody {
            shellScriptExecCalls++
            lastScript = script
            record(veid, apiKey)
            return respond(shellScriptResponse)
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
        // 错误信息附带响应体片段，便于定位服务端字段漂移
        assertTrue(e!!.message!!.startsWith("解析服务端响应失败"))
        assertTrue(e.message!!.contains("not-json{{"))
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

    @Test
    fun `fetchSshKeys 正确映射三级密钥与缩短版本`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    sshKeysResponse =
                        """
                        {
                          "error": 0,
                          "ssh_keys_veid": "veid-key",
                          "ssh_keys_user": "user-key",
                          "ssh_keys_preferred": "vm-key",
                          "shortened_ssh_keys_veid": "veid-key-short",
                          "shortened_ssh_keys_user": "user-key-short",
                          "shortened_ssh_keys_preferred": "vm-key-short"
                        }
                        """.trimIndent()
                }
            val info = repository(api = api).fetchSshKeys(instanceId = 1)
            assertEquals(1, api.getSshKeysCalls)
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
            assertEquals("veid-key", info.veidKeys)
            assertEquals("user-key", info.userKeys)
            assertEquals("vm-key", info.preferredKeys)
            assertEquals("veid-key-short", info.shortenedVeidKeys)
            assertEquals("user-key-short", info.shortenedUserKeys)
            assertEquals("vm-key-short", info.shortenedPreferredKeys)
        }

    @Test
    fun `updateSshKeys 透传密钥参数并校验凭证`() =
        runTest {
            val api = FakeKiwiVmApi()
            repository(api = api).updateSshKeys(instanceId = 1, sshKeys = "ssh-rsa AAAA... new")
            assertEquals(1, api.updateSshKeysCalls)
            assertEquals("ssh-rsa AAAA... new", api.lastSshKeys)
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
        }

    @Test
    fun `updateSshKeys 服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                updateSshKeysResponse = """{"error":5,"message":"Invalid key format"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).updateSshKeys(instanceId = 1, sshKeys = "garbage") }
        assertTrue(e is KiwiVmException)
        assertEquals(5, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("Invalid key format"))
    }

    @Test
    fun `resetRootPassword 返回新密码并校验凭证`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    resetRootPasswordResponse = """{"error":0,"password":"fresh-password"}"""
                }
            val password = repository(api = api).resetRootPassword(instanceId = 1)
            assertEquals(1, api.resetRootPasswordCalls)
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
            assertEquals("fresh-password", password)
        }

    @Test
    fun `resetRootPassword 未返回密码时抛出异常`() {
        val api = FakeKiwiVmApi().apply { resetRootPasswordResponse = """{"error":0}""" }
        val (_, e) = runAndCatch { repository(api = api).resetRootPassword(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertTrue(e!!.message!!.contains("服务端未返回新密码"))
    }

    @Test
    fun `fetchRawUsageStats 映射采样点并按时间升序排序`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    rawUsageStatsResponse =
                        """
                        {
                          "error": 0,
                          "vm_type": "kvm",
                          "data": [
                            {"timestamp": 200, "cpu_usage": 10, "network_in_bytes": 2, "network_out_bytes": 3,
                             "disk_read_bytes": 4, "disk_write_bytes": 5},
                            {"timestamp": 100, "cpu_usage": 5, "network_in_bytes": 1, "network_out_bytes": 1,
                             "disk_read_bytes": 1, "disk_write_bytes": 1},
                            {"cpu_usage": 99}
                          ]
                        }
                        """.trimIndent()
                }
            val points = repository(api = api).fetchRawUsageStats(instanceId = 1)
            assertEquals(1, api.getRawUsageStatsCalls)
            assertEquals("1234567", api.lastVeid)
            // 无时间戳的残缺采样点被过滤，且按时间升序
            assertEquals(2, points.size)
            assertEquals(100L, points[0].timestampEpochSeconds)
            assertEquals(200L, points[1].timestampEpochSeconds)
            assertEquals(2L, points[1].networkInBytes)
            assertEquals(3L, points[1].networkOutBytes)
            assertEquals(10L, points[1].cpuUsagePercent)
        }

    @Test
    fun `fetchAuditLog 解析 log 键并归一 details 描述`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    auditLogResponse =
                        """
                        {
                          "error": 0,
                          "log": [
                            {"timestamp": 200, "type": "power", "ip": "1.2.3.4", "details": "restarted"},
                            {"timestamp": 100, "type": "reinstall", "description": "os changed"}
                          ]
                        }
                        """.trimIndent()
                }
            val entries = repository(api = api).fetchAuditLog(instanceId = 1)
            assertEquals(1, api.getAuditLogCalls)
            assertEquals(2, entries.size)
            assertEquals("restarted", entries[0].description)
            assertEquals("1.2.3.4", entries[0].ip)
            // description 字段作为 details 的兼容回退
            assertEquals("os changed", entries[1].description)
        }

    @Test
    fun `fetchAuditLog 解析线上 log_entries 形态并归一 requestor_ipv4 与 summary`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    auditLogResponse =
                        """
                        {
                          "error": 0,
                          "log_entries": [
                            {"timestamp": 1798542130, "requestor_ipv4": 3405803786, "type": 33, "summary": "Control panel: successful login"},
                            {"timestamp": 1798542000, "requestor_ipv4": 0, "type": 2, "summary": "System action"}
                          ]
                        }
                        """.trimIndent()
                }
            val entries = repository(api = api).fetchAuditLog(instanceId = 1)
            assertEquals(2, entries.size)
            // type 数字码归一为字符串；requestor_ipv4 整数转点分十进制
            assertEquals("33", entries[0].type)
            assertEquals("203.0.113.10", entries[0].ip)
            assertEquals("Control panel: successful login", entries[0].description)
            // requestor_ipv4=0（系统操作）归一为 null
            assertEquals(null, entries[1].ip)
        }

    @Test
    fun `fetchAuditLog 兼容 audit_log 键`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    auditLogResponse =
                        """{"error":0,"audit_log":[{"timestamp":100,"type":"power","details":"started"}]}"""
                }
            val entries = repository(api = api).fetchAuditLog(instanceId = 1)
            assertEquals(1, entries.size)
            assertEquals("started", entries[0].description)
        }

    @Test
    fun `统计接口服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                rawUsageStatsResponse = """{"error":404,"message":"Not found"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).fetchRawUsageStats(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertEquals(404, (e as KiwiVmException).errorCode)
    }

    @Test
    fun `fetchSuspensionDetails 映射记录、is_soft 与 evidence 映射`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    suspensionDetailsResponse =
                        """
                        {
                          "error": 0,
                          "suspension_count": 2,
                          "total_abuse_points": 30,
                          "max_abuse_points": 50,
                          "suspensions": [
                            {"record_id": 101, "flag": "spam", "is_soft": 1, "evidence_record_id": 201, "abuse_points": 10},
                            {"record_id": 102, "flag": "ddos", "is_soft": 0, "abuse_points": 20},
                            {"flag": "copyright", "is_soft": 1}
                          ],
                          "evidence": {"201": "complaint text", "not-a-number": "dropped"}
                        }
                        """.trimIndent()
                }
            val details = repository(api = api).fetchSuspensionDetails(instanceId = 1)
            assertEquals(1, api.getSuspensionDetailsCalls)
            assertEquals(2, details.suspensionCount)
            assertEquals(30L, details.totalAbusePoints)
            assertEquals(50L, details.maxAbusePoints)
            // 无 record_id 的记录被过滤
            assertEquals(2, details.suspensions.size)
            assertTrue(details.suspensions[0].isSoft)
            assertFalse(details.suspensions[1].isSoft)
            assertEquals(201L, details.suspensions[0].evidenceRecordId)
            assertEquals("complaint text", details.evidence[201L])
            // 非数字键的 evidence 条目被丢弃
            assertEquals(1, details.evidence.size)
        }

    @Test
    fun `fetchPolicyViolations 映射违规记录并过滤无 record_id 项`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    policyViolationsResponse =
                        """
                        {
                          "error": 0,
                          "total_abuse_points": 20,
                          "max_abuse_points": 50,
                          "policy_violations": [
                            {"record_id": 301, "timestamp": 100, "suspend_at": 200, "flag": "phishing",
                             "is_soft": 1, "abuse_points": 20, "evidence_data": "details"},
                            {"flag": "spam", "is_soft": 1}
                          ]
                        }
                        """.trimIndent()
                }
            val violations = repository(api = api).fetchPolicyViolations(instanceId = 1)
            assertEquals(1, api.getPolicyViolationsCalls)
            assertEquals(1, violations.size)
            assertEquals(301L, violations[0].recordId)
            assertTrue(violations[0].isSoft)
            assertEquals(200L, violations[0].suspendAtEpochSeconds)
            assertEquals("details", violations[0].evidenceData)
        }

    @Test
    fun `unsuspend 与 resolvePolicyViolation 透传 record_id 并校验凭证`() =
        runTest {
            val api = FakeKiwiVmApi()
            val repo = repository(api = api)
            repo.unsuspend(instanceId = 1, recordId = 101)
            assertEquals(1, api.unsuspendCalls)
            assertEquals(101L, api.lastRecordId)
            repo.resolvePolicyViolation(instanceId = 1, recordId = 301)
            assertEquals(1, api.resolvePolicyViolationCalls)
            assertEquals(301L, api.lastRecordId)
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
        }

    @Test
    fun `unsuspend 服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                abuseActionResponse = """{"error":7,"message":"Record not soft-suspendable"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).unsuspend(instanceId = 1, recordId = 101) }
        assertTrue(e is KiwiVmException)
        assertEquals(7, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("Record not soft-suspendable"))
    }

    @Test
    fun `setHostname 与 setPTR 透传参数并校验凭证`() =
        runTest {
            val api = FakeKiwiVmApi()
            val repo = repository(api = api)
            repo.setHostname(instanceId = 1, hostname = "new.example.com")
            assertEquals(1, api.setHostnameCalls)
            assertEquals("new.example.com", api.lastHostname)
            repo.setPtr(instanceId = 1, ip = "203.0.113.10", ptr = "ptr.example.com")
            assertEquals(1, api.setPTRCalls)
            assertEquals("203.0.113.10", api.lastPtrIp)
            assertEquals("ptr.example.com", api.lastPtr)
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
        }

    @Test
    fun `addIpv6 返回新分配的子网`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    ipv6AddResponse = """{"error":0,"assigned_subnet":"2001:db8:1::/64"}"""
                }
            val subnet = repository(api = api).addIpv6(instanceId = 1)
            assertEquals(1, api.ipv6AddCalls)
            assertEquals("2001:db8:1::/64", subnet)
        }

    @Test
    fun `addIpv6 未返回子网时抛出异常`() {
        val api = FakeKiwiVmApi().apply { ipv6AddResponse = """{"error":0}""" }
        val (_, e) = runAndCatch { repository(api = api).addIpv6(instanceId = 1) }
        assertTrue(e is KiwiVmException)
        assertTrue(e!!.message!!.contains("服务端未返回新分配的 IPv6 子网"))
    }

    @Test
    fun `deleteIpv6 与 privateIp 系列透传 ip 参数`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    privateIpAvailableResponse = """{"error":0,"available_ips":["10.0.0.3","10.0.0.4"]}"""
                    privateIpAssignResponse = """{"error":0,"assigned_ips":["10.0.0.3"]}"""
                }
            val repo = repository(api = api)
            repo.deleteIpv6(instanceId = 1, subnet = "2001:db8::/64")
            assertEquals(1, api.ipv6DeleteCalls)
            assertEquals("2001:db8::/64", api.lastPrivateIp)
            assertEquals(listOf("10.0.0.3", "10.0.0.4"), repo.fetchAvailablePrivateIps(instanceId = 1))
            assertEquals(1, api.privateIpGetAvailableIpsCalls)
            assertEquals(listOf("10.0.0.3"), repo.assignPrivateIp(instanceId = 1, ip = "10.0.0.3"))
            assertEquals(1, api.privateIpAssignCalls)
            assertEquals("10.0.0.3", api.lastAssignIp)
            // ip 为 null 时透传 null（服务端随机分配）
            repo.assignPrivateIp(instanceId = 1, ip = null)
            assertNull(api.lastAssignIp)
            repo.deletePrivateIp(instanceId = 1, ip = "10.0.0.3")
            assertEquals(1, api.privateIpDeleteCalls)
            assertEquals("10.0.0.3", api.lastPrivateIp)
        }

    @Test
    fun `网络写操作服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                networkActionResponse = """{"error":12,"message":"Private network not available"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).deletePrivateIp(instanceId = 1, ip = "10.0.0.3") }
        assertTrue(e is KiwiVmException)
        assertEquals(12, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("Private network not available"))
    }

    @Test
    fun `fetchSnapshots 映射字段并过滤无 fileName 的条目`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    // 线上实测形态（2026-12-28）：sticky 布尔、purgesIn 秒、
                    // description base64、size 字符串、含 uncompressed
                    snapshotListResponse =
                        """
                        {
                          "error": 0,
                          "snapshots": [
                            {"fileName": "snap-1.tar.gz", "os": "debian-12", "description": "6YeN6KOF5YmN5aSH5Lu9",
                             "size": "3221225472", "uncompressed": 21474836480, "sticky": false, "purgesIn": 604800,
                             "downloadLinkSSL": "https://example.invalid/snap-1.tar.gz"},
                            {"fileName": "", "os": "debian-12"},
                            {"os": "debian-12"}
                          ]
                        }
                        """.trimIndent()
                }
            val snapshots = repository(api = api).fetchSnapshots(instanceId = 1)
            assertEquals(1, api.snapshotListCalls)
            assertEquals(1, snapshots.size)
            val snapshot = snapshots[0]
            assertEquals("snap-1.tar.gz", snapshot.fileName)
            assertEquals("debian-12", snapshot.os)
            assertEquals("重装前备份", snapshot.description)
            assertEquals(3_221_225_472L, snapshot.sizeBytes)
            assertEquals(21_474_836_480L, snapshot.uncompressedBytes)
            assertFalse(snapshot.sticky)
            // 604800 秒 = 7 天
            assertEquals(7, snapshot.purgesInDays)
            assertEquals("https://example.invalid/snap-1.tar.gz", snapshot.downloadLinkSsl)
        }

    @Test
    fun `fetchSnapshots purgesIn 秒换算、sticky 兼容与 description 解码回退`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    snapshotListResponse =
                        """
                        {
                          "error": 0,
                          "snapshots": [
                            {"fileName": "snap-a.tar.gz", "sticky": 1, "purgesIn": 86401},
                            {"fileName": "snap-b.tar.gz", "sticky": true},
                            {"fileName": "snap-c.tar.gz", "sticky": false, "purgesIn": -5, "description": "hello"},
                            {"fileName": "snap-d.tar.gz", "description": "test"}
                          ]
                        }
                        """.trimIndent()
                }
            val snapshots = repository(api = api).fetchSnapshots(instanceId = 1)
            assertEquals(4, snapshots.size)
            // 0/1 形态兼容为 sticky；86401 秒向上取整为 2 天
            assertTrue(snapshots[0].sticky)
            assertEquals(2, snapshots[0].purgesInDays)
            // 布尔形态
            assertTrue(snapshots[1].sticky)
            assertNull(snapshots[1].purgesInDays)
            // 负数 clamp 为 0；非 base64 字符集（含空格且长度非 4 倍数）回退原文
            assertFalse(snapshots[2].sticky)
            assertEquals(0, snapshots[2].purgesInDays)
            assertEquals("hello", snapshots[2].description)
            // 形似 base64 但解码结果非合法 UTF-8，回退原文
            assertEquals("test", snapshots[3].description)
        }

    @Test
    fun `fetchSnapshots 兼容以 fileName 为键的对象形态`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    // 线上实测 snapshot/list 非空形态为数组（2026-12-28），
                    // 对象形态作为防御性兼容保留
                    snapshotListResponse =
                        """
                        {
                          "error": 0,
                          "snapshots": {
                            "snap-1.tar.gz": {"os": "debian-12", "size": 1024, "sticky": 1},
                            "snap-2.tar.gz": {"os": "ubuntu-24.04", "size": 2048, "sticky": 0}
                          }
                        }
                        """.trimIndent()
                }
            val snapshots = repository(api = api).fetchSnapshots(instanceId = 1)
            assertEquals(2, snapshots.size)
            assertEquals("snap-1.tar.gz", snapshots[0].fileName)
            assertTrue(snapshots[0].sticky)
            assertEquals("snap-2.tar.gz", snapshots[1].fileName)
            assertFalse(snapshots[1].sticky)
        }

    @Test
    fun `fetchBackups 映射字段并过滤无 backupToken 的条目`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    // 线上核实（2026-12）：backups 为以 backupToken 为键的对象，条目内无 token 字段
                    backupListResponse =
                        """
                        {
                          "error": 0,
                          "backups": {
                            "tok-1": {"size": 1073741824, "os": "debian-12", "timestamp": 1767139200},
                            "tok-2": {"size": 2147483648, "os": "ubuntu-24.04", "timestamp": 1767744000}
                          }
                        }
                        """.trimIndent()
                }
            val backups = repository(api = api).fetchBackups(instanceId = 1)
            assertEquals(1, api.backupListCalls)
            assertEquals(2, backups.size)
            assertEquals("tok-1", backups[0].backupToken)
            assertEquals(1_073_741_824L, backups[0].sizeBytes)
            assertEquals(1_767_139_200L, backups[0].timestampEpochSeconds)
            assertEquals("tok-2", backups[1].backupToken)
        }

    @Test
    fun `fetchBackups 兼容数组形态并过滤无标识条目`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    backupListResponse =
                        """
                        {
                          "error": 0,
                          "backups": [
                            {"backupToken": "tok-1", "size": 1073741824, "os": "debian-12", "timestamp": 1767139200},
                            {"size": 1024}
                          ]
                        }
                        """.trimIndent()
                }
            val backups = repository(api = api).fetchBackups(instanceId = 1)
            assertEquals(1, backups.size)
            assertEquals("tok-1", backups[0].backupToken)
        }

    @Test
    fun `快照写操作透传参数`() =
        runTest {
            val api = FakeKiwiVmApi()
            val repo = repository(api = api)
            repo.createSnapshot(instanceId = 1, description = "before reinstall")
            assertEquals(1, api.snapshotCreateCalls)
            assertEquals("before reinstall", api.lastDescription)
            repo.deleteSnapshot(instanceId = 1, fileName = "snap-1.tar.gz")
            assertEquals(1, api.snapshotDeleteCalls)
            assertEquals("snap-1.tar.gz", api.lastSnapshotName)
            repo.restoreSnapshot(instanceId = 1, fileName = "snap-1.tar.gz")
            assertEquals(1, api.snapshotRestoreCalls)
            // sticky 布尔映射为 1/0
            repo.toggleSnapshotSticky(instanceId = 1, fileName = "snap-1.tar.gz", sticky = true)
            repo.toggleSnapshotSticky(instanceId = 1, fileName = "snap-1.tar.gz", sticky = false)
            assertEquals(2, api.snapshotToggleStickyCalls)
            assertEquals(0, api.lastSticky)
            repo.importSnapshot(instanceId = 1, sourceVeid = "7654321", sourceToken = "tok")
            assertEquals(1, api.snapshotImportCalls)
            assertEquals("7654321", api.lastSourceVeid)
            assertEquals("tok", api.lastSourceToken)
            repo.copyBackupToSnapshot(instanceId = 1, backupToken = "tok-1")
            assertEquals(1, api.backupCopyToSnapshotCalls)
            assertEquals("tok-1", api.lastBackupToken)
        }

    @Test
    fun `exportSnapshot 返回 token，缺失时抛出异常`() {
        val okApi =
            FakeKiwiVmApi().apply { snapshotExportResponse = """{"error":0,"token":"export-tok"}""" }
        assertEquals("export-tok", runAndCatch { repository(api = okApi).exportSnapshot(instanceId = 1, fileName = "snap-1.tar.gz") }.first)
        val emptyApi = FakeKiwiVmApi().apply { snapshotExportResponse = """{"error":0}""" }
        val (_, e) = runAndCatch { repository(api = emptyApi).exportSnapshot(instanceId = 1, fileName = "snap-1.tar.gz") }
        assertTrue(e is KiwiVmException)
        assertTrue(e!!.message!!.contains("导出 token"))
    }

    @Test
    fun `快照写操作服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                snapshotActionResponse = """{"error":9,"message":"Snapshot not found"}"""
            }
        val (_, e) = runAndCatch { repository(api = api).deleteSnapshot(instanceId = 1, fileName = "missing.tar.gz") }
        assertTrue(e is KiwiVmException)
        assertEquals(9, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("Snapshot not found"))
    }

    @Test
    fun `fetchNotificationPreferences 解析线上嵌套对象形态`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    // 线上核实（2026-12）的真实响应结构
                    notificationPreferencesResponse =
                        """
                        {
                          "error": 0,
                          "notificationEmail": "demo@example.com",
                          "email_preferences": {
                            "Bandwidth Alerts": {
                              "bandwidth-usage-alert-40": {
                                "friendly_description": "Bandwidth usage alert at 40% threshold",
                                "is_enabled": 1,
                                "changed_timestamp": 1778378650,
                                "s_value": ""
                              }
                            },
                            "Security Notifications": {
                              "security-2fa-disabled": {
                                "friendly_description": "Two-factor authentication disabled",
                                "is_enabled": 0,
                                "changed_timestamp": 0,
                                "s_value": ""
                              }
                            }
                          }
                        }
                        """.trimIndent()
                }
            val prefs = repository(api = api).fetchNotificationPreferences(instanceId = 1)
            assertEquals(1, api.getNotificationPreferencesCalls)
            assertEquals("demo@example.com", prefs.notificationEmail)
            assertEquals(2, prefs.preferences.size)
            // 外层键为分类，内层键为偏好 ID；friendly_description 归一为名称，is_enabled 归一为状态
            val first = prefs.preferences[0]
            assertEquals("bandwidth-usage-alert-40", first.preferenceId)
            assertEquals("Bandwidth Alerts", first.category)
            assertEquals("Bandwidth usage alert at 40% threshold", first.name)
            assertTrue(first.enabled)
            val second = prefs.preferences[1]
            assertEquals("security-2fa-disabled", second.preferenceId)
            assertEquals("Security Notifications", second.category)
            assertFalse(second.enabled)
        }

    @Test
    fun `fetchNotificationPreferences 兼容旧扁平数组形态并过滤无 ID 条目`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    notificationPreferencesResponse =
                        """
                        {
                          "error": 0,
                          "notificationEmail": "demo@example.com",
                          "email_preferences": [
                            {"preference_id": 0, "name": "OS 重装完成通知", "state": 1},
                            {"preference_id": 1, "friendly_description": "快照通知", "enabled": 0},
                            {"name": "无 ID 条目", "state": 1}
                          ]
                        }
                        """.trimIndent()
                }
            val prefs = repository(api = api).fetchNotificationPreferences(instanceId = 1)
            assertEquals("demo@example.com", prefs.notificationEmail)
            assertEquals(2, prefs.preferences.size)
            // 数字 preference_id 归一为字符串；候选键 name / friendly_description、state / enabled 归一
            assertEquals("0", prefs.preferences[0].preferenceId)
            assertNull(prefs.preferences[0].category)
            assertEquals("OS 重装完成通知", prefs.preferences[0].name)
            assertTrue(prefs.preferences[0].enabled)
            assertEquals("快照通知", prefs.preferences[1].name)
            assertFalse(prefs.preferences[1].enabled)
        }

    @Test
    fun `setNotificationPreferences 序列化为完整 JSON 数组提交`() =
        runTest {
            val api = FakeKiwiVmApi()
            repository(api = api).setNotificationPreferences(
                instanceId = 1,
                preferences =
                    listOf(
                        NotificationPreference(preferenceId = "bandwidth-usage-alert-40", enabled = true),
                        NotificationPreference(preferenceId = "security-2fa-disabled", enabled = false),
                    ),
            )
            assertEquals(1, api.setNotificationPreferencesCalls)
            // 线上核实的偏好 ID 为字符串键，提交时带引号
            assertEquals(
                """[{"preference_id":"bandwidth-usage-alert-40","state":1},{"preference_id":"security-2fa-disabled","state":0}]""",
                api.lastJsonPreferences,
            )
        }

    @Test
    fun `通知设置服务端错误时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply {
                setNotificationPreferencesResponse = """{"error":5,"message":"Invalid preferences"}"""
            }
        val (_, e) =
            runAndCatch {
                repository(api = api).setNotificationPreferences(
                    instanceId = 1,
                    preferences = listOf(NotificationPreference(preferenceId = "0")),
                )
            }
        assertTrue(e is KiwiVmException)
        assertEquals(5, (e as KiwiVmException).errorCode)
        assertTrue(e.message!!.contains("Invalid preferences"))
    }

    @Test
    fun `fetchMigrationLocations 兼容对象与数组两种容器形态`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    migrationLocationsResponse =
                        """
                        {
                          "error": 0,
                          "currentLocation": "USCA_2",
                          "locations": ["USCA_2", "USCM_1", "EUSH_1"],
                          "descriptions": {"USCA_2": "Los Angeles", "EUSH_1": "Salt Lake City"},
                          "dataTransferMultipliers": [1.0, 1.0, 2.0]
                        }
                        """.trimIndent()
                }
            val info = repository(api = api).fetchMigrationLocations(instanceId = 1)
            assertEquals(1, api.migrateGetLocationsCalls)
            assertEquals("USCA_2", info.currentLocation)
            assertEquals(3, info.locations.size)
            // descriptions 为对象形态：按地点代码取值
            assertEquals("Los Angeles", info.locations[0].description)
            assertNull(info.locations[1].description)
            // dataTransferMultipliers 为数组形态：按顺序取值
            assertEquals(2.0, info.locations[2].transferMultiplier)
        }

    @Test
    fun `startMigration 透传地点并映射结果`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    migrateStartResponse =
                        """{"error":0,"notificationEmail":"demo@example.com","newIps":["203.0.113.50"]}"""
                }
            val result = repository(api = api).startMigration(instanceId = 1, location = "USCM_1")
            assertEquals(1, api.migrateStartCalls)
            assertEquals("USCM_1", api.lastMigrationLocation)
            assertEquals("demo@example.com", result.notificationEmail)
            assertEquals(listOf("203.0.113.50"), result.newIps)
        }

    @Test
    fun `fetchServiceInfo live 模式映射 OVZ 字段与限流标记`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    liveServiceInfoResponse =
                        """{"error":0,"vm_type":"ovz","vz_status":"Running","vz_quota":"20",
                           "is_cpu_throttled":1,"is_disk_throttled":0}"""
                }
            val info = repository(api = api).fetchServiceInfo(instanceId = 1, live = true)
            // vz_status 大小写不敏感地驱动状态判定（与 KVM 的 ve_status 互斥）
            assertEquals(InstanceStatus.RUNNING, info.status)
            assertEquals("20", info.vzQuota)
            assertEquals(true, info.cpuThrottled)
            assertEquals(false, info.diskThrottled)
        }

    @Test
    fun `cloneFromExternalServer 透传参数并校验错误码`() =
        runTest {
            val api = FakeKiwiVmApi()
            repository(api = api).cloneFromExternalServer(
                instanceId = 1,
                ip = "203.0.113.200",
                sshPort = 2222,
                rootPassword = "remote-secret-pw",
            )
            assertEquals(1, api.cloneFromExternalServerCalls)
            assertEquals("203.0.113.200", api.lastCloneIp)
            assertEquals(2222, api.lastCloneSshPort)
            assertEquals("remote-secret-pw", api.lastCloneRootPassword)
            assertEquals("1234567", api.lastVeid)
            assertEquals("private_testkey", api.lastApiKey)
        }

    @Test
    fun `cloneFromExternalServer 服务端报错时抛出异常`() {
        val api =
            FakeKiwiVmApi().apply { cloneResponse = """{"error":300,"message":"OVZ only"}""" }
        val (_, e) =
            runAndCatch {
                repository(api = api).cloneFromExternalServer(
                    instanceId = 1,
                    ip = "203.0.113.200",
                    sshPort = 22,
                    rootPassword = "pw",
                )
            }
        assertTrue(e is KiwiVmException)
        assertEquals(300, (e as KiwiVmException).errorCode)
    }

    @Test
    fun `execShellCommand 透传命令并原样返回退出码不抛异常`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    // error 为命令退出码（非 0 也属正常结果），不得按 API 错误处理
                    shellExecResponse = """{"error":2,"message":"ls: cannot access '/x'"}"""
                }
            val result = repository(api = api).execShellCommand(instanceId = 1, command = "ls /x")
            assertEquals(1, api.basicShellExecCalls)
            assertEquals("ls /x", api.lastShellCommand)
            assertEquals("1234567", api.lastVeid)
            assertEquals(2, result.exitCode)
            assertEquals("ls: cannot access '/x'", result.output)
        }

    @Test
    fun `shellCd 透传目录参数并返回 pwd`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply { shellCdResponse = """{"error":0,"pwd":"/var/log"}""" }
            val pwd = repository(api = api).shellCd(instanceId = 1, currentDir = "/root", newDir = "/var/log")
            assertEquals(1, api.basicShellCdCalls)
            assertEquals("/root", api.lastCdCurrentDir)
            assertEquals("/var/log", api.lastCdNewDir)
            assertEquals("/var/log", pwd)
        }

    @Test
    fun `shellScriptExec 透传脚本并返回日志文件名`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    shellScriptResponse = """{"error":0,"log":"shell-script-8f3a1c.log"}"""
                }
            val log = repository(api = api).shellScriptExec(instanceId = 1, script = "apt update")
            assertEquals(1, api.shellScriptExecCalls)
            assertEquals("apt update", api.lastScript)
            assertEquals("1234567", api.lastVeid)
            assertEquals("shell-script-8f3a1c.log", log)
        }

    @Test
    fun `shellScriptExec 服务端报错或缺少 log 时抛出异常`() {
        val errorApi =
            FakeKiwiVmApi().apply { shellScriptResponse = """{"error":257,"message":"busy"}""" }
        val (_, e) = runAndCatch { repository(api = errorApi).shellScriptExec(instanceId = 1, script = "x") }
        assertTrue(e is KiwiVmException)
        assertEquals(257, (e as KiwiVmException).errorCode)

        val noLogApi = FakeKiwiVmApi().apply { shellScriptResponse = """{"error":0}""" }
        val (_, e2) = runAndCatch { repository(api = noLogApi).shellScriptExec(instanceId = 1, script = "x") }
        assertTrue(e2 is KiwiVmException)
        assertTrue(e2!!.message!!.contains("日志文件名"))
    }

    @Test
    fun `shellCd 服务端报错或缺少 pwd 时抛出异常`() {
        val errorApi =
            FakeKiwiVmApi().apply { shellCdResponse = """{"error":1,"message":"No such file or directory"}""" }
        val (_, e) = runAndCatch { repository(api = errorApi).shellCd(instanceId = 1, currentDir = "", newDir = "/x") }
        assertTrue(e is KiwiVmException)
        assertEquals(1, (e as KiwiVmException).errorCode)

        val noPwdApi = FakeKiwiVmApi().apply { shellCdResponse = """{"error":0}""" }
        val (_, e2) = runAndCatch { repository(api = noPwdApi).shellCd(instanceId = 1, currentDir = "", newDir = "/x") }
        assertTrue(e2 is KiwiVmException)
        assertTrue(e2!!.message!!.contains("pwd"))
    }

    @Test
    fun `isoMount 与 isoUnmount 透传参数`() =
        runTest {
            val api = FakeKiwiVmApi()
            val repo = repository(api = api)
            repo.mountIso(instanceId = 1, iso = "/root/custom.iso")
            assertEquals(1, api.isoMountCalls)
            assertEquals("/root/custom.iso", api.lastIso)
            repo.unmountIso(instanceId = 1)
            assertEquals(1, api.isoUnmountCalls)
        }

    @Test
    fun `fetchRateLimitStatus 映射两个窗口剩余积分`() =
        runTest {
            val api =
                FakeKiwiVmApi().apply {
                    rateLimitStatusResponse = """{"error":0,"remaining_points_15min":90,"remaining_points_24h":850}"""
                }
            val status = repository(api = api).fetchRateLimitStatus(instanceId = 1)
            assertEquals(1, api.getRateLimitStatusCalls)
            assertEquals(90L, status.remainingPoints15min)
            assertEquals(850L, status.remainingPoints24h)
        }

}