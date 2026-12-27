package pro.junjie.kiwipocket.data.remote.mapper

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import pro.junjie.kiwipocket.data.remote.dto.GetMigrationLocationsDto
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationLocation

/**
 * 将迁移地点 DTO 映射为领域模型。
 *
 * descriptions / dataTransferMultipliers 兼容两种容器形态：
 * 以地点代码为键的对象，或按 locations 顺序排列的数组；无法识别时对应字段为 null。
 */
fun GetMigrationLocationsDto.toDomain(): MigrationInfo =
    MigrationInfo(
        currentLocation = currentLocation,
        locations =
            locations.map { code ->
                MigrationLocation(
                    code = code,
                    description = describeAt(descriptions, code, locations.indexOf(code)),
                    transferMultiplier = multiplierAt(dataTransferMultipliers, code, locations.indexOf(code)),
                )
            },
    )

/** 从对象或数组形态中取地点描述；均不匹配时返回 null。 */
private fun describeAt(element: JsonElement?, code: String, index: Int): String? =
    when (element) {
        is JsonObject -> element[code]?.jsonPrimitive?.contentOrNull
        is JsonArray -> element.getOrNull(index)?.jsonPrimitive?.contentOrNull
        else -> null
    }

/** 从对象或数组形态中取数据传输倍率；均不匹配时返回 null。 */
private fun multiplierAt(element: JsonElement?, code: String, index: Int): Double? =
    when (element) {
        is JsonObject -> element[code]?.jsonPrimitive?.doubleOrNull
        is JsonArray -> element.getOrNull(index)?.jsonPrimitive?.doubleOrNull
        else -> null
    }