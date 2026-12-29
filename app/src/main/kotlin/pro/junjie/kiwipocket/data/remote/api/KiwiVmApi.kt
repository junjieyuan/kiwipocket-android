package pro.junjie.kiwipocket.data.remote.api

import okhttp3.ResponseBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/**
 * KiwiVM API。
 *
 * 安全说明：`veid` 与 `api_key` 通过 POST + `application/x-www-form-urlencoded` 请求体提交，
 * 而非 URL 查询参数，避免凭证进入访问日志、进程树（ps）或 Referer 头。
 *
 * 响应统一返回 [ResponseBody]，由仓库层（DefaultVpsControlRepository）用 kotlinx.serialization
 * 解析为 DTO。这样无需引入额外的 Retrofit 转换器工厂依赖。
 */
interface KiwiVmApi {

    /** 轻量元数据（读取缓存的管理数据库，开销小）。 */
    @FormUrlEncoded
    @POST("v1/getServiceInfo")
    suspend fun getServiceInfo(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 实时信息（穿透查询底层宿主机，开销较大）。 */
    @FormUrlEncoded
    @POST("v1/getLiveServiceInfo")
    suspend fun getLiveServiceInfo(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    @FormUrlEncoded
    @POST("v1/start")
    suspend fun start(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    @FormUrlEncoded
    @POST("v1/stop")
    suspend fun stop(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    @FormUrlEncoded
    @POST("v1/restart")
    suspend fun restart(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    // ---------- 以下为产品范围扩展接口 ----------

    /**
     * 强制关机（kill）。
     *
     * 仅用于实例卡死、无法正常 stop 的场景，未保存数据会丢失，调用前需用户明确确认。
     * 已经由 PowerAction.KILL 接入电源操作区。
     */
    @FormUrlEncoded
    @POST("v1/kill")
    suspend fun kill(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 获取可用操作系统列表（installed + templates）。 */
    @FormUrlEncoded
    @POST("v1/getAvailableOS")
    suspend fun getAvailableOS(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /**
     * 重装操作系统。`os` 需来自 getAvailableOS 返回的模板列表。
     *
     * 响应中的 `rootPassword` 为敏感凭证，严禁写入日志（见 MaskingHttpLogger）。
     */
    @FormUrlEncoded
    @POST("v1/reinstallOS")
    suspend fun reinstallOS(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("os") os: String,
    ): ResponseBody

    // ---------- 以下为凭证管理接口 ----------

    /**
     * 重置 root 密码。
     *
     * 响应中的 `password` 为敏感凭证，严禁写入日志（见 MaskingHttpLogger），
     * 仅由 UI 一次性展示，不持久化。
     */
    @FormUrlEncoded
    @POST("v1/resetRootPassword")
    suspend fun resetRootPassword(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /**
     * 获取 SSH 密钥（VEID 级 / 账户级 / 实例级，及缩短展示版本）。
     *
     * 响应中的密钥字段同样经 MaskingHttpLogger 脱敏，不写入日志。
     */
    @FormUrlEncoded
    @POST("v1/getSshKeys")
    suspend fun getSshKeys(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /**
     * 更新实例级（per-VM）SSH 密钥。
     *
     * 覆盖账单门户设置的实例级密钥，并在此后重装系统时写入
     * `/root/.ssh/authorized_keys`。`sshKeys` 为敏感内容，经表单字段提交并脱敏记日志。
     */
    @FormUrlEncoded
    @POST("v1/updateSshKeys")
    suspend fun updateSshKeys(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("ssh_keys") sshKeys: String,
    ): ResponseBody

    // ---------- 以下为统计与日志接口 ----------

    /** 详细用量统计（同 KiwiVM 面板 Detailed Statistics）。 */
    @FormUrlEncoded
    @POST("v1/getRawUsageStats")
    suspend fun getRawUsageStats(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 审计日志（同 KiwiVM 面板 Audit Log）。 */
    @FormUrlEncoded
    @POST("v1/getAuditLog")
    suspend fun getAuditLog(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    // ---------- 以下为滥用与暂停处理接口 ----------

    /** 获取暂停（滥用）详情：暂停记录、滥用积分与投诉文本。 */
    @FormUrlEncoded
    @POST("v1/getSuspensionDetails")
    suspend fun getSuspensionDetails(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 获取待处理的政策违规记录。 */
    @FormUrlEncoded
    @POST("v1/getPolicyViolations")
    suspend fun getPolicyViolations(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 清除指定滥用记录并尝试恢复 VPS（仅 is_soft=1 的记录可操作）。 */
    @FormUrlEncoded
    @POST("v1/unsuspend")
    suspend fun unsuspend(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("record_id") recordId: Long,
    ): ResponseBody

    /** 将指定违规标记为已处理，避免被暂停。 */
    @FormUrlEncoded
    @POST("v1/resolvePolicyViolation")
    suspend fun resolvePolicyViolation(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("record_id") recordId: Long,
    ): ResponseBody

    /** 获取 API 速率限制状态（15 分钟 / 24 小时窗口剩余积分）。 */
    @FormUrlEncoded
    @POST("v1/getRateLimitStatus")
    suspend fun getRateLimitStatus(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    // ---------- 以下为网络设置接口 ----------

    /** 设置主机名。 */
    @FormUrlEncoded
    @POST("v1/setHostname")
    suspend fun setHostname(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("newHostname") newHostname: String,
    ): ResponseBody

    /** 为指定 IP 设置 rDNS（PTR）记录。 */
    @FormUrlEncoded
    @POST("v1/setPTR")
    suspend fun setPTR(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("ip") ip: String,
        @Field("ptr") ptr: String,
    ): ResponseBody

    /** 分配新的 IPv6 /64 子网。 */
    @FormUrlEncoded
    @POST("v1/ipv6/add")
    suspend fun ipv6Add(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 释放指定 IPv6 /64 子网。 */
    @FormUrlEncoded
    @POST("v1/ipv6/delete")
    suspend fun ipv6Delete(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("ip") ip: String,
    ): ResponseBody

    /** 获取可分配的私有 IP 列表。 */
    @FormUrlEncoded
    @POST("v1/privateIp/getAvailableIps")
    suspend fun privateIpGetAvailableIps(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 分配私有 IP；[ip] 为空时由服务端随机分配。 */
    @FormUrlEncoded
    @POST("v1/privateIp/assign")
    suspend fun privateIpAssign(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("ip") ip: String?,
    ): ResponseBody

    /** 删除指定私有 IP。 */
    @FormUrlEncoded
    @POST("v1/privateIp/delete")
    suspend fun privateIpDelete(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("ip") ip: String,
    ): ResponseBody

    // ---------- 以下为快照与备份接口 ----------

    /** 创建快照；[description] 可选。快照异步生成，完成后通过邮件通知。 */
    @FormUrlEncoded
    @POST("v1/snapshot/create")
    suspend fun snapshotCreate(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("description") description: String?,
    ): ResponseBody

    /** 获取快照列表。 */
    @FormUrlEncoded
    @POST("v1/snapshot/list")
    suspend fun snapshotList(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 删除指定快照。 */
    @FormUrlEncoded
    @POST("v1/snapshot/delete")
    suspend fun snapshotDelete(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("snapshot") snapshot: String,
    ): ResponseBody

    /**
     * 从指定快照恢复（**覆盖全部数据**，不可撤销，调用前需用户明确确认）。
     */
    @FormUrlEncoded
    @POST("v1/snapshot/restore")
    suspend fun snapshotRestore(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("snapshot") snapshot: String,
    ): ResponseBody

    /** 切换快照 sticky 状态；[sticky] 1 = 永不清理，0 = 允许自动清理。 */
    @FormUrlEncoded
    @POST("v1/snapshot/toggleSticky")
    suspend fun snapshotToggleSticky(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("snapshot") snapshot: String,
        @Field("sticky") sticky: Int,
    ): ResponseBody

    /** 导出快照，返回用于跨实例传输的 token。 */
    @FormUrlEncoded
    @POST("v1/snapshot/export")
    suspend fun snapshotExport(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("snapshot") snapshot: String,
    ): ResponseBody

    /**
     * 从另一实例导入快照（需先在该实例上 export 获得 token）。
     *
     * 请求仍以本实例凭证发出；[sourceVeid] / [sourceToken] 为来源实例信息，非本实例凭证。
     */
    @FormUrlEncoded
    @POST("v1/snapshot/import")
    suspend fun snapshotImport(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("sourceVeid") sourceVeid: String,
        @Field("sourceToken") sourceToken: String,
    ): ResponseBody

    /** 获取自动备份列表。 */
    @FormUrlEncoded
    @POST("v1/backup/list")
    suspend fun backupList(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /** 将自动备份转为可恢复快照。 */
    @FormUrlEncoded
    @POST("v1/backup/copyToSnapshot")
    suspend fun backupCopyToSnapshot(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("backupToken") backupToken: String,
    ): ResponseBody

    // ---------- 以下为通知设置接口 ----------

    /** 获取邮件通知偏好及接收邮箱。 */
    @FormUrlEncoded
    @POST("v1/kiwivm/getNotificationPreferences")
    suspend fun getNotificationPreferences(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /**
     * 更新邮件通知偏好。
     *
     * @param jsonPreferences JSON 数组字符串，如 `[{"preference_id":0,"state":1}]`，需提交完整偏好列表。
     */
    @FormUrlEncoded
    @POST("v1/kiwivm/setNotificationPreferences")
    suspend fun setNotificationPreferences(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("json_notification_preferences") jsonPreferences: String,
    ): ResponseBody

    // ---------- 以下为迁移接口 ----------

    /** 获取可迁移地点列表及当前地点。 */
    @FormUrlEncoded
    @POST("v1/migrate/getLocations")
    suspend fun migrateGetLocations(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    /**
     * 启动迁移到指定地点（**所有 IPv4 会被替换**，调用前需用户明确确认）。
     *
     * 迁移异步执行，完成后通过邮件通知；[location] 需来自 migrate/getLocations。
     */
    @FormUrlEncoded
    @POST("v1/migrate/start")
    suspend fun migrateStart(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("location") location: String,
    ): ResponseBody

    /**
     * 从远程服务器克隆到本实例（**仅 OVZ**；**本实例全部数据会被覆盖**，调用前需用户明确确认）。
     *
     * [externalServerRootPassword] 为敏感凭证：仅经表单字段提交并由 MaskingHttpLogger 脱敏，
     * 不写入日志、不持久化。
     */
    @FormUrlEncoded
    @POST("v1/cloneFromExternalServer")
    suspend fun cloneFromExternalServer(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("externalServerIP") externalServerIp: String,
        @Field("externalServerSSHport") externalServerSshPort: Int,
        @Field("externalServerRootPassword") externalServerRootPassword: String,
    ): ResponseBody

    // ---------- 以下为 ISO 镜像接口 ----------

    /**
     * 设置启动镜像；调用后须完全关机再重启才会从镜像启动。
     *
     * @param iso ISO 镜像路径 / 名称（KiwiVM 未提供列表接口，由用户输入）。
     */
    @FormUrlEncoded
    @POST("v1/iso/mount")
    suspend fun isoMount(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("iso") iso: String,
    ): ResponseBody

    /** 移除启动镜像，恢复从主存储启动。 */
    @FormUrlEncoded
    @POST("v1/iso/unmount")
    suspend fun isoUnmount(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
    ): ResponseBody

    // ---------- 以下为基础 Shell 接口 ----------

    /**
     * 执行单条命令（basicShell/exec）。
     *
     * 该接口为普通 REST 端点（并非网页专用），但形态上仅支持单条命令：
     * 无会话、无交互式 TTY、无流式输出。响应 `error` 为命令退出码，
     * `message` 为控制台输出。
     */
    @FormUrlEncoded
    @POST("v1/basicShell/exec")
    suspend fun basicShellExec(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("command") command: String,
    ): ResponseBody

    /**
     * 在 VPS 上执行 Shell 脚本（shellScript/exec，**异步**）。
     *
     * fire-and-forget 接口：提交后立即返回（`log` 为输出日志文件名），
     * 设计上不提供输出读取途径，适用于无需回显结果的一次性任务。
     */
    @FormUrlEncoded
    @POST("v1/shellScript/exec")
    suspend fun shellScriptExec(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("script") script: String,
    ): ResponseBody

    /** 切换 Shell 工作目录（basicShell/cd），返回切换后的工作目录 pwd。 */
    @FormUrlEncoded
    @POST("v1/basicShell/cd")
    suspend fun basicShellCd(
        @Field("veid") veid: String,
        @Field("api_key") apiKey: String,
        @Field("currentDir") currentDir: String,
        @Field("newDir") newDir: String,
    ): ResponseBody
}