package pro.junjie.kiwipocket.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * getSshKeys 的响应 DTO。
 *
 * 安全说明：SSH 密钥属于敏感凭证（[sshKeys*] 系列字段），严禁写入日志或持久化存储；
 * `shortened_*` 为服务端提供的视觉缩短展示版本，仅用于界面显示。
 */
@Serializable
data class GetSshKeysDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
    /** VEID 级密钥（账单门户按 VEID 设置）。 */
    @SerialName("ssh_keys_veid") val sshKeysVeid: String? = null,
    /** 账户级密钥（账单门户按账户设置）。 */
    @SerialName("ssh_keys_user") val sshKeysUser: String? = null,
    /** 实例级密钥（per-VM，始终优先于账户级密钥；重装时写入 authorized_keys）。 */
    @SerialName("ssh_keys_preferred") val sshKeysPreferred: String? = null,
    @SerialName("shortened_ssh_keys_veid") val shortenedSshKeysVeid: String? = null,
    @SerialName("shortened_ssh_keys_user") val shortenedSshKeysUser: String? = null,
    @SerialName("shortened_ssh_keys_preferred") val shortenedSshKeysPreferred: String? = null,
) : KiwiVmResponse

/** updateSshKeys 的响应 DTO（仅关心成功与否）。 */
@Serializable
data class UpdateSshKeysDto(
    @SerialName("error") override val error: Int = 0,
    @SerialName("message") override val message: String? = null,
) : KiwiVmResponse