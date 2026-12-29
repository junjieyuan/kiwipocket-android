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
                path.endsWith("snapshot/create") ->
                    """{"error":0,"message":"OK (mock)","notificationEmail":"demo@example.com"}"""
                path.endsWith("snapshot/list") -> snapshotListJson()
                path.endsWith("snapshot/delete") || path.endsWith("snapshot/restore") ||
                    path.endsWith("snapshot/toggleSticky") || path.endsWith("snapshot/import") ->
                    """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("snapshot/export") ->
                    """{"error":0,"message":"OK (mock)","token":"mock-export-token-8f3a1c"}"""
                path.endsWith("backup/list") -> backupListJson()
                path.endsWith("backup/copyToSnapshot") -> """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("getNotificationPreferences") -> notificationPreferencesJson()
                path.endsWith("setNotificationPreferences") -> """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("migrate/getLocations") -> migrationLocationsJson()
                path.endsWith("migrate/start") ->
                    """{"error":0,"message":"OK (mock)","notificationEmail":"demo@example.com","newIps":["203.0.113.50"]}"""
                path.endsWith("cloneFromExternalServer") -> """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("iso/mount") || path.endsWith("iso/unmount") ->
                    """{"error":0,"message":"OK (mock)"}"""
                path.endsWith("basicShell/exec") ->
                    """{"error":0,"message":"demo output (mock): command executed"}"""
                path.endsWith("basicShell/cd") -> """{"error":0,"pwd":"/root"}"""
                path.endsWith("shellScript/exec") ->
                    """{"error":0,"log":"shell-script-mock-8f3a1c.log"}"""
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

    /** getAuditLog 演示响应（使用线上核实的 log_entries / requestor_ipv4 / summary 形态，2026-12）。 */
    private fun auditLogJson(): String =
        """
        {
          "error": 0,
          "log_entries": [
            {"timestamp": 1767222000, "type": 111, "requestor_ipv4": 3325256804, "summary": "Control panel: successful login"},
            {"timestamp": 1767139200, "type": 33, "requestor_ipv4": 0, "summary": "API: instance restarted via KiwiVM"},
            {"timestamp": 1767052800, "type": 111, "requestor_ipv4": 3325256804, "summary": "Control panel: successful login with 2FA [new browser]"}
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

    /**
     * snapshot/list 演示响应：1 个普通快照 + 1 个 sticky 快照。
     *
     * 按线上实测形态（2026-12-28）：sticky 为布尔、purgesIn 单位为秒、
     * description 为 base64、size 为字符串、含 uncompressed 字段。
     */
    private fun snapshotListJson(): String =
        """
        {
          "error": 0,
          "snapshots": [
            {
              "fileName": "snapshot-2026-01-01_12-00-00.tar.gz",
              "os": "debian-12",
              "description": "6YeN6KOF5YmN5aSH5Lu9",
              "size": "3221225472",
              "md5": "0123456789abcdef0123456789abcdef",
              "sticky": false,
              "uncompressed": 21474836480,
              "purgesIn": 518400,
              "downloadLink": "http://example.invalid/snapshot.tar.gz",
              "downloadLinkSSL": "https://example.invalid/snapshot.tar.gz"
            },
            {
              "fileName": "snapshot-2025-12-01_08-00-00.tar.gz",
              "os": "ubuntu-24.04",
              "size": "2147483648",
              "md5": "fedcba9876543210fedcba9876543210",
              "sticky": true
            }
          ]
        }
        """.trimIndent()

    /**
     * getNotificationPreferences 演示响应：线上核实的嵌套对象形态
     * （分类 → 偏好 ID 键 → {friendly_description, is_enabled, ...}）。
     */
    private fun notificationPreferencesJson(): String =
        """
        {
          "error": 0,
          "notificationEmail": "demo@example.com",
          "email_preferences": {
            "Bandwidth Alerts": {
              "bandwidth-usage-alert-80": {
                "friendly_description": "Bandwidth usage alert at 80% threshold",
                "is_enabled": 1,
                "changed_timestamp": 1778378650,
                "s_value": ""
              },
              "bandwidth-usage-alert-100": {
                "friendly_description": "Bandwidth usage alert at 100% threshold",
                "is_enabled": 1,
                "changed_timestamp": 0,
                "s_value": ""
              }
            },
            "Security Notifications": {
              "security-successful-login": {
                "friendly_description": "Successful login to KiwiVM",
                "is_enabled": 1,
                "changed_timestamp": 1778378650,
                "s_value": ""
              },
              "security-2fa-disabled": {
                "friendly_description": "Two-factor authentication disabled",
                "is_enabled": 0,
                "changed_timestamp": 0,
                "s_value": ""
              }
            },
            "System Notifications": {
              "kiwivm-os-reload-completed": {
                "friendly_description": "OS reinstall completed",
                "is_enabled": 1,
                "changed_timestamp": 0,
                "s_value": ""
              }
            }
          }
        }
        """.trimIndent()

    /** migrate/getLocations 演示响应：descriptions / dataTransferMultipliers 为对象形态。 */
    private fun migrationLocationsJson(): String =
        """
        {
          "error": 0,
          "currentLocation": "USCA_2",
          "locations": ["USCA_2", "USCM_1", "EUSH_1"],
          "descriptions": {
            "USCA_2": "Los Angeles, CA (CN2 GIA)",
            "USCM_1": "Seattle, WA",
            "EUSH_1": "Salt Lake City, UT"
          },
          "dataTransferMultipliers": {"USCA_2": 1.0, "USCM_1": 1.0, "EUSH_1": 2.0}
        }
        """.trimIndent()

    /** backup/list 演示响应：线上核实的以 backupToken 为键的对象形态。 */
    private fun backupListJson(): String =
        """
        {
          "error": 0,
          "backups": {
            "mock-backup-token-1": {
              "size": 1073741824,
              "os": "debian-12",
              "md5": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
              "timestamp": 1767139200
            },
            "mock-backup-token-2": {
              "size": 2147483648,
              "os": "ubuntu-24.04",
              "md5": "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
              "timestamp": 1767744000
            }
          }
        }
        """.trimIndent()

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}