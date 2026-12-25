package pro.junjie.kiwipocket.domain.repository

import kotlinx.coroutines.flow.Flow
import pro.junjie.kiwipocket.domain.model.VpsInstance

/**
 * 实例的增删改查。凭证加密存储，上层永不接触明文 `api_key`。
 */
interface InstanceRepository {

    /** 响应式地观察全部实例。 */
    val instances: Flow<List<VpsInstance>>

    suspend fun getInstance(id: Long): VpsInstance?

    /** 新增实例，返回新实例 id。[apiKey] 会被加密后落盘。 */
    suspend fun addInstance(nickname: String, veid: String, apiKey: String): Long

    /** 更新实例资料。[apiKey] 为 null 时保留原凭证不变。 */
    suspend fun updateInstance(id: Long, nickname: String, veid: String, apiKey: String?)

    suspend fun deleteInstance(id: Long)
}