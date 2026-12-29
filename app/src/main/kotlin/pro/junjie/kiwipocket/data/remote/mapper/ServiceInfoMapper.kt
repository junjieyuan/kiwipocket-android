package pro.junjie.kiwipocket.data.remote.mapper

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import pro.junjie.kiwipocket.data.remote.dto.ServiceInfoDto
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.LoadAverage
import pro.junjie.kiwipocket.domain.model.ServiceInfo

/** 将网络 DTO 映射为领域模型。 */
fun ServiceInfoDto.toDomain(): ServiceInfo {
    // 已用内存 = 总内存（plan_ram，字节） - 可用内存（mem_available_kb），两者均来自实时接口。
    val memoryUsedBytes =
        planRam?.let { total ->
            memAvailableKb?.let { available -> (total - available * 1024).coerceAtLeast(0) }
        }
    // KVM 返回 ve_status，OVZ 返回 vz_status（两者互斥，取非空者）。
    val liveStatus = veStatus ?: vzStatus
    return ServiceInfo(
        hostname = hostname,
        vmType = vmType,
        // 真实响应无 main_ip 字段，主 IP 为 ip_addresses 首项。
        mainIp = ipAddresses.firstOrNull(),
        ipAddresses = ipAddresses,
        privateIpAddresses = privateIpAddresses,
        ptrRecords = ptr,
        maxIpv6Count = planMaxIpv6s,
        privateNetworkSupported = planPrivateNetworkAvailable && locationPrivateNetworkAvailable,
        // 官方文档：data_counter / plan_monthly_data 需乘以 monthly_data_multiplier。
        dataUsedBytes = applyDataMultiplier(dataCounter),
        monthlyDataQuotaBytes = applyDataMultiplier(planMonthlyData),
        dataNextResetEpochSeconds = dataNextReset,
        // loadavg 字符串解析为结构化负载均值（丢弃末尾的进程数 / PID 字段）
        loadAverage = LoadAverage.parse(loadAverage),
        memoryTotalBytes = planRam,
        memoryUsedBytes = memoryUsedBytes,
        diskTotalBytes = planDisk,
        diskUsedBytes = veUsedDiskSpaceB,
        // 被暂停 / 存在违规时优先展示 SUSPENDED；否则按实时状态判断。
        // 文档取值为 Starting / Running / Stopped，线上实测为小写；大小写不敏感匹配，
        // "starting" 及非实时接口的 null 均归为 UNKNOWN。
        status =
            when {
                suspended || policyViolation -> InstanceStatus.SUSPENDED
                liveStatus.equals("running", ignoreCase = true) -> InstanceStatus.RUNNING
                liveStatus.equals("stopped", ignoreCase = true) -> InstanceStatus.STOPPED
                else -> InstanceStatus.UNKNOWN
            },
        // OVZ 专属字段（单位未核实，原样保留字符串，暂无 UI 用途）。
        vzQuota = vzQuota?.jsonPrimitive?.contentOrNull,
        // 限流标志线上形态为 1 或空字符串（未限流）：仅数字参与判断，空串/其他视为未知。
        cpuThrottled = (isCpuThrottled as? JsonPrimitive)?.intOrNull?.let { it != 0 },
        diskThrottled = (isDiskThrottled as? JsonPrimitive)?.intOrNull?.let { it != 0 },
    )
}

/** 按 monthly_data_multiplier（缺省 1.0）换算流量字节数。 */
private fun ServiceInfoDto.applyDataMultiplier(value: Long?): Long? {
    val multiplier = monthlyDataMultiplier ?: 1.0
    return value?.let { (it * multiplier).toLong() }
}