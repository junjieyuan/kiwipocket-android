package pro.junjie.kiwipocket.domain.repository

import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.AvailableOsInfo
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationResult
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.domain.model.NotificationPreferences
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.ShellExecResult
import pro.junjie.kiwipocket.domain.model.Snapshot
import pro.junjie.kiwipocket.domain.model.SshKeysInfo
import pro.junjie.kiwipocket.domain.model.UsageStatPoint

/**
 * 对实例发起 KiwiVM API 请求。凭证仅在本层内部解密使用，绝不向上传递或写入日志。
 *
 * @throws pro.junjie.kiwipocket.domain.KiwiVmException 当 API 返回错误或凭证不可用时。
 */
interface VpsControlRepository {

    /**
     * 获取实例服务信息。
     *
     * @param live true 时使用实时接口 getLiveServiceInfo（会查询底层宿主机，开销较大）。
     */
    suspend fun fetchServiceInfo(instanceId: Long, live: Boolean = false): ServiceInfo

    /** 执行电源操作（启动 / 停止 / 重启 / 强制关机）。 */
    suspend fun performPowerAction(instanceId: Long, action: PowerAction)

    /** 获取可用操作系统列表。 */
    suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo

    /** 重装操作系统（[os] 需来自 [fetchAvailableOs] 的模板列表）。 */
    suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult

    // ---------- 以下为凭证管理接口 ----------

    /** 获取 SSH 密钥（VEID 级 / 账户级 / 实例级）。 */
    suspend fun fetchSshKeys(instanceId: Long): SshKeysInfo

    /**
     * 更新实例级（per-VM）SSH 密钥。覆盖账单门户设置，并在此后重装时写入 authorized_keys。
     */
    suspend fun updateSshKeys(instanceId: Long, sshKeys: String)

    /**
     * 重置 root 密码，返回新生成的密码。
     *
     * 安全说明：返回值属敏感凭证，仅由 UI 一次性展示，不记日志、不持久化。
     */
    suspend fun resetRootPassword(instanceId: Long): String

    // ---------- 以下为统计与日志接口 ----------

    /** 获取详细用量统计（采样点按时间升序）。 */
    suspend fun fetchRawUsageStats(instanceId: Long): List<UsageStatPoint>

    /** 获取审计日志（按时间倒序，最新在前）。 */
    suspend fun fetchAuditLog(instanceId: Long): List<AuditLogEntry>

    // ---------- 以下为滥用与暂停处理接口 ----------

    /** 获取暂停（滥用）详情。 */
    suspend fun fetchSuspensionDetails(instanceId: Long): SuspensionDetails

    /** 获取待处理的政策违规记录。 */
    suspend fun fetchPolicyViolations(instanceId: Long): List<PolicyViolation>

    /** 清除指定滥用记录并尝试恢复 VPS（[recordId] 来自 [fetchSuspensionDetails]）。 */
    suspend fun unsuspend(instanceId: Long, recordId: Long)

    /** 将指定违规标记为已处理（[recordId] 来自 [fetchPolicyViolations]）。 */
    suspend fun resolvePolicyViolation(instanceId: Long, recordId: Long)

    /** 获取 API 速率限制状态。 */
    suspend fun fetchRateLimitStatus(instanceId: Long): RateLimitStatus

    // ---------- 以下为网络设置接口 ----------

    /** 设置主机名。 */
    suspend fun setHostname(instanceId: Long, hostname: String)

    /** 为指定 IP 设置 rDNS（PTR）记录。 */
    suspend fun setPtr(instanceId: Long, ip: String, ptr: String)

    /** 分配新的 IPv6 /64 子网，返回子网地址。 */
    suspend fun addIpv6(instanceId: Long): String

    /** 释放指定 IPv6 /64 子网。 */
    suspend fun deleteIpv6(instanceId: Long, subnet: String)

    /** 获取可分配的私有 IP 列表。 */
    suspend fun fetchAvailablePrivateIps(instanceId: Long): List<String>

    /**
     * 分配私有 IP，返回成功分配的 IP 列表。
     *
     * @param ip 指定 IP；为 null 时由服务端随机分配。
     */
    suspend fun assignPrivateIp(instanceId: Long, ip: String?): List<String>

    /** 删除指定私有 IP。 */
    suspend fun deletePrivateIp(instanceId: Long, ip: String)

    // ---------- 以下为快照与备份接口 ----------

    /** 获取快照列表。 */
    suspend fun fetchSnapshots(instanceId: Long): List<Snapshot>

    /**
     * 创建快照。快照异步生成，完成后通过邮件通知。
     *
     * @param description 可选描述。
     */
    suspend fun createSnapshot(instanceId: Long, description: String?)

    /** 删除指定快照。 */
    suspend fun deleteSnapshot(instanceId: Long, fileName: String)

    /** 从指定快照恢复（**覆盖全部数据**，不可撤销）。 */
    suspend fun restoreSnapshot(instanceId: Long, fileName: String)

    /** 切换快照 sticky 状态（true = 永不清理）。 */
    suspend fun toggleSnapshotSticky(instanceId: Long, fileName: String, sticky: Boolean)

    /**
     * 导出快照，返回用于跨实例传输的 token。
     *
     * 安全说明：token 仅由 UI 一次性展示供复制，不记日志、不持久化。
     */
    suspend fun exportSnapshot(instanceId: Long, fileName: String): String

    /**
     * 从另一实例导入快照。
     *
     * @param sourceVeid 来源实例的 veid。
     * @param sourceToken 来源实例上 export 获得的 token。
     */
    suspend fun importSnapshot(instanceId: Long, sourceVeid: String, sourceToken: String)

    /** 获取自动备份列表。 */
    suspend fun fetchBackups(instanceId: Long): List<Backup>

    /** 将自动备份转为可恢复快照。 */
    suspend fun copyBackupToSnapshot(instanceId: Long, backupToken: String)

    // ---------- 以下为通知设置接口 ----------

    /** 获取邮件通知偏好及接收邮箱。 */
    suspend fun fetchNotificationPreferences(instanceId: Long): NotificationPreferences

    /**
     * 提交完整的通知偏好列表（服务端按提交内容整体覆盖）。
     *
     * @param preferences 更新后的完整偏好列表（未列出的项保持服务端现状）。
     */
    suspend fun setNotificationPreferences(instanceId: Long, preferences: List<NotificationPreference>)

    // ---------- 以下为迁移接口 ----------

    /** 获取可迁移地点列表及当前地点。 */
    suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo

    /**
     * 启动迁移到指定地点（**所有 IPv4 会被替换**）。
     *
     * @param location 目标地点代码（来自 [fetchMigrationLocations]）。
     */
    suspend fun startMigration(instanceId: Long, location: String): MigrationResult

    /**
     * 从远程服务器克隆到本实例（**仅 OVZ**；**本实例全部数据会被覆盖**，不可撤销）。
     *
     * @param ip 远程服务器 IP。
     * @param sshPort 远程服务器 SSH 端口。
     * @param rootPassword 远程服务器 root 密码（敏感凭证：仅经表单字段提交并脱敏记日志，不持久化）。
     */
    suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String)

    // ---------- 以下为 ISO 镜像接口 ----------

    /**
     * 设置启动镜像；调用后须完全关机再重启才会从镜像启动。
     *
     * @param iso ISO 镜像路径 / 名称（KiwiVM 未提供列表接口，由用户输入）。
     */
    suspend fun mountIso(instanceId: Long, iso: String)

    /** 移除启动镜像，恢复从主存储启动。 */
    suspend fun unmountIso(instanceId: Long)

    // ---------- 以下为基础 Shell 接口 ----------

    /**
     * 执行单条命令（basicShell/exec）。
     *
     * 单条命令同步执行，无会话与交互式 TTY；响应 `error` 为命令退出码而非
     * API 错误码，故非 0 退出码**不抛异常**，原样通过 [ShellExecResult] 返回供 UI 展示。
     */
    suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult

    /**
     * 在 VPS 上执行 Shell 脚本（shellScript/exec，**异步**，fire-and-forget）。
     *
     * 提交后立即返回；该接口设计上不提供输出读取途径，仅回传日志文件名供展示。
     *
     * @return 输出日志文件名。
     */
    suspend fun shellScriptExec(instanceId: Long, script: String): String

    /**
     * 切换 Shell 工作目录（basicShell/cd），返回切换后的工作目录（pwd）。
     *
     * @param currentDir 当前记录的工作目录；未知时传空串，由服务端按默认目录处理。
     */
    suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String
}