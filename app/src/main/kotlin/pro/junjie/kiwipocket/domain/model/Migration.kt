package pro.junjie.kiwipocket.domain.model

/**
 * 可迁移的目标地点（对应 KiwiVM migrate/getLocations 的地点项）。
 *
 * @param code 地点代码（migrate/start 时使用）。
 * @param description 地点描述。
 * @param transferMultiplier 数据传输倍率（迁移流量按此倍率计入配额）。
 */
data class MigrationLocation(
    val code: String,
    val description: String? = null,
    val transferMultiplier: Double? = null,
)

/**
 * 迁移信息（对应 KiwiVM migrate/getLocations）。
 *
 * @param currentLocation 当前所在地点代码。
 * @param locations 可选的目标地点列表。
 */
data class MigrationInfo(
    val currentLocation: String? = null,
    val locations: List<MigrationLocation> = emptyList(),
)

/**
 * 迁移启动结果（对应 KiwiVM migrate/start）。
 *
 * @param notificationEmail 迁移完成后的通知邮箱。
 * @param newIps 迁移后的新 IP 列表（所有 IPv4 会被替换）。
 */
data class MigrationResult(
    val notificationEmail: String? = null,
    val newIps: List<String> = emptyList(),
)