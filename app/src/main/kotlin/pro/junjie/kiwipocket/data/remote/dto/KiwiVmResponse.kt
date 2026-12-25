package pro.junjie.kiwipocket.data.remote.dto

/**
 * 所有 KiwiVM API 响应的公共接口。
 *
 * `error` 为 0 表示成功，非 0 为各类错误码；`message` 为服务端返回的错误描述。
 */
interface KiwiVmResponse {
    val error: Int
    val message: String?
}