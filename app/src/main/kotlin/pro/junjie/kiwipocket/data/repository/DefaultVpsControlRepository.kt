package pro.junjie.kiwipocket.data.repository

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import pro.junjie.kiwipocket.data.remote.api.KiwiVmApi
import pro.junjie.kiwipocket.data.remote.dto.KiwiVmResponse
import pro.junjie.kiwipocket.data.remote.dto.PowerActionDto
import pro.junjie.kiwipocket.data.remote.dto.ServiceInfoDto
import pro.junjie.kiwipocket.data.remote.mapper.toDomain
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultVpsControlRepository @Inject constructor(
    private val instanceDao: InstanceDao,
    private val credentialCipher: CredentialCipher,
    private val kiwiVmApi: KiwiVmApi,
    private val json: Json,
) : VpsControlRepository {

    override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                if (live) kiwiVmApi.getLiveServiceInfo(veid, apiKey)
                else kiwiVmApi.getServiceInfo(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, ServiceInfoDto.serializer()).toDomain()
    }

    override suspend fun performPowerAction(instanceId: Long, action: PowerAction) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                when (action) {
                    PowerAction.START -> kiwiVmApi.start(veid, apiKey)
                    PowerAction.STOP -> kiwiVmApi.stop(veid, apiKey)
                    PowerAction.RESTART -> kiwiVmApi.restart(veid, apiKey)
                }
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, PowerActionDto.serializer())
    }

    /** 解析响应体并校验服务端错误码；解析失败或 error 非 0 时抛出 [KiwiVmException]。 */
    private fun <T : KiwiVmResponse> parseBody(body: ResponseBody, deserializer: DeserializationStrategy<T>): T {
        val text = body.use { it.string() }
        val dto =
            try {
                json.decodeFromString(deserializer, text)
            } catch (e: SerializationException) {
                throw KiwiVmException(null, "解析服务端响应失败", e)
            }
        if (dto.error != 0) {
            throw KiwiVmException(dto.error, dto.message)
        }
        return dto
    }

    /**
     * 读取 [veid] 并解密 `api_key`。凭证只在本函数作用域内存在，绝不向上传递或写入日志。
     */
    private suspend fun requireCredentials(instanceId: Long): Pair<String, String> {
        val entity =
            instanceDao.getById(instanceId)
                ?: throw KiwiVmException(null, "实例不存在（id=$instanceId）")
        val apiKey =
            runCatching { credentialCipher.decrypt(entity.encryptedApiKey) }.getOrNull()
                ?: throw KiwiVmException(null, "凭证解密失败，可能需要重新配置该实例")
        return entity.veid to apiKey
    }
}