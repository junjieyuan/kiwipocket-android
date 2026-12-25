package pro.junjie.kiwipocket.data.remote.interceptor

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 在 mock 模式启用时返回内置演示响应的 OkHttp 拦截器，使应用无需真实 VPS 即可完整开发与演示。
 *
 * 真实请求（[MockModeHolder.enabled] 为 false）会照常放行。
 */
@Singleton
class MockKiwiVmInterceptor @Inject constructor(
    private val mockMode: MockModeHolder,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        if (!mockMode.enabled) {
            return chain.proceed(chain.request())
        }
        val path = chain.request().url.encodedPath
        val body =
            when {
                path.endsWith("getServiceInfo") || path.endsWith("getLiveServiceInfo") -> serviceInfoJson()
                path.endsWith("/start") || path.endsWith("/stop") || path.endsWith("/restart") ->
                    """{"error":0,"message":"OK (mock)"}"""
                else -> """{"error":1,"message":"Unknown mock endpoint: $path"}"""
            }
        return Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK (mock)")
            .body(body.toResponseBody(JSON_MEDIA_TYPE))
            .build()
    }

    private fun serviceInfoJson(): String =
        """
        {
          "error": 0,
          "vm_type": "kvm",
          "hostname": "demo-vps",
          "node_ip": "198.51.100.7",
          "main_ip": "198.51.100.100",
          "plan_monthly_data": 1073741824000,
          "data_counter": 32212254720,
          "data_next_reset": 1767225600,
          "ip_addresses": ["198.51.100.100"],
          "load_average": 0.42
        }
        """.trimIndent()

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}