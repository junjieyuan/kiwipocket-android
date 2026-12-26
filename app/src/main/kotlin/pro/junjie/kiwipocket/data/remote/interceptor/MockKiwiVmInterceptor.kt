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
                path.endsWith("getAvailableOS") -> availableOsJson()
                path.endsWith("reinstallOS") -> reinstallOsJson()
                path.endsWith("resetRootPassword") -> resetRootPasswordJson()
                path.endsWith("getSshKeys") -> sshKeysJson()
                path.endsWith("updateSshKeys") -> """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("getRawUsageStats") -> rawUsageStatsJson()
                path.endsWith("getAuditLog") -> auditLogJson()
                path.endsWith("getSuspensionDetails") -> suspensionDetailsJson()
                path.endsWith("getPolicyViolations") -> policyViolationsJson()
                path.endsWith("getRateLimitStatus") -> rateLimitStatusJson()
                path.endsWith("unsuspend") || path.endsWith("resolvePolicyViolation") ->
                    """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("setHostname") || path.endsWith("setPTR") ->
                    """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("ipv6/add") -> """{"error":0,"assigned_subnet":"2001:db8:1::/64"}"""
                path.endsWith("ipv6/delete") -> """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("privateIp/getAvailableIps") ->
                    """{"error":0,"available_ips":["10.0.0.3","10.0.0.4","10.0.0.5"]}"""
                path.endsWith("privateIp/assign") -> """{"error":0,"assigned_ips":["10.0.0.3"]}"""
                path.endsWith("privateIp/delete") -> """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("/start") || path.endsWith("/stop") || path.endsWith("/restart") ||
                    path.endsWith("/kill") -> """{"error":0,"message":"OK (mock)"}"""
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
          "private_ip_addresses": ["10.0.0.2"],
          "ptr": {"198.51.100.100": "demo-vps.example.com"},
          "plan_max_ipv6s": 2,
          "plan_private_network_available": true,
          "location_private_network_available": true,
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
          "private_ip_addresses": ["10.0.0.2"],
          "ptr": {"198.51.100.100": "demo-vps.example.com"},
          "plan_max_ipv6s": 2,
          "plan_private_network_available": true,
          "location_private_network_available": true,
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

    /** getAvailableOS 演示响应。 */
    private fun availableOsJson(): String =
        """
        {
          "error": 0,
          "installed": "almalinux-10-x86_64",
          "templates": ["almalinux-10-x86_64", "debian-12", "ubuntu-24.04"]
        }
        """.trimIndent()

    /** reinstallOS 演示响应（mock 生成的假密码，非真实凭证）。 */
    private fun reinstallOsJson(): String =
        """
        {
          "error": 0,
          "message": "OK (mock)",
          "rootPassword": "mock-generated-password",
          "sshPort": 22,
          "notificationEmail": "demo@example.com"
        }
        """.trimIndent()

    /** resetRootPassword 演示响应（mock 生成的假密码，非真实凭证）。 */
    private fun resetRootPasswordJson(): String =
        """{"error": 0, "message": "OK (mock)", "password": "mock-new-password"}"""

    /** getSshKeys 演示响应（假密钥，仅用于演示展示与复制）。 */
    private fun sshKeysJson(): String =
        """
        {
          "error": 0,
          "ssh_keys_veid": "ssh-rsa AAAAB3NzaC1yc2EAAAMockVeidKey demo@account",
          "ssh_keys_user": "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIMockUserKey demo@laptop",
          "ssh_keys_preferred": "ssh-rsa AAAAB3NzaC1yc2EAAAMockVmKey root@demo-vps",
          "shortened_ssh_keys_veid": "ssh-rsa AAAAB3…",
          "shortened_ssh_keys_user": "ssh-ed25519 AAAAC3…",
          "shortened_ssh_keys_preferred": "ssh-rsa AAAAB3…"
        }
        """.trimIndent()

    /** getRawUsageStats 演示响应：24 个小时采样点（字段名与真实响应一致）。 */
    private fun rawUsageStatsJson(): String {
        val baseTimestamp = 1_767_139_200L // 演示用固定时间戳，避免 mock 输出随运行时间变化
        val points =
            (0 until 24).joinToString(",") { i ->
                """{"timestamp":${baseTimestamp + i * 3600},"cpu_usage":${5 + (i * 7) % 55},"network_in_bytes":${104_857_600 + i * 1_048_576},"network_out_bytes":${52_428_800 + i * 524_288},"disk_read_bytes":10485760,"disk_write_bytes":5242880}"""
            }
        return """{"error":0,"vm_type":"kvm","data":[$points]}"""
    }

    /** getAuditLog 演示响应（使用 log 键，与 Swift 客户端核实的结构一致）。 */
    private fun auditLogJson(): String =
        """
        {
          "error": 0,
          "log": [
            {"timestamp": 1767222000, "type": "power", "ip": "198.51.100.100", "details": "Instance restarted via KiwiVM"},
            {"timestamp": 1767139200, "type": "reinstall", "details": "OS reinstalled: debian-12"},
            {"timestamp": 1767052800, "type": "power", "ip": "198.51.100.100", "details": "Instance started via KiwiVM"}
          ]
        }
        """.trimIndent()

    /** getSuspensionDetails 演示响应：1 条可 API 解除的暂停记录 + 投诉文本。 */
    private fun suspensionDetailsJson(): String =
        """
        {
          "error": 0,
          "suspension_count": 1,
          "total_abuse_points": 10,
          "max_abuse_points": 50,
          "suspensions": [
            {"record_id": 101, "flag": "spam", "is_soft": 1, "evidence_record_id": 201, "abuse_points": 10}
          ],
          "evidence": {"201": "Spam complaint details from the abuse team (mock)."}
        }
        """.trimIndent()

    /** getPolicyViolations 演示响应：1 条可 API 标记的违规记录。 */
    private fun policyViolationsJson(): String =
        """
        {
          "error": 0,
          "total_abuse_points": 10,
          "max_abuse_points": 50,
          "policy_violations": [
            {
              "record_id": 301,
              "timestamp": 1767139200,
              "suspend_at": 1767312000,
              "flag": "phishing",
              "is_soft": 1,
              "abuse_points": 20,
              "evidence_data": "Phishing report details (mock)."
            }
          ]
        }
        """.trimIndent()

    /** getRateLimitStatus 演示响应。 */
    private fun rateLimitStatusJson(): String =
        """{"error": 0, "remaining_points_15min": 90, "remaining_points_24h": 850}"""

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}