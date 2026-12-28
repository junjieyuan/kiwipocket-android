package pro.junjie.kiwipocket.domain.model

/**
 * 单个快照（对应 KiwiVM snapshot/list 的数组项）。
 *
 * @param fileName 快照文件名（删除 / 恢复 / 置顶 / 导出时使用）。
 * @param os 快照所属操作系统模板。
 * @param description 创建时填写的描述。
 * @param sizeBytes 快照大小（压缩后字节数）。
 * @param uncompressedBytes 未压缩大小（字节；线上实测存在，暂无 UI 用途）。
 * @param md5 校验和。
 * @param sticky true = 永不清理。
 * @param purgesInDays 距自动清理的剩余天数（mapper 由 purgesIn 秒数向上取整换算；
 *   sticky 快照无此限制）。
 * @param downloadLink HTTP 下载链接。
 * @param downloadLinkSsl HTTPS 下载链接。
 */
data class Snapshot(
    val fileName: String,
    val os: String? = null,
    val description: String? = null,
    val sizeBytes: Long? = null,
    val uncompressedBytes: Long? = null,
    val md5: String? = null,
    val sticky: Boolean = false,
    val purgesInDays: Int? = null,
    val downloadLink: String? = null,
    val downloadLinkSsl: String? = null,
)

/**
 * 单个自动备份（对应 KiwiVM backup/list 的数组项）。
 *
 * @param backupToken 备份 token（转为快照时使用）。
 * @param sizeBytes 备份大小（字节）。
 * @param os 备份所属操作系统模板。
 * @param md5 校验和。
 * @param timestampEpochSeconds 创建时间（UNIX 秒）。
 */
data class Backup(
    val backupToken: String,
    val sizeBytes: Long? = null,
    val os: String? = null,
    val md5: String? = null,
    val timestampEpochSeconds: Long? = null,
)