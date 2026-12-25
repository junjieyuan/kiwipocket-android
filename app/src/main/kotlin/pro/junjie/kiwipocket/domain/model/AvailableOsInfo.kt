package pro.junjie.kiwipocket.domain.model

/**
 * 可重装的操作系统信息（对应 KiwiVM getAvailableOS）。
 *
 * @param installed 当前已安装的操作系统模板名。
 * @param templates 可供重装的操作系统模板列表。
 */
data class AvailableOsInfo(
    val installed: String? = null,
    val templates: List<String> = emptyList(),
)