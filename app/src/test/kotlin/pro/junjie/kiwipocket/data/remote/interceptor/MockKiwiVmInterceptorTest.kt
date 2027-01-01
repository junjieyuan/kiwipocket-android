package pro.junjie.kiwipocket.data.remote.interceptor

import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Cache
import okhttp3.CertificatePinner
import okhttp3.Connection
import okhttp3.ConnectionPool
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pro.junjie.kiwipocket.data.remote.dto.AuditLogDto
import pro.junjie.kiwipocket.data.remote.dto.AvailableOsDto
import pro.junjie.kiwipocket.data.remote.dto.GetPolicyViolationsDto
import pro.junjie.kiwipocket.data.remote.dto.GetSuspensionDetailsDto
import pro.junjie.kiwipocket.data.remote.dto.Ipv6AddDto
import pro.junjie.kiwipocket.data.remote.dto.NetworkActionDto
import pro.junjie.kiwipocket.data.remote.dto.PrivateIpAssignDto
import pro.junjie.kiwipocket.data.remote.dto.PrivateIpAvailableDto
import pro.junjie.kiwipocket.data.remote.dto.RateLimitStatusDto
import pro.junjie.kiwipocket.data.remote.dto.GetSshKeysDto
import pro.junjie.kiwipocket.data.remote.dto.RawUsageStatsDto
import pro.junjie.kiwipocket.data.remote.dto.PowerActionDto
import pro.junjie.kiwipocket.data.remote.dto.ReinstallOsDto
import pro.junjie.kiwipocket.data.remote.dto.ResetRootPasswordDto
import pro.junjie.kiwipocket.data.remote.dto.ServiceInfoDto
import pro.junjie.kiwipocket.data.remote.mapper.toDomain
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.LoadAverage
import java.net.Proxy
import java.net.ProxySelector
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/**
 * [MockKiwiVmInterceptor] 测试。
 *
 * 重点回归保护：mock JSON 必须始终能被 [ServiceInfoDto] 解析并正确映射，
 * 防止 mock 数据与 DTO 定义漂移（此前真实发生过）。
 */
class MockKiwiVmInterceptorTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    /** 最小化 Chain 实现：记录是否放行，并按预设返回响应。 */
    private class FakeChain(
        private val req: Request,
        private val passthroughResponse: Response,
    ) : Interceptor.Chain {
        var proceeded = false

        override fun request(): Request = req

        override fun proceed(request: Request): Response {
            proceeded = true
            return passthroughResponse
        }

        override fun connection(): Connection? = null

        override fun call(): okhttp3.Call = throw UnsupportedOperationException()

        override fun connectTimeoutMillis(): Int = 0

        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

        override fun readTimeoutMillis(): Int = 0

        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

        override fun writeTimeoutMillis(): Int = 0

        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

        // OkHttp 5 新增的 Chain 配置项与读取属性；本测试只验证 request / proceed，
        // 这些配置均不会被拦截器触达，给出最小实现即可。
        override val followSslRedirects: Boolean = true

        override val followRedirects: Boolean = true

        override val dns: Dns = Dns.SYSTEM

        override val socketFactory: SocketFactory = SocketFactory.getDefault()

        override val retryOnConnectionFailure: Boolean = true

        override val authenticator: Authenticator = Authenticator.NONE

        override val cookieJar: CookieJar = CookieJar.NO_COOKIES

        override val cache: Cache? = null

        override val proxy: Proxy? = null

        override val proxySelector: ProxySelector = ProxySelector.getDefault()

        override val proxyAuthenticator: Authenticator = Authenticator.NONE

        override val sslSocketFactoryOrNull: SSLSocketFactory? = null

        override val x509TrustManagerOrNull: X509TrustManager? = null

        override val hostnameVerifier: HostnameVerifier =
            javax.net.ssl.HttpsURLConnection.getDefaultHostnameVerifier()

        override val certificatePinner: CertificatePinner = CertificatePinner.DEFAULT

        override val connectionPool: ConnectionPool = ConnectionPool()

        override val eventListener: EventListener = EventListener.NONE

        override fun withDns(dns: Dns): Interceptor.Chain = this

        override fun withSocketFactory(socketFactory: SocketFactory): Interceptor.Chain = this

        override fun withRetryOnConnectionFailure(retryOnConnectionFailure: Boolean): Interceptor.Chain = this

        override fun withAuthenticator(authenticator: Authenticator): Interceptor.Chain = this

        override fun withCookieJar(cookieJar: CookieJar): Interceptor.Chain = this

        override fun withCache(cache: Cache?): Interceptor.Chain = this

        override fun withProxy(proxy: Proxy?): Interceptor.Chain = this

        override fun withProxySelector(proxySelector: ProxySelector): Interceptor.Chain = this

        override fun withProxyAuthenticator(proxyAuthenticator: Authenticator): Interceptor.Chain = this

        override fun withSslSocketFactory(
            sslSocketFactory: SSLSocketFactory?,
            x509TrustManager: X509TrustManager?,
        ): Interceptor.Chain = this

        override fun withHostnameVerifier(hostnameVerifier: HostnameVerifier): Interceptor.Chain = this

        override fun withCertificatePinner(certificatePinner: CertificatePinner): Interceptor.Chain = this

        override fun withConnectionPool(connectionPool: ConnectionPool): Interceptor.Chain = this
    }

    private fun passthroughResponse(): Response =
        Response.Builder()
            .request(Request.Builder().url("https://example.com").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("passthrough")
            .body("real-server-body".toResponseBody())
            .build()

    private fun interceptor(enabled: Boolean) =
        MockKiwiVmInterceptor(MockModeHolder().apply { this.enabled = enabled })

    private fun chainFor(path: String, enabled: Boolean): FakeChain {
        val request = Request.Builder().url("https://api.64clouds.com/$path").build()
        return FakeChain(request, passthroughResponse())
    }

    @Test
    fun `mock 开启时基础接口响应可被 DTO 解析且状态为 UNKNOWN`() {
        val chain = chainFor("v1/getServiceInfo", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        assertEquals(200, response.code)
        assertFalse(chain.proceeded)
        val dto = json.decodeFromString<ServiceInfoDto>(response.body.string())
        assertEquals(0, dto.error)
        assertEquals("demo-vps", dto.hostname)
        // 基础 mock 无实时字段
        val info = dto.toDomain()
        assertEquals("198.51.100.100", info.mainIp)
        assertEquals(InstanceStatus.UNKNOWN, info.status)
    }

    @Test
    fun `mock 开启时实时接口响应映射出运行状态与内存`() {
        val chain = chainFor("v1/getLiveServiceInfo", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<ServiceInfoDto>(response.body.string())
        val info = dto.toDomain()
        assertEquals(InstanceStatus.RUNNING, info.status)
        assertEquals(LoadAverage(0.42f, 0.35f, 0.30f), info.loadAverage)
        // 已用内存 = plan_ram - mem_available_kb * 1024
        assertEquals(1_073_741_824L - 701_940L * 1024, info.memoryUsedBytes)
    }

    @Test
    fun `mock 开启时电源操作返回成功`() {
        val chain = chainFor("v1/restart", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<PowerActionDto>(response.body.string())
        assertEquals(0, dto.error)
    }

    @Test
    fun `mock 开启时强制关机返回成功`() {
        val chain = chainFor("v1/kill", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<PowerActionDto>(response.body.string())
        assertEquals(0, dto.error)
    }

    @Test
    fun `mock 开启时 getAvailableOS 响应可被 DTO 解析`() {
        val chain = chainFor("v1/getAvailableOS", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<AvailableOsDto>(response.body.string())
        assertEquals(0, dto.error)
        assertEquals("almalinux-10-x86_64", dto.installed)
        assertTrue(dto.templates.contains("debian-12"))
    }

    @Test
    fun `mock 开启时 reinstallOS 响应可被 DTO 解析`() {
        val chain = chainFor("v1/reinstallOS", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<ReinstallOsDto>(response.body.string())
        assertEquals(0, dto.error)
        assertEquals("mock-generated-password", dto.rootPassword)
        assertEquals(22, dto.sshPort)
    }

    @Test
    fun `mock 开启时 resetRootPassword 响应可被 DTO 解析`() {
        val chain = chainFor("v1/resetRootPassword", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<ResetRootPasswordDto>(response.body.string())
        assertEquals(0, dto.error)
        assertEquals("mock-new-password", dto.password)
    }

    @Test
    fun `mock 开启时 getSshKeys 响应可被 DTO 解析`() {
        val chain = chainFor("v1/getSshKeys", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<GetSshKeysDto>(response.body.string())
        assertEquals(0, dto.error)
        assertEquals("ssh-rsa AAAAB3NzaC1yc2EAAAMockVmKey root@demo-vps", dto.sshKeysPreferred)
        assertNotNull(dto.shortenedSshKeysPreferred)
    }

    @Test
    fun `mock 开启时 updateSshKeys 返回成功`() {
        val chain = chainFor("v1/updateSshKeys", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<PowerActionDto>(response.body.string())
        assertEquals(0, dto.error)
    }

    @Test
    fun `mock 开启时 getRawUsageStats 响应可被 DTO 解析且映射出采样点`() {
        val chain = chainFor("v1/getRawUsageStats", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<RawUsageStatsDto>(response.body.string())
        assertEquals(0, dto.error)
        assertEquals("kvm", dto.vmType)
        assertEquals(24, dto.data.size)
        val points = dto.toDomain()
        assertEquals(24, points.size)
        // 采样点按时间升序
        assertTrue(points.last().timestampEpochSeconds > points.first().timestampEpochSeconds)
    }

    @Test
    fun `mock 开启时 getAuditLog 响应可被 DTO 解析且映射出记录`() {
        val chain = chainFor("v1/getAuditLog", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<AuditLogDto>(response.body.string())
        assertEquals(0, dto.error)
        val entries = dto.toDomain()
        assertEquals(3, entries.size)
        // 线上形态：type 为数字码归一为字符串，requestor_ipv4 转点分十进制，
        // requestor_ipv4=0（系统操作）归一为 null
        assertEquals("111", entries[0].type)
        assertEquals("198.51.100.100", entries[0].ip)
        assertNotNull(entries[0].description)
        assertNull(entries[1].ip)
        assertEquals("API: instance restarted via KiwiVM", entries[1].description)
    }

    @Test
    fun `mock 开启时 getSuspensionDetails 响应可被 DTO 解析且映射出记录与证据`() {
        val chain = chainFor("v1/getSuspensionDetails", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<GetSuspensionDetailsDto>(response.body.string())
        assertEquals(0, dto.error)
        val details = dto.toDomain()
        assertEquals(1, details.suspensions.size)
        assertEquals(101L, details.suspensions[0].recordId)
        assertTrue(details.suspensions[0].isSoft)
        assertEquals("Spam complaint details from the abuse team (mock).", details.evidence[201L])
    }

    @Test
    fun `mock 开启时 getPolicyViolations 响应可被 DTO 解析且映射出记录`() {
        val chain = chainFor("v1/getPolicyViolations", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<GetPolicyViolationsDto>(response.body.string())
        assertEquals(0, dto.error)
        val violations = dto.toDomain()
        assertEquals(1, violations.size)
        assertEquals(301L, violations[0].recordId)
        assertTrue(violations[0].isSoft)
    }

    @Test
    fun `mock 开启时 getRateLimitStatus 响应可被 DTO 解析`() {
        val chain = chainFor("v1/getRateLimitStatus", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<RateLimitStatusDto>(response.body.string())
        assertEquals(0, dto.error)
        val status = dto.toDomain()
        assertEquals(90L, status.remainingPoints15min)
        assertEquals(850L, status.remainingPoints24h)
    }

    @Test
    fun `mock 开启时 unsuspend 与 resolvePolicyViolation 返回成功`() {
        listOf("v1/unsuspend", "v1/resolvePolicyViolation").forEach { path ->
            val chain = chainFor(path, enabled = true)
            val response = interceptor(enabled = true).intercept(chain)
            val dto = json.decodeFromString<PowerActionDto>(response.body.string())
            assertEquals(0, dto.error)
        }
    }

    @Test
    fun `mock 开启时基础服务信息包含网络字段`() {
        val chain = chainFor("v1/getServiceInfo", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<ServiceInfoDto>(response.body.string())
        val info = dto.toDomain()
        assertEquals(listOf("10.0.0.2"), info.privateIpAddresses)
        assertEquals(mapOf("198.51.100.100" to "demo-vps.example.com"), info.ptrRecords)
        assertEquals(2L, info.maxIpv6Count)
    }

    @Test
    fun `mock 开启时 ipv6 与私有 IP 端点响应可被 DTO 解析`() {
        val ipv6Chain = chainFor("v1/ipv6/add", enabled = true)
        val ipv6Dto =
            json.decodeFromString<Ipv6AddDto>(interceptor(enabled = true).intercept(ipv6Chain).body.string())
        assertEquals("2001:db8:1::/64", ipv6Dto.assignedSubnet)

        val availableChain = chainFor("v1/privateIp/getAvailableIps", enabled = true)
        val availableDto =
            json.decodeFromString<PrivateIpAvailableDto>(interceptor(enabled = true).intercept(availableChain).body.string())
        assertEquals(listOf("10.0.0.3", "10.0.0.4", "10.0.0.5"), availableDto.availableIps)

        val assignChain = chainFor("v1/privateIp/assign", enabled = true)
        val assignDto =
            json.decodeFromString<PrivateIpAssignDto>(interceptor(enabled = true).intercept(assignChain).body.string())
        assertEquals(listOf("10.0.0.3"), assignDto.assignedIps)
    }

    @Test
    fun `mock 开启时网络写操作端点返回成功`() {
        listOf(
            "v1/setHostname",
            "v1/setPTR",
            "v1/ipv6/delete",
            "v1/privateIp/delete",
        ).forEach { path ->
            val chain = chainFor(path, enabled = true)
            val response = interceptor(enabled = true).intercept(chain)
            val dto = json.decodeFromString<NetworkActionDto>(response.body.string())
            assertEquals(0, dto.error)
        }
    }

    @Test
    fun `mock 开启时未知端点返回错误码`() {
        val chain = chainFor("v1/unknownEndpoint", enabled = true)
        val response = interceptor(enabled = true).intercept(chain)
        val dto = json.decodeFromString<PowerActionDto>(response.body.string())
        assertEquals(1, dto.error)
        assertTrue(dto.message!!.contains("Unknown mock endpoint"))
    }

    @Test
    fun `mock 关闭时请求照常放行`() {
        val chain = chainFor("v1/getServiceInfo", enabled = false)
        val response = interceptor(enabled = false).intercept(chain)
        assertTrue(chain.proceeded)
        assertEquals("real-server-body", response.body.string())
    }
}