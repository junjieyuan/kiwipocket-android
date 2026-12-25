package pro.junjie.kiwipocket.data.remote.mapper

import pro.junjie.kiwipocket.data.remote.dto.ServiceInfoDto
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.ServiceInfo

/** 将网络 DTO 映射为领域模型。 */
fun ServiceInfoDto.toDomain(): ServiceInfo = ServiceInfo(
    hostname = hostname,
    vmType = vmType,
    mainIp = mainIp,
    dataUsedBytes = dataCounter,
    monthlyDataQuotaBytes = planMonthlyData,
    dataNextResetEpochSeconds = dataNextReset,
    loadAverage = loadAverage,
    // TODO(verify)：真实响应中的运行状态字段确认后，在此推导 RUNNING / STOPPED
    status = InstanceStatus.UNKNOWN,
)