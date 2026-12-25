package pro.junjie.kiwipocket.domain.repository

import pro.junjie.kiwipocket.domain.model.AvailableOsInfo
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.domain.model.ServiceInfo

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

    /** 执行电源操作（启动 / 停止 / 重启）。 */
    suspend fun performPowerAction(instanceId: Long, action: PowerAction)

    // ---------- 以下为预留接口（尚未接入 UI） ----------

    /**
     * 强制关机（kill）。仅用于实例卡死无法 stop 的场景，未保存数据会丢失。
     */
    suspend fun forceStop(instanceId: Long)

    /** 获取可用操作系统列表。 */
    suspend fun fetchAvailableOs(instanceId: Long): AvailableOsInfo

    /** 重装操作系统（[os] 需来自 [fetchAvailableOs] 的模板列表）。 */
    suspend fun reinstallOs(instanceId: Long, os: String): ReinstallResult
}