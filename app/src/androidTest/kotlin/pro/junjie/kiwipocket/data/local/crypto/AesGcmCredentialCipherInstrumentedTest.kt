package pro.junjie.kiwipocket.data.local.crypto

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 在真实 Android Keystore 上验证 [AesGcmCredentialCipher]。
 *
 * 本地单元测试使用软件密钥的 fake provider，无法覆盖 Keystore2 对新系统
 * 「拒绝调用方提供 IV」的行为限制（曾导致添加实例保存时闪退），
 * 故加密往返必须在真机/模拟器上验证。
 */
@RunWith(AndroidJUnit4::class)
class AesGcmCredentialCipherInstrumentedTest {

    private fun newCipher(): AesGcmCredentialCipher {
        // 确保 InstrumentationRegistry 可用（AndroidJUnit4 依赖）
        InstrumentationRegistry.getInstrumentation()
        return AesGcmCredentialCipher(AndroidKeystoreMasterKeyProvider())
    }

    @Test
    fun encryptDecryptRoundTrip() {
        val cipher = newCipher()
        val plaintext = "synthetic-api-key-0123456789"
        val encrypted = cipher.encrypt(plaintext)
        assertEquals(plaintext, cipher.decrypt(encrypted))
    }

    @Test
    fun encryptProducesDifferentCiphertextForSamePlaintext() {
        // 每次加密使用不同 IV，密文不应相同
        val cipher = newCipher()
        val plaintext = "same-input"
        assertEquals(false, cipher.encrypt(plaintext) == cipher.encrypt(plaintext))
    }

    @Test
    fun decryptTamperedCiphertextThrows() {
        val cipher = newCipher()
        val encrypted = cipher.encrypt("sensitive")
        val bytes = android.util.Base64.decode(encrypted, android.util.Base64.NO_WRAP)
        // 篡改密文最后一个字节，GCM 认证标签校验应失败
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val tampered = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        assertThrows(Exception::class.java) { cipher.decrypt(tampered) }
    }

    @Test
    fun ciphertextLayoutIsIvPlusPayload() {
        // IV 长度固定 12 字节，密文至少包含 IV + GCM tag(16)
        val cipher = newCipher()
        val encrypted = cipher.encrypt("x")
        val decoded = android.util.Base64.decode(encrypted, android.util.Base64.NO_WRAP)
        assertEquals(true, decoded.size >= 12 + 16)
    }
}