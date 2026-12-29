package pro.junjie.kiwipocket

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** 实例列表（首页）。 */
@Serializable data object InstanceList : NavKey

/** 实例详情页。 */
@Serializable data class InstanceDetail(val instanceId: Long) : NavKey

/** 添加实例页。 */
@Serializable data object AddInstance : NavKey

/** 编辑实例页（复用添加页表单）。 */
@Serializable data class EditInstance(val instanceId: Long) : NavKey

/** 重装系统页。 */
@Serializable data class ReinstallInstance(val instanceId: Long) : NavKey

/** 凭证管理页（SSH 密钥 / root 密码）。 */
@Serializable data class Credentials(val instanceId: Long) : NavKey

/** 统计页（详细用量 / 审计日志）。 */
@Serializable data class Stats(val instanceId: Long) : NavKey

/** 滥用与暂停处理页。 */
@Serializable data class Abuse(val instanceId: Long) : NavKey

/** 网络设置页（主机名 / rDNS / IPv6 / 私有 IP）。 */
@Serializable data class Network(val instanceId: Long) : NavKey

/** 快照与备份页。 */
@Serializable data class Snapshots(val instanceId: Long) : NavKey

/** 通知设置页（邮件通知偏好）。 */
@Serializable data class Notifications(val instanceId: Long) : NavKey

/** 迁移页（更换数据中心）。 */
@Serializable data class Migration(val instanceId: Long) : NavKey

/** ISO 镜像页（挂载 / 卸载启动镜像）。 */
@Serializable data class Iso(val instanceId: Long) : NavKey

/** 终端页（basicShell 命令控制台）。 */
@Serializable data class Terminal(val instanceId: Long) : NavKey