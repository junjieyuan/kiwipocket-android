package pro.junjie.kiwipocket.data.remote.interceptor

import android.util.Log
import okhttp3.logging.HttpLoggingInterceptor
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 对敏感凭证脱敏的日志输出：把请求 / 响应中的 `api_key`、`veid`、`ssh_keys`、
 * `externalServerRootPassword`，以及 reinstallOS / resetRootPassword 响应中的
 * `rootPassword` / `password`、getSshKeys 响应中的 `ssh_keys_*` / `shortened_ssh_keys_*`
 * 等敏感值替换为 `***`，防止凭证以明文形式出现在日志中（AGENTS.md 安全要求）。
 */
@Singleton
class MaskingHttpLogger @Inject constructor() : HttpLoggingInterceptor.Logger {

    override fun log(message: String) {
        Log.d(TAG, mask(message))
    }

    /** 脱敏逻辑（internal 以便单元测试直接验证，不经过 Android Log）。 */
    internal fun mask(message: String): String =
        JSON_SECRET_PATTERN.matcher(
            CLONE_PASSWORD_FIELD_PATTERN.matcher(
                SSH_KEYS_FIELD_PATTERN.matcher(
                    VEID_PATTERN.matcher(API_KEY_PATTERN.matcher(message).replaceAll("api_key=***"))
                        .replaceAll("veid=***"),
                ).replaceAll("ssh_keys=***"),
            ).replaceAll("externalServerRootPassword=***"),
        ).replaceAll("$1\"***\"")

    private companion object {
        const val TAG = "KiwiVM-Network"
        val API_KEY_PATTERN: Pattern = Pattern.compile("api_key=[^&\\s\"}]+")
        val VEID_PATTERN: Pattern = Pattern.compile("veid=[^&\\s\"}]+")

        /** updateSshKeys 等请求表单中的 SSH 密钥参数。 */
        val SSH_KEYS_FIELD_PATTERN: Pattern = Pattern.compile("ssh_keys=[^&\\s\"}]+")

        /** cloneFromExternalServer 请求表单中的远程服务器 root 密码参数。 */
        val CLONE_PASSWORD_FIELD_PATTERN: Pattern =
            Pattern.compile("externalServerRootPassword=[^&\\s\"}]+")

        /**
         * JSON 响应体中的敏感字段：字段名包含 rootPassword / password / sshKeys / ssh_keys
         * 及其前后缀变体（如 ssh_keys_veid、shortened_ssh_keys_user）均被脱敏。
         * 第一个捕获组为完整字段名（含引号），替换时保留键名只遮蔽值。
         */
        val JSON_SECRET_PATTERN: Pattern =
            Pattern.compile("(\"[A-Za-z0-9_]*(?:rootPassword|password|sshKeys|ssh_keys)[A-Za-z0-9_]*\":)\"[^\"]*\"")
    }
}