package pro.junjie.kiwipocket.data.remote.interceptor

import android.util.Log
import okhttp3.logging.HttpLoggingInterceptor
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 对敏感凭证脱敏的日志输出：把请求 / 响应中的 `api_key`、`veid`，以及
 * reinstallOS 响应中的 `rootPassword` / `password` / `ssh_keys` 等敏感值替换为 `***`，
 * 防止凭证以明文形式出现在日志中（AGENTS.md 安全要求）。
 */
@Singleton
class MaskingHttpLogger @Inject constructor() : HttpLoggingInterceptor.Logger {

    override fun log(message: String) {
        Log.d(TAG, mask(message))
    }

    /** 脱敏逻辑（internal 以便单元测试直接验证，不经过 Android Log）。 */
    internal fun mask(message: String): String =
        JSON_SECRET_PATTERN.matcher(
            VEID_PATTERN.matcher(API_KEY_PATTERN.matcher(message).replaceAll("api_key=***"))
                .replaceAll("veid=***"),
        ).replaceAll("\"$1\":\"***\"")

    private companion object {
        const val TAG = "KiwiVM-Network"
        val API_KEY_PATTERN: Pattern = Pattern.compile("api_key=[^&\\s\"}]+")
        val VEID_PATTERN: Pattern = Pattern.compile("veid=[^&\\s\"}]+")

        /** JSON 响应体中的敏感字段，如 reinstallOS 返回的 rootPassword。 */
        val JSON_SECRET_PATTERN: Pattern =
            Pattern.compile("\"(rootPassword|password|sshKeys|ssh_keys)\":\"[^\"]*\"")
    }
}