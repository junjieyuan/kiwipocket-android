package pro.junjie.kiwipocket.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** [LoadAverage.parse] 解析逻辑测试。 */
class LoadAverageTest {

    @Test
    fun `解析标准 loadavg 字符串并丢弃进程数与 PID 字段`() {
        assertEquals(
            LoadAverage(0.11f, 0.10f, 0.14f),
            LoadAverage.parse("0.11 0.10 0.14 1/203 78947"),
        )
        // 仅有三个字段时同样可解析
        assertEquals(LoadAverage(1.5f, 1.25f, 1.0f), LoadAverage.parse("1.5 1.25 1.0"))
    }

    @Test
    fun `容忍多余空白`() {
        assertEquals(
            LoadAverage(0.42f, 0.35f, 0.30f),
            LoadAverage.parse("  0.42   0.35\t0.30  1/203 78947 "),
        )
    }

    @Test
    fun `空输入返回 null`() {
        assertNull(LoadAverage.parse(null))
        assertNull(LoadAverage.parse(""))
        assertNull(LoadAverage.parse("   "))
    }

    @Test
    fun `无有效数值字段返回 null`() {
        assertNull(LoadAverage.parse("n/a"))
        assertNull(LoadAverage.parse("abc def ghi"))
    }

    @Test
    fun `部分字段有效时保留有效部分`() {
        assertEquals(LoadAverage(0.42f, null, null), LoadAverage.parse("0.42 abc"))
        assertEquals(LoadAverage(null, 0.35f, null), LoadAverage.parse("x 0.35"))
    }
}