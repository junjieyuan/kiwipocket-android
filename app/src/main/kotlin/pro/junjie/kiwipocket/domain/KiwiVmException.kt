package pro.junjie.kiwipocket.domain

/**
 * KiwiVM API 调用失败的统一异常。
 *
 * @param errorCode 服务端返回的 `error` 字段（0 表示成功，非 0 为各类错误）。
 * @param message 服务端返回的 `message`（可能为 null）。
 */
class KiwiVmException(
    val errorCode: Int?,
    message: String?,
    cause: Throwable? = null,
) : Exception(buildMessage(errorCode, message), cause) {

    private companion object {
        fun buildMessage(errorCode: Int?, message: String?): String = when {
            !message.isNullOrBlank() -> message
            errorCode != null -> "KiwiVM API 错误（错误码 $errorCode）"
            else -> "KiwiVM API 调用失败"
        }
    }
}