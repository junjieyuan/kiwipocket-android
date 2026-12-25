package pro.junjie.kiwipocket.data.local.crypto

/**
 * 对敏感凭证（如 `api_key`）进行加解密。密文以 Base64 编码，便于在数据库中存储。
 */
interface CredentialCipher {

    /** 加密明文，返回 Base64 编码的密文。 */
    fun encrypt(plaintext: String): String

    /** 解密密文，返回明文。 */
    fun decrypt(ciphertext: String): String
}