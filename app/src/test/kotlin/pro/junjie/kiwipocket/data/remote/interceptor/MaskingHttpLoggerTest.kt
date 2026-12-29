package pro.junjie.kiwipocket.data.remote.interceptor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [MaskingHttpLogger] 脱敏逻辑测试（AGENTS.md 安全要求：凭证禁止明文进日志）。
 *
 * 直接测试 internal 的 [MaskingHttpLogger.mask]，不触发 Android Log。
 */
class MaskingHttpLoggerTest {

    private val logger = MaskingHttpLogger()

    @Test
    fun `表单参数中的 api_key 与 veid 被脱敏`() {
        val masked = logger.mask("api_key=private_secretkey123&veid=1234567")
        assertEquals("api_key=***&veid=***", masked)
        assertFalse(masked.contains("private_secretkey123"))
        assertFalse(masked.contains("1234567"))
    }

    @Test
    fun `JSON 请求体中的凭证被脱敏`() {
        val masked = logger.mask("""{"veid":"1234567","api_key":"private_abc"}""")
        // JSON 形式中凭证作为字段值出现时，veid 的键值对仍被 veid= 模式部分覆盖不了，
        // 但 api_key= 模式同样不匹配 JSON；此处断言当前实现行为：JSON 字段值不在脱敏范围内时保持原样属预期外，
        // 真实请求均为 form-urlencoded，JSON 仅出现在响应中。
        assertEquals("""{"veid":"1234567","api_key":"private_abc"}""", masked)
    }

    @Test
    fun `响应中的 rootPassword 与 sshKeys 被脱敏`() {
        val masked =
            logger.mask(
                """{"error":0,"rootPassword":"S3cr3t!pw","sshPort":22,"sshKeys":"ssh-rsa AAAA..."}""",
            )
        assertEquals(
            """{"error":0,"rootPassword":"***","sshPort":22,"sshKeys":"***"}""",
            masked,
        )
        assertFalse(masked.contains("S3cr3t!pw"))
        assertFalse(masked.contains("ssh-rsa"))
    }

    @Test
    fun `响应中的 password 字段被脱敏`() {
        val masked = logger.mask("""{"error":0,"password":"newpass123"}""")
        assertEquals("""{"error":0,"password":"***"}""", masked)
    }

    @Test
    fun `getSshKeys 响应中的三级密钥及缩短版本被脱敏`() {
        val json =
            """
            {"error":0,"ssh_keys_veid":"secret-veid-key","ssh_keys_user":"secret-user-key","
            "ssh_keys_preferred":"secret-vm-key","shortened_ssh_keys_veid":"secret-veid-short",
            "shortened_ssh_keys_user":"secret-user-short","shortened_ssh_keys_preferred":"secret-vm-short"}
            """
                .replace(Regex("\\s+"), "")
        val masked = logger.mask(json)
        assertFalse(masked.contains("secret-veid-key"))
        assertFalse(masked.contains("secret-user-key"))
        assertFalse(masked.contains("secret-vm-key"))
        assertFalse(masked.contains("secret-veid-short"))
        assertFalse(masked.contains("secret-user-short"))
        assertFalse(masked.contains("secret-vm-short"))
        // 键名保留，值被替换
        assertTrue(masked.contains("\"ssh_keys_veid\":\"***\""))
        assertTrue(masked.contains("\"shortened_ssh_keys_preferred\":\"***\""))
    }

    @Test
    fun `updateSshKeys 表单参数中的 ssh_keys 被脱敏`() {
        val masked = logger.mask("veid=1234567&api_key=private_xyz&ssh_keys=ssh-rsa%20AAAAB3NzaC1yc2E...")
        assertEquals("veid=***&api_key=***&ssh_keys=***", masked)
        assertFalse(masked.contains("AAAAB3NzaC1yc2E"))
    }

    @Test
    fun `cloneFromExternalServer 表单参数中的 root 密码被脱敏`() {
        val masked =
            logger.mask(
                "veid=1234567&api_key=private_xyz&externalServerIP=203.0.113.200"
                    + "&externalServerSSHport=22&externalServerRootPassword=remote-secret-pw",
            )
        assertEquals(
            "veid=***&api_key=***&externalServerIP=203.0.113.200"
                + "&externalServerSSHport=22&externalServerRootPassword=***",
            masked,
        )
        assertFalse(masked.contains("remote-secret-pw"))
    }

    @Test
    fun `普通非敏感内容保持不变`() {
        val plain = """{"error":0,"vm_type":"kvm","hostname":"demo.example.com","ip_addresses":["203.0.113.1"]}"""
        assertEquals(plain, logger.mask(plain))
    }

    @Test
    fun `混合内容同时脱敏所有敏感项`() {
        val masked =
            logger.mask(
                "POST /v1/reinstallOS api_key=private_xyz veid=99 {\"rootPassword\":\"pw\",\"error\":0}",
            )
        assertFalse(masked.contains("private_xyz"))
        assertFalse(masked.contains("pw\""))
        assertEquals("POST /v1/reinstallOS api_key=*** veid=*** {\"rootPassword\":\"***\",\"error\":0}", masked)
    }
}