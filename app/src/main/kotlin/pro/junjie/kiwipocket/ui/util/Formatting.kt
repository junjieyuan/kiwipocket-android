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

    /** 将 Unix 秒时间戳格式化为本地日期时间（MM-dd HH:mm），用于统计采样点与审计日志。 */
    fun formatDateTime(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0) return "—"
        return dateTimeFormat.format(Date(epochSeconds * 1000))
    }

    /** 将百分比数值格式化为 "xx.x%"（如 CPU 使用率）。 */
    fun formatPercent(value: Double): String = String.format(Locale.getDefault(), "%.1f%%", value)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    /** 计算已用 / 配额的比例（0f..1f），配额无效时返回 null。 */
    fun usageRatio(used: Long?, quota: Long?): Float? {
        if (used == null || quota == null || quota <= 0) return null
        return (used.toDouble() / quota.toDouble()).coerceIn(0.0, 1.0).toFloat()
    }

    /**
     * 将负载均值格式化为带时间窗标签的形式，如「1m 0.42 / 5m 0.35 / 15m 0.30」，
     * 避免只显示三个数字难以对应时间窗；缺失字段显示占位符。
     */
    fun formatLoadAverage(load: LoadAverage): String =
        listOf(
            load.load1 to "1m",
            load.load5 to "5m",
            load.load15 to "15m",
        ).joinToString(" / ") { (value, window) ->
            value?.let { "$window ${String.format(Locale.getDefault(), "%.2f", it)}" } ?: "—"
        }

    /** 格式化单个时间窗的负载均值（如「1m 0.18」）。 */
    fun formatLoadWindow(window: String, value: Float?): String =
        value?.let { "$window ${String.format(Locale.getDefault(), "%.2f", it)}" } ?: "$window —"
}