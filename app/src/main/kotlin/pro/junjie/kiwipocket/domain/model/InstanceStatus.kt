package pro.junjie.kiwipocket.domain.model

/** 实例的运行状态。 */
enum class InstanceStatus {
    RUNNING,
    STOPPED,

    /** 已被服务商暂停（suspended 或存在未处理的 policy violation）。 */
    SUSPENDED,
    UNKNOWN,
}