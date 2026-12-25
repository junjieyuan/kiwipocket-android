package pro.junjie.kiwipocket.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 实例的数据库实体。[encryptedApiKey] 为 Keystore 主密钥加密后的密文，明文永不落盘。
 */
@Entity(tableName = "instances")
data class InstanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val veid: String,
    @ColumnInfo(name = "encrypted_api_key") val encryptedApiKey: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)