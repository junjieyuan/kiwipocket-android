package pro.junjie.kiwipocket.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.ResponseBody
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import pro.junjie.kiwipocket.data.remote.api.KiwiVmApi
import pro.junjie.kiwipocket.data.remote.dto.AbuseActionDto
import pro.junjie.kiwipocket.data.remote.dto.AuditLogDto
import pro.junjie.kiwipocket.data.remote.dto.AvailableOsDto
import pro.junjie.kiwipocket.data.remote.dto.KiwiVmResponse
import pro.junjie.kiwipocket.data.remote.dto.GetPolicyViolationsDto
import pro.junjie.kiwipocket.data.remote.dto.GetSuspensionDetailsDto
import pro.junjie.kiwipocket.data.remote.dto.Ipv6AddDto
import pro.junjie.kiwipocket.data.remote.dto.IsoActionDto
import pro.junjie.kiwipocket.data.remote.dto.NetworkActionDto
import pro.junjie.kiwipocket.data.remote.dto.PrivateIpAssignDto
import pro.junjie.kiwipocket.data.remote.dto.PrivateIpAvailableDto
import pro.junjie.kiwipocket.data.remote.dto.RateLimitStatusDto
import pro.junjie.kiwipocket.data.remote.dto.RawUsageStatsDto
import pro.junjie.kiwipocket.data.remote.dto.PowerActionDto
import pro.junjie.kiwipocket.data.remote.dto.ReinstallOsDto
import pro.junjie.kiwipocket.data.remote.dto.ResetRootPasswordDto
import pro.junjie.kiwipocket.data.remote.dto.ServiceInfoDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotActionDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotCreateDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotExportDto
import pro.junjie.kiwipocket.data.remote.dto.SnapshotListDto
import pro.junjie.kiwipocket.data.remote.dto.BackupListDto
import pro.junjie.kiwipocket.data.remote.dto.CloneFromExternalServerDto
import pro.junjie.kiwipocket.data.remote.dto.GetMigrationLocationsDto
import pro.junjie.kiwipocket.data.remote.dto.GetNotificationPreferencesDto
import pro.junjie.kiwipocket.data.remote.dto.MigrateStartDto
import pro.junjie.kiwipocket.data.remote.dto.SetNotificationPreferencesDto
import pro.junjie.kiwipocket.data.remote.dto.BasicShellCdDto
import pro.junjie.kiwipocket.data.remote.dto.BasicShellExecDto
import pro.junjie.kiwipocket.data.remote.dto.ShellScriptExecDto
import pro.junjie.kiwipocket.data.remote.dto.GetSshKeysDto
import pro.junjie.kiwipocket.data.remote.dto.UpdateSshKeysDto
import pro.junjie.kiwipocket.data.remote.mapper.toDomain
import pro.junjie.kiwipocket.domain.KiwiVmException
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.AvailableOsInfo
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationResult
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.domain.model.NotificationPreferences
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.Snapshot
import pro.junjie.kiwipocket.domain.model.ShellExecResult
import pro.junjie.kiwipocket.domain.model.SshKeysInfo
import pro.junjie.kiwipocket.domain.model.UsageStatPoint
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultVpsControlRepository @Inject constructor(
    private val instanceDao: InstanceDao,
    private val credentialCipher: CredentialCipher,
    private val kiwiVmApi: KiwiVmApi,
    private val json: Json,
) : VpsControlRepository {

    override suspend fun fetchServiceInfo(instanceId: Long, live: Boolean): ServiceInfo {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                if (live) kiwiVmApi.getLiveServiceInfo(veid, apiKey)
                else kiwiVmApi.getServiceInfo(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, ServiceInfoDto.serializer()).toDomain()
    }

    override suspend fun performPowerAction(instanceId: Long, action: PowerAction) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                when (action) {
                    PowerAction.START -> kiwiVmApi.start(veid, apiKey)
                    PowerAction.STOP -> kiwiVmApi.stop(veid, apiKey)
                    PowerAction.RESTART -> kiwiVmApi.restart(veid, apiKey)
                    PowerAction.KILL -> kiwiVmApi.kill(veid, apiKey)
                }
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, PowerActionDto.serializer())
    }

    override suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getAvailableOS(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        val dto = parseBody(body, AvailableOsDto.serializer())
        return AvailableOsInfo(installed = dto.installed, templates = dto.templates)
    }

    override suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.reinstallOS(veid, apiKey, os)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // rootPassword 为敏感凭证：仅放入返回值由 UI 一次性展示，不记日志、不持久化。
        val dto = parseBody(body, ReinstallOsDto.serializer())
        return ReinstallResult(
            rootPassword = dto.rootPassword,
            sshPort = dto.sshPort,
            notificationEmail = dto.notificationEmail,
        )
    }

    override suspend fun fetchSshKeys(instanceId: Long): SshKeysInfo {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getSshKeys(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // 密钥属敏感凭证：仅放入返回值由 UI 一次性展示/复制，不记日志、不持久化。
        val dto = parseBody(body, GetSshKeysDto.serializer())
        return SshKeysInfo(
            veidKeys = dto.sshKeysVeid,
            userKeys = dto.sshKeysUser,
            preferredKeys = dto.sshKeysPreferred,
            shortenedVeidKeys = dto.shortenedSshKeysVeid,
            shortenedUserKeys = dto.shortenedSshKeysUser,
            shortenedPreferredKeys = dto.shortenedSshKeysPreferred,
        )
    }

    override suspend fun updateSshKeys(instanceId: Long, sshKeys: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.updateSshKeys(veid, apiKey, sshKeys)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, UpdateSshKeysDto.serializer())
    }

    override suspend fun resetRootPassword(instanceId: Long): String {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.resetRootPassword(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // 新密码为敏感凭证：仅放入返回值由 UI 一次性展示，不记日志、不持久化。
        val dto = parseBody(body, ResetRootPasswordDto.serializer())
        return dto.password ?: throw KiwiVmException(dto.error, "服务端未返回新密码")
    }

    override suspend fun fetchRawUsageStats(instanceId: Long): List<UsageStatPoint> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getRawUsageStats(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, RawUsageStatsDto.serializer()).toDomain()
    }

    override suspend fun fetchAuditLog(instanceId: Long): List<AuditLogEntry> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getAuditLog(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, AuditLogDto.serializer()).toDomain()
    }

    override suspend fun fetchSuspensionDetails(instanceId: Long): SuspensionDetails {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getSuspensionDetails(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, GetSuspensionDetailsDto.serializer()).toDomain()
    }

    override suspend fun fetchPolicyViolations(instanceId: Long): List<PolicyViolation> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getPolicyViolations(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, GetPolicyViolationsDto.serializer()).toDomain()
    }

    override suspend fun unsuspend(instanceId: Long, recordId: Long) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.unsuspend(veid, apiKey, recordId)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, AbuseActionDto.serializer())
    }

    override suspend fun resolvePolicyViolation(instanceId: Long, recordId: Long) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.resolvePolicyViolation(veid, apiKey, recordId)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, AbuseActionDto.serializer())
    }

    override suspend fun fetchRateLimitStatus(instanceId: Long): RateLimitStatus {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getRateLimitStatus(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, RateLimitStatusDto.serializer()).toDomain()
    }

    override suspend fun setHostname(instanceId: Long, hostname: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.setHostname(veid, apiKey, hostname)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, NetworkActionDto.serializer())
    }

    override suspend fun setPtr(instanceId: Long, ip: String, ptr: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.setPTR(veid, apiKey, ip, ptr)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, NetworkActionDto.serializer())
    }

    override suspend fun addIpv6(instanceId: Long): String {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.ipv6Add(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        val dto = parseBody(body, Ipv6AddDto.serializer())
        return dto.assignedSubnet ?: throw KiwiVmException(dto.error, "服务端未返回新分配的 IPv6 子网")
    }

    override suspend fun deleteIpv6(instanceId: Long, subnet: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.ipv6Delete(veid, apiKey, subnet)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, NetworkActionDto.serializer())
    }

    override suspend fun fetchAvailablePrivateIps(instanceId: Long): List<String> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.privateIpGetAvailableIps(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, PrivateIpAvailableDto.serializer()).availableIps
    }

    override suspend fun assignPrivateIp(instanceId: Long, ip: String?): List<String> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.privateIpAssign(veid, apiKey, ip)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, PrivateIpAssignDto.serializer()).assignedIps
    }

    override suspend fun deletePrivateIp(instanceId: Long, ip: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.privateIpDelete(veid, apiKey, ip)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, NetworkActionDto.serializer())
    }

    override suspend fun fetchSnapshots(instanceId: Long): List<Snapshot> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotList(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, SnapshotListDto.serializer()).toDomain(json)
    }

    override suspend fun createSnapshot(instanceId: Long, description: String?) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotCreate(veid, apiKey, description)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SnapshotCreateDto.serializer())
    }

    override suspend fun deleteSnapshot(instanceId: Long, fileName: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotDelete(veid, apiKey, fileName)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SnapshotActionDto.serializer())
    }

    override suspend fun restoreSnapshot(instanceId: Long, fileName: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotRestore(veid, apiKey, fileName)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SnapshotActionDto.serializer())
    }

    override suspend fun toggleSnapshotSticky(instanceId: Long, fileName: String, sticky: Boolean) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotToggleSticky(veid, apiKey, fileName, if (sticky) 1 else 0)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SnapshotActionDto.serializer())
    }

    override suspend fun exportSnapshot(instanceId: Long, fileName: String): String {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotExport(veid, apiKey, fileName)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // 导出 token 属敏感信息：仅放入返回值由 UI 一次性展示，不记日志、不持久化。
        val dto = parseBody(body, SnapshotExportDto.serializer())
        return dto.token ?: throw KiwiVmException(dto.error, "服务端未返回导出 token")
    }

    override suspend fun importSnapshot(instanceId: Long, sourceVeid: String, sourceToken: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.snapshotImport(veid, apiKey, sourceVeid, sourceToken)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SnapshotActionDto.serializer())
    }

    override suspend fun fetchBackups(instanceId: Long): List<Backup> {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.backupList(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, BackupListDto.serializer()).toDomain(json)
    }

    override suspend fun copyBackupToSnapshot(instanceId: Long, backupToken: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.backupCopyToSnapshot(veid, apiKey, backupToken)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SnapshotActionDto.serializer())
    }

    override suspend fun fetchNotificationPreferences(instanceId: Long): NotificationPreferences {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.getNotificationPreferences(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, GetNotificationPreferencesDto.serializer()).toDomain()
    }

    override suspend fun setNotificationPreferences(instanceId: Long, preferences: List<NotificationPreference>) {
        val (veid, apiKey) = requireCredentials(instanceId)
        // 服务端要求提交完整偏好列表：[{"preference_id":"<键>","state":1}, ...]。
        // 线上核实的偏好 ID 为字符串键（如 bandwidth-usage-alert-40），
        // 经 JsonPrimitive 序列化以正确转义。
        val jsonPreferences =
            preferences.joinToString(",", prefix = "[", postfix = "]") { preference ->
                """{"preference_id":${JsonPrimitive(preference.preferenceId)},"state":${if (preference.enabled) 1 else 0}}"""
            }
        val body =
            try {
                kiwiVmApi.setNotificationPreferences(veid, apiKey, jsonPreferences)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, SetNotificationPreferencesDto.serializer())
    }

    override suspend fun fetchMigrationLocations(instanceId: Long): MigrationInfo {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.migrateGetLocations(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        return parseBody(body, GetMigrationLocationsDto.serializer()).toDomain()
    }

    override suspend fun startMigration(instanceId: Long, location: String): MigrationResult {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.migrateStart(veid, apiKey, location)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        val dto = parseBody(body, MigrateStartDto.serializer())
        return MigrationResult(
            notificationEmail = dto.notificationEmail,
            newIps = dto.newIps,
        )
    }

    override suspend fun cloneFromExternalServer(instanceId: Long, ip: String, sshPort: Int, rootPassword: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.cloneFromExternalServer(veid, apiKey, ip, sshPort, rootPassword)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // rootPassword 为敏感凭证：仅经表单字段提交，由 MaskingHttpLogger 脱敏，不记日志、不持久化。
        parseBody(body, CloneFromExternalServerDto.serializer())
    }

    override suspend fun mountIso(instanceId: Long, iso: String) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.isoMount(veid, apiKey, iso)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, IsoActionDto.serializer())
    }

    override suspend fun unmountIso(instanceId: Long) {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.isoUnmount(veid, apiKey)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        parseBody(body, IsoActionDto.serializer())
    }

    override suspend fun execShellCommand(instanceId: Long, command: String): ShellExecResult {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.basicShellExec(veid, apiKey, command)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // 响应 error 为命令退出码而非 API 错误码：不走 parseBody 的错误码校验，
        // 非 0 退出码原样返回由终端 UI 展示。
        val dto = decodeBody(body, BasicShellExecDto.serializer())
        return ShellExecResult(exitCode = dto.exitCode, output = dto.output)
    }

    override suspend fun shellScriptExec(instanceId: Long, script: String): String {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.shellScriptExec(veid, apiKey, script)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        // fire-and-forget：脚本异步执行，仅回传日志文件名；设计上无输出读取途径。
        val dto = parseBody(body, ShellScriptExecDto.serializer())
        return dto.log ?: throw KiwiVmException(dto.error, "服务端未返回日志文件名")
    }

    override suspend fun shellCd(instanceId: Long, currentDir: String, newDir: String): String {
        val (veid, apiKey) = requireCredentials(instanceId)
        val body =
            try {
                kiwiVmApi.basicShellCd(veid, apiKey, currentDir, newDir)
            } catch (e: IOException) {
                throw KiwiVmException(null, "网络请求失败，请检查连接", e)
            }
        val dto = parseBody(body, BasicShellCdDto.serializer())
        return dto.pwd ?: throw KiwiVmException(dto.error, "服务端未返回 pwd")
    }

    /** 解析响应体为 DTO；仅解析失败时抛出 [KiwiVmException]，不校验 error 码。 */
    private fun <T> decodeBody(body: ResponseBody, deserializer: DeserializationStrategy<T>): T {
        val text = body.use { it.string() }
        return try {
            json.decodeFromString(deserializer, text)
        } catch (e: SerializationException) {
            // 附上响应体片段便于定位服务端字段漂移；响应体不含凭证，可安全展示
            throw KiwiVmException(
                null,
                "解析服务端响应失败（${deserializer.descriptor.serialName}）：${text.snippetForError()}",
                e,
            )
        }
    }

    /** 解析响应体并校验服务端错误码；解析失败或 error 非 0 时抛出 [KiwiVmException]。 */
    private fun <T : KiwiVmResponse> parseBody(body: ResponseBody, deserializer: DeserializationStrategy<T>): T {
        val dto = decodeBody(body, deserializer)
        if (dto.error != 0) {
            throw KiwiVmException(dto.error, dto.message)
        }
        return dto
    }

    /** 提取响应体片段用于错误展示：折叠空白并截断，避免横幅过长。 */
    private fun String.snippetForError(limit: Int = 160): String {
        val collapsed = replace(Regex("\\s+"), " ").trim()
        return if (collapsed.length <= limit) collapsed else collapsed.take(limit) + "…"
    }

    /**
     * 读取 [veid] 并解密 `api_key`。凭证只在本函数作用域内存在，绝不向上传递或写入日志。
     */
    // 解密为同步 Keystore/AES 操作（IPC 到系统服务），调度到 IO 线程，避免阻塞主线程
    private suspend fun requireCredentials(instanceId: Long): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val entity =
                instanceDao.getById(instanceId)
                    ?: throw KiwiVmException(null, "实例不存在（id=$instanceId）")
            val apiKey =
                runCatching { credentialCipher.decrypt(entity.encryptedApiKey) }.getOrNull()
                    ?: throw KiwiVmException(null, "凭证解密失败，可能需要重新配置该实例")
            entity.veid to apiKey
        }
}