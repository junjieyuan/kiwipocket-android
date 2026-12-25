package pro.junjie.kiwipocket.data.local.crypto

import javax.crypto.SecretKey

/**
 * 提供用于加密实例凭证的主密钥。主密钥保存在 Android Keystore 中，不可导出。
 */
interface MasterKeyProvider {

    /** 返回已存在的主密钥；首次使用时生成。 */
    fun getOrCreateMasterKey(): SecretKey
}