package pro.junjie.kiwipocket.data.remote.mapper

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pro.junjie.kiwipocket.data.remote.dto.AuditLogDto

/**
 * [AuditLogDto.toDomain] 映射逻辑测试。
 *
 * Fixture 基于线上真实 getAuditLog 响应结构（2026-12 核实，已脱敏）。
 */
class UsageStatsMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private fun parse(text: String): AuditLogDto = json.decodeFromString<AuditLogDto>(text)

    @Test
    fun `线上 log_entries 形态：requestor_ipv4 转点分十进制，summary 归一为描述`() {
        val entries =
            parse(
                """
                {"error": 0, "log_entries": [
                  {"timestamp": 1798542130, "requestor_ipv4": 3405803786, "type": 33, "summary": "Control panel: successful login"},
                  {"timestamp": 1798542000, "requestor_ipv4": 3325256804, "type": 111, "summary": "API: shell command sent to VM"}
                ]}
                """.trimIndent(),
            ).toDomain()
        assertEquals(2, entries.size)
        // type 数字码经 lenient 模式归一为字符串
        assertEquals("33", entries[0].type)
        assertEquals("203.0.113.10", entries[0].ip)
        assertEquals("Control panel: successful login", entries[0].description)
        assertEquals("198.51.100.100", entries[1].ip)
    }

    @Test
    fun `requestor_ipv4 为 0（系统操作）时 ip 归一为 null`() {
        val entries =
            parse("""{"error": 0, "log_entries": [{"timestamp": 1, "requestor_ipv4": 0, "type": 2, "summary": "System"}]}""")
                .toDomain()
        assertEquals(1, entries.size)
        assertNull(entries[0].ip)
        assertEquals("System", entries[0].description)
    }

    @Test
    fun `早期 log 键形态仍兼容：字符串 ip 与 details 描述优先`() {
        val entries =
            parse(
                """
                {"error": 0, "log": [
                  {"timestamp": 1767222000, "type": "power", "ip": "198.51.100.100", "details": "Instance restarted"}
                ]}
                """.trimIndent(),
            ).toDomain()
        assertEquals(1, entries.size)
        assertEquals("power", entries[0].type)
        assertEquals("198.51.100.100", entries[0].ip)
        assertEquals("Instance restarted", entries[0].description)
    }

    @Test
    fun `audit_log 键与 description 描述字段仍兼容`() {
        val entries =
            parse("""{"error": 0, "audit_log": [{"timestamp": 1, "type": "reinstall", "description": "OS reinstalled"}]}""")
                .toDomain()
        assertEquals(1, entries.size)
        assertEquals("OS reinstalled", entries[0].description)
    }

    @Test
    fun `三种数组键并存时取 log 优先且非空者`() {
        val entries =
            parse(
                """
                {"error": 0,
                 "log": [{"timestamp": 1, "type": "power"}],
                 "audit_log": [{"timestamp": 2, "type": "x"}],
                 "log_entries": [{"timestamp": 3, "type": "y"}]}
                """.trimIndent(),
            ).toDomain()
        assertEquals(1, entries.size)
        assertEquals("power", entries[0].type)
    }
}
