package pro.junjie.kiwipocket.data.remote.mapper

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pro.junjie.kiwipocket.data.remote.dto.ServiceInfoDto
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.LoadAverage

/**
 * [ServiceInfoDto.toDomain] 映射逻辑测试。
 *
 * Fixture 基于线上真实 KVM 实例响应结构（已脱敏：IP / 主机名 / 邮箱均为虚构值），
 * 覆盖官方文档核对与实测确认的全部映射规则。
 */
class ServiceInfoMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private fun parse(text: String): ServiceInfoDto = json.decodeFromString<ServiceInfoDto>(text)

    /** 模拟 getLiveServiceInfo 的完整 KVM 响应（已脱敏）。 */
    private val liveFixture =
        """
        {
          "error": 0,
          "vm_type": "kvm",
          "hostname": "demo.example.com",
          "node_alias": "Node32",
          "node_location": "US, California",
          "plan": "demo-plan",
          "plan_monthly_data": 1073741824000,
          "monthly_data_multiplier": 1,
          "plan_disk": 21474836480,
          "plan_ram": 1073741824,
          "plan_swap": 0,
          "os": "almalinux-10-x86_64",
          "data_counter": 32212254720,
          "data_next_reset": 1767225600,
          "ip_addresses": ["203.0.113.10", "2001:db8::"],
          "suspended": false,
          "policy_violation": false,
          "ve_status": "running",
          "ve_mac1": "AA:AA:00:00:00:00",
          "ve_used_disk_space_b": 4294967296,
          "ve_disk_quota_gb": "20",
          "ssh_port": 22,
          "live_hostname": "demo",
          "load_average": "0.42 0.35 0.30 1/150 12345",
          "mem_available_kb": 512000,
          "swap_total_kb": 558076,
          "swap_available_kb": 527304
        }
        """.trimIndent()

    /** 模拟 getServiceInfo 的基础响应（无任何实时字段）。 */
    private val basicFixture =
        """
        {
          "error": 0,
          "vm_type": "kvm",
          "hostname": "demo.example.com",
          "plan_monthly_data": 322122547200,
          "monthly_data_multiplier": 1,
          "plan_disk": 4294967296,
          "plan_ram": 155189248,
          "data_counter": 569810827,
          "data_next_reset": 1430193600,
          "ip_addresses": ["198.51.100.10", "198.51.100.11"],
          "suspended": false,
          "policy_violation": false
        }
        """.trimIndent()

    @Test
    fun `实时响应映射全部字段`() {
        val info = parse(liveFixture).toDomain()
        assertEquals("demo.example.com", info.hostname)
        assertEquals("kvm", info.vmType)
        // 主 IP 为 ip_addresses 首项（真实响应无 main_ip 字段）
        assertEquals("203.0.113.10", info.mainIp)
        assertEquals(32_212_254_720L, info.dataUsedBytes)
        assertEquals(1_073_741_824_000L, info.monthlyDataQuotaBytes)
        assertEquals(1_767_225_600L, info.dataNextResetEpochSeconds)
        assertEquals(InstanceStatus.RUNNING, info.status)
        // load_average 解析为结构化负载均值（丢弃末尾的进程数 / PID 字段）
        assertEquals(LoadAverage(0.42f, 0.35f, 0.30f), info.loadAverage)
        // 已用内存 = plan_ram - mem_available_kb * 1024
        assertEquals(1_073_741_824L - 512_000L * 1024, info.memoryUsedBytes)
        assertEquals(1_073_741_824L, info.memoryTotalBytes)
        assertEquals(21_474_836_480L, info.diskTotalBytes)
        assertEquals(4_294_967_296L, info.diskUsedBytes)
    }

    @Test
    fun `基础响应无实时字段时状态与内存为 UNKNOWN_null`() {
        val info = parse(basicFixture).toDomain()
        assertEquals(InstanceStatus.UNKNOWN, info.status)
        assertNull(info.loadAverage)
        assertNull(info.memoryUsedBytes)
        assertNull(info.diskUsedBytes)
        // 基础响应仍有磁盘配额与内存总量
        assertEquals(4_294_967_296L, info.diskTotalBytes)
        assertEquals(155_189_248L, info.memoryTotalBytes)
    }

    @Test
    fun `负载字符串无有效数值时解析为 null`() {
        assertNull(ServiceInfoDto(loadAverage = "n/a").toDomain().loadAverage)
        assertNull(ServiceInfoDto(loadAverage = "").toDomain().loadAverage)
        assertNull(ServiceInfoDto(loadAverage = null).toDomain().loadAverage)
        // 部分字段有效时保留有效部分
        assertEquals(
            LoadAverage(0.42f, null, null),
            ServiceInfoDto(loadAverage = "0.42 abc").toDomain().loadAverage,
        )
    }

    @Test
    fun `ve_status 大小写不敏感匹配`() {
        // 文档取值为首字母大写，线上实测为小写，两者都必须识别
        assertEquals(InstanceStatus.RUNNING, parse(liveFixture.replace("\"running\"", "\"Running\"")).toDomain().status)
        assertEquals(InstanceStatus.STOPPED, parse(liveFixture.replace("\"running\"", "\"stopped\"")).toDomain().status)
        assertEquals(InstanceStatus.STOPPED, parse(liveFixture.replace("\"running\"", "\"Stopped\"")).toDomain().status)
    }

    @Test
    fun `starting 与缺失状态归为 UNKNOWN`() {
        assertEquals(InstanceStatus.UNKNOWN, parse(liveFixture.replace("\"running\"", "\"Starting\"")).toDomain().status)
        assertEquals(InstanceStatus.UNKNOWN, parse(basicFixture).toDomain().status)
    }

    @Test
    fun `被暂停或存在违规时优先展示 SUSPENDED`() {
        val suspended = parse(liveFixture.replace("\"suspended\": false", "\"suspended\": true"))
        assertEquals(InstanceStatus.SUSPENDED, suspended.toDomain().status)
        val violation = parse(liveFixture.replace("\"policy_violation\": false", "\"policy_violation\": true"))
        assertEquals(InstanceStatus.SUSPENDED, violation.toDomain().status)
    }

    @Test
    fun `流量数值按 monthly_data_multiplier 换算`() {
        val multiplied =
            parse(
                liveFixture
                    .replace("\"monthly_data_multiplier\": 1", "\"monthly_data_multiplier\": 1.5")
                    .replace("\"data_counter\": 32212254720", "\"data_counter\": 100")
                    .replace("\"plan_monthly_data\": 1073741824000", "\"plan_monthly_data\": 200"),
            ).toDomain()
        assertEquals(150L, multiplied.dataUsedBytes)
        assertEquals(300L, multiplied.monthlyDataQuotaBytes)
    }

    @Test
    fun `ip_addresses 为空时主 IP 为 null`() {
        val info = parse(liveFixture.replace("\"203.0.113.10\", \"2001:db8::\"", "")).toDomain()
        assertNull(info.mainIp)
    }

    @Test
    fun `可用内存大于总内存时已用内存不为负`() {
        // 防御性：mem_available_kb 异常偏大时 coerceAtLeast(0)
        val info = parse(liveFixture.replace("\"mem_available_kb\": 512000", "\"mem_available_kb\": 999999999")).toDomain()
        assertEquals(0L, info.memoryUsedBytes)
    }

    @Test
    fun `服务端新增字段被安全忽略`() {
        val withUnknown =
            parse(
                liveFixture.replace(
                    "\"error\": 0,",
                    "\"error\": 0, \"some_future_field\": {\"nested\": [1, 2]},",
                ),
            ).toDomain()
        assertEquals(InstanceStatus.RUNNING, withUnknown.status)
    }

    @Test
    fun `error 与 message 字段可解析`() {
        val dto = parse("""{"error": 257, "message": "You must shutdown before..." }""")
        assertEquals(257, dto.error)
        assertEquals("You must shutdown before...", dto.message)
    }

    @Test
    fun `OVZ 实时响应映射 vz_status 与限流标记`() {
        val domain =
            """
            {
              "error": 0,
              "vm_type": "ovz",
              "hostname": "demo.example.com",
              "vz_status": "Running",
              "vz_quota": "20",
              "is_cpu_throttled": 1,
              "ssh_port": 22
            }
            """
                .trimIndent()
                .let(::parse)
                .toDomain()
        // vz_status 大小写不敏感驱动状态；无 ve_status 时同样生效
        assertEquals(InstanceStatus.RUNNING, domain.status)
        assertEquals("20", domain.vzQuota)
        assertEquals(true, domain.cpuThrottled)
        // 未返回 is_disk_throttled 时保持 null
        assertNull(domain.diskThrottled)
    }

    @Test
    fun `vz_quota 为数值形态时归一为字符串`() {
        val domain = parse("""{"error": 0, "vz_quota": 20}""").toDomain()
        assertEquals("20", domain.vzQuota)
    }

    @Test
    fun `限流标记 0 映射为 false`() {
        val domain =
            parse("""{"error": 0, "is_cpu_throttled": 0, "is_disk_throttled": 0}""").toDomain()
        assertEquals(false, domain.cpuThrottled)
        assertEquals(false, domain.diskThrottled)
    }

    @Test
    fun `限流标记为空字符串时映射为 null 而非解析失败`() {
        // 线上 getLiveServiceInfo 实测：未限流时返回空字符串而非 0，
        // 若按 Int 解析会抛 SerializationException 导致实时数据整体获取失败。
        val domain =
            parse("""{"error": 0, "is_cpu_throttled": "", "is_disk_throttled": ""}""").toDomain()
        assertNull(domain.cpuThrottled)
        assertNull(domain.diskThrottled)
    }
}
