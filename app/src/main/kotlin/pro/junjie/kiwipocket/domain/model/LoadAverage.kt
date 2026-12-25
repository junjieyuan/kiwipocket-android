package pro.junjie.kiwipocket.domain.model

/**
 * 系统负载均值：由 Linux loadavg 字符串的前三个字段解析而来。
 *
 * loadavg 完整格式为「1 分钟负载 5 分钟负载 15 分钟负载 运行进程数/总进程数 最近 PID」，
 * 如 "0.11 0.10 0.14 1/203 78947"；KiwiVM 实时接口原样返回该字符串，进程数与 PID
 * 对负载判断无意义，解析时丢弃。负载值无单位，数值约等于 CPU 核心数时表示满载。
 *
 * @param load1 1 分钟负载均值，字段无效时为 null。
 * @param load5 5 分钟负载均值，字段无效时为 null。
 * @param load15 15 分钟负载均值，字段无效时为 null。
 */
data class LoadAverage(
    val load1: Float?,
    val load5: Float?,
    val load15: Float?,
) {
    companion object {
        private val WHITESPACE = Regex("\\s+")

        /**
         * 宽松解析 loadavg 字符串：取前三个空白分隔字段，单个字段解析失败为 null；
         * 三个字段均无效（或入参为空）时返回 null。
         */
        fun parse(raw: String?): LoadAverage? {
            if (raw.isNullOrBlank()) return null
            val fields = raw.trim().split(WHITESPACE).take(3)
            val load1 = fields.getOrNull(0)?.toFloatOrNull()
            val load5 = fields.getOrNull(1)?.toFloatOrNull()
            val load15 = fields.getOrNull(2)?.toFloatOrNull()
            if (load1 == null && load5 == null && load15 == null) return null
            return LoadAverage(load1, load5, load15)
        }
    }
}