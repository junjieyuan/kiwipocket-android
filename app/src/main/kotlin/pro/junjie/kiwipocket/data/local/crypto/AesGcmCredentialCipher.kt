package pro.junjie.kiwipocket.data.local.crypto

import android.util.Base64
import java.security.InvalidAlgorithmParameterException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

/**
 * 基于 AES-256-GCM 的 [CredentialCipher] 实现，使用 [MasterKeyProvider] 提供的 Keystore 主密钥。
 *
 * 每次加密使用随机 12 字节 IV，密文格式为 `Base64(IV || 密文 || GCM 认证标签)`。
 * GCM 的认证标签能检测密文是否被篡改。
 *
 * 兼容性说明：较新的 Android（Keystore2 安全补丁后）拒绝为 AES-GCM 密钥传入
 * 调用方提供的 IV（InvalidAlgorithmParameterException: Caller-provided IV not permitted），
 * 此时改为让 Keystore 自行生成 IV 并回读，两种路径产出的密文格式一致。
 */
class AesGcmCredentialCipher @Inject constructor(
    private val masterKeyProvider: MasterKeyProvider,
) : CredentialCipher {

    private val random = SecureRandom()

    override fun encrypt(plaintext: String): String {
        val key = masterKeyProvider.getOrCreateMasterKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv =
            try {
                val randomIv = ByteArray(IV_LENGTH_BYTES).also { random.nextBytes(it) }
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, randomIv))
                randomIv
            } catch (e: InvalidAlgorithmParameterException) {
                // 新系统 Keystore 拒绝调用方 IV：由其生成并回读
                cipher.init(Cipher.ENCRYPT_MODE, key)
                cipher.iv ?: throw e
            }
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + ciphertext, Base64.NO_WRAP)
    }

    override fun decrypt(ciphertext: String): String {
        val decoded = Base64.decode(ciphertext, Base64.NO_WRAP)
        val iv = decoded.copyOfRange(0, IV_LENGTH_BYTES)
        val encrypted = decoded.copyOfRange(IV_LENGTH_BYTES, decoded.size)
        val cipher =
            Cipher.getInstance(TRANSFORMATION).apply {
                init(
                    Cipher.DECRYPT_MODE,
                    masterKeyProvider.getOrCreateMasterKey(),
                    GCMParameterSpec(TAG_LENGTH_BITS, iv),
                )
            }
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH_BYTES = 12
        const val TAG_LENGTH_BITS = 128
    }
}