package pro.junjie.kiwipocket.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pro.junjie.kiwipocket.domain.model.LoadAverage
import java.util.Calendar

/** [Formatting] 纯函数测试。 */
class FormattingTest {

    @Test
    fun `formatBytes 空值与非正数显示占位符`() {
        assertEquals("—", Formatting.formatBytes(null))
        assertEquals("—", Formatting.formatBytes(0))
        assertEquals("—", Formatting.formatBytes(-1))
    }

    @Test
    fun `formatBytes 按二进制单位换算`() {
        assertEquals("1023.0 B", Formatting.formatBytes(1023))
        assertEquals("1.0 KiB", Formatting.formatBytes(1024))
        assertEquals("1.5 KiB", Formatting.formatBytes(1536))
        assertEquals("1.0 MiB", Formatting.formatBytes(1024 * 1024))
        assertEquals("1.0 GiB", Formatting.formatBytes(1024L * 1024 * 1024))
        assertEquals("1.0 TiB", Formatting.formatBytes(1024L * 1024 * 1024 * 1024))
    }

    @Test
    fun `formatBytes 超大数值封顶在最大单位`() {
        // PiB 以上不再进位
        val huge = Long.MAX_VALUE
        val formatted = Formatting.formatBytes(huge)
        assertEquals(true, formatted.endsWith("PiB"))
    }

    @Test
    fun `formatDate 空值与非正数显示占位符`() {
        assertEquals("—", Formatting.formatDate(null))
        assertEquals("—", Formatting.formatDate(0))
        assertEquals("—", Formatting.formatDate(-100))
    }

    @Test
    fun `formatDate 按本地时区格式化正午时间戳`() {
        // 取本地时区某日正午，避免测试机器时区影响断言
        val cal =
            Calendar.getInstance().apply {
                set(2024, Calendar.JANUARY, 15, 12, 0, 0)
            }
        val epochSeconds = cal.timeInMillis / 1000
        assertEquals("2024-01-15", Formatting.formatDate(epochSeconds))
    }

    @Test
    fun `usageRatio 无效输入返回 null`() {
        assertNull(Formatting.usageRatio(null, 100))
        assertNull(Formatting.usageRatio(50, null))
        assertNull(Formatting.usageRatio(50, 0))
        assertNull(Formatting.usageRatio(50, -1))
    }

    @Test
    fun `usageRatio 正常比例与封顶`() {
        assertEquals(0.5f, Formatting.usageRatio(50, 100)!!, 0.0001f)
        assertEquals(0.0f, Formatting.usageRatio(0, 100)!!, 0.0001f)
        // 超出配额时封顶为 1.0
        assertEquals(1.0f, Formatting.usageRatio(150, 100)!!, 0.0001f)
    }

    @Test
    fun `formatLoadAverage 按 1_5_15 分钟格式展示`() {
        assertEquals(
            "1m 0.42 / 5m 0.35 / 15m 0.30",
            Formatting.formatLoadAverage(LoadAverage(0.42f, 0.35f, 0.30f)),
        )
        // 缺失字段显示占位符
        assertEquals("— / 5m 0.35 / —", Formatting.formatLoadAverage(LoadAverage(null, 0.35f, null)))
        // 负载可以超过 1（多核机器上甚至远超核心数），不做封顶
        assertEquals(
            "1m 12.50 / 5m 8.33 / 15m 7.01",
            Formatting.formatLoadAverage(LoadAverage(12.5f, 8.33f, 7.01f)),
        )
    }
}