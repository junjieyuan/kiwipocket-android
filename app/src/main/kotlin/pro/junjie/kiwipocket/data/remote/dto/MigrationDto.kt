package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * 迁移相关 DTO。
 *
 * 官方文档对 descriptions / dataTransferMultipliers 的容器形态描述较简略
 * （不同实现可能报告为以地点代码为键的对象，或按顺序排列的数组），
 * 这里以 [JsonElement] 原样接收，由 mapper 兼容两种形态归一。
 */

/** migrate/getLocations 的响应 DTO。 */
@Serializable
data class GetMigrationLocationsDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 当前所在地点代码。 */
    @SerialName("currentLocation") val currentLocation: String? = null,
    /** 可选地点代码列表。 */
    @SerialName("locations") val locations: List<String> = emptyList(),
    /** 地点描述；对象（地点代码 → 描述）或数组（按 locations 顺序）形态均兼容。 */
    @SerialName("descriptions") val descriptions: JsonElement? = null,
    /** 数据传输倍率；对象（地点代码 → 倍率）或数组（按 locations 顺序）形态均兼容。 */
    @SerialName("dataTransferMultipliers") val dataTransferMultipliers: JsonElement? = null,
) : KiwiVmResponse

/** cloneFromExternalServer 的响应 DTO（仅 OVZ；官方文档未列出额外返回字段）。 */
@Serializable
data class CloneFromExternalServerDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse

/** migrate/start 的响应 DTO（迁移异步执行，完成后通过邮件通知）。 */
@Serializable
data class MigrateStartDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** 迁移完成后的通知邮箱。 */
    @SerialName("notificationEmail") val notificationEmail: String? = null,
    /** 迁移后的新 IP 列表（所有 IPv4 会被替换）。 */
    @SerialName("newIps") val newIps: List<String> = emptyList(),
) : KiwiVmResponse