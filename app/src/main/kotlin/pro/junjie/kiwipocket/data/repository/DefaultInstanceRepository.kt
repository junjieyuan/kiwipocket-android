package pro.junjie.kiwipocket.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import pro.junjie.kiwipocket.data.local.db.InstanceEntity
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultInstanceRepository @Inject constructor(
    private val instanceDao: InstanceDao,
    private val credentialCipher: CredentialCipher,
) : InstanceRepository {

    override val instances: Flow<List<VpsInstance>> =
        instanceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getInstance(id: Long): VpsInstance? = instanceDao.getById(id)?.toDomain()

    // 加解密为同步 Keystore/AES 操作（IPC 到系统服务），统一调度到 IO 线程，避免阻塞主线程
    override suspend fun addInstance(nickname: String, veid: String, apiKey: String): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            instanceDao.insert(
                InstanceEntity(
                    nickname = nickname,
                    veid = veid,
                    encryptedApiKey = credentialCipher.encrypt(apiKey),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

    override suspend fun updateInstance(id: Long, nickname: String, veid: String, apiKey: String?) =
        withContext(Dispatchers.IO) {
            val existing = instanceDao.getById(id) ?: return@withContext
            instanceDao.update(
                existing.copy(
                    nickname = nickname,
                    veid = veid,
                    encryptedApiKey = apiKey?.let { credentialCipher.encrypt(it) } ?: existing.encryptedApiKey,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }

    override suspend fun deleteInstance(id: Long) {
        withContext(Dispatchers.IO) {
            instanceDao.getById(id)?.let { instanceDao.delete(it) }
        }
    }

    private fun InstanceEntity.toDomain() = VpsInstance(
        id = id,
        nickname = nickname,
        veid = veid,
        createdAt = createdAt,
    )
}