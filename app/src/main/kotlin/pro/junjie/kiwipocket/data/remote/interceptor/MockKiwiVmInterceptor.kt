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
                path.endsWith("getLiveServiceInfo") -> liveServiceInfoJson()
                path.endsWith("getServiceInfo") -> serviceInfoJson()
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

    /** getServiceInfo 演示响应（无 ve_status / load_average / mem_available_kb）。 */
    private fun serviceInfoJson(): String =
        """
        {
          "error": 0,
          "vm_type": "kvm",
          "hostname": "demo-vps",
          "plan_monthly_data": 1073741824000,
          "monthly_data_multiplier": 1,
          "plan_ram": 1073741824,
          "plan_disk": 21474836480,
          "data_counter": 32212254720,
          "data_next_reset": 1767225600,
          "ip_addresses": ["198.51.100.100", "2001:db8::1"],
          "suspended": false,
          "policy_violation": false
        }
        """.trimIndent()

    /** getLiveServiceInfo 演示响应（含实时字段，字段名与真实响应一致）。 */
    private fun liveServiceInfoJson(): String =
        """
        {
          "error": 0,
          "vm_type": "kvm",
          "hostname": "demo-vps",
          "plan_monthly_data": 1073741824000,
          "monthly_data_multiplier": 1,
          "plan_ram": 1073741824,
          "plan_disk": 21474836480,
          "data_counter": 32212254720,
          "data_next_reset": 1767225600,
          "ip_addresses": ["198.51.100.100", "2001:db8::1"],
          "suspended": false,
          "policy_violation": false,
          "ve_status": "running",
          "load_average": "0.42 0.35 0.30 1/203 78947",
          "mem_available_kb": 701940,
          "ve_used_disk_space_b": 4453625856,
          "ve_disk_quota_gb": "20",
          "ssh_port": 22,
          "live_hostname": "demo-vps"
        }
        """.trimIndent()

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}