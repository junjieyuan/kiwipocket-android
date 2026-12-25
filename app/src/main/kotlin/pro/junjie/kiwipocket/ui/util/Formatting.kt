package pro.junjie.kiwipocket.ui.util

import pro.junjie.kiwipocket.domain.model.LoadAverage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 界面格式化工具。 */
object Formatting {

    private val byteUnits = listOf("B", "KiB", "MiB", "GiB", "TiB", "PiB")

    /** 将字节数格式化为人类可读的二进制单位（如 30.0 GiB）。 */
    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0) return "—"
        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= 1024.0 && unitIndex < byteUnits.lastIndex) {
            value /= 1024.0
            unitIndex++
        }
        return String.format(Locale.getDefault(), "%.1f %s", value, byteUnits[unitIndex])
    }

    /** 将 Unix 秒时间戳格式化为本地日期（yyyy-MM-dd）。 */
    fun formatDate(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0) return "—"
        return dateFormat.format(Date(epochSeconds * 1000))
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /** 计算已用 / 配额的比例（0f..1f），配额无效时返回 null。 */
    fun usageRatio(used: Long?, quota: Long?): Float? {
        if (used == null || quota == null || quota <= 0) return null
        return (used.toDouble() / quota.toDouble()).coerceIn(0.0, 1.0).toFloat()
    }

    /** 将负载均值格式化为「1 分钟 / 5 分钟 / 15 分钟」，缺失字段显示占位符。 */
    fun formatLoadAverage(load: LoadAverage): String =
        listOf(load.load1, load.load5, load.load15)
            .joinToString(" / ") { value ->
                value?.let { String.format(Locale.getDefault(), "%.2f", it) } ?: "—"
            }
}