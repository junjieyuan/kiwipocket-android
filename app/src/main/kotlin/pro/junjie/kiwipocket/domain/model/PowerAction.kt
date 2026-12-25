package pro.junjie.kiwipocket.domain.model

/** 可对实例执行的电源操作。 */
enum class PowerAction {
    START,
    STOP,
    RESTART,

    /** 强制关机（kill）：仅限实例卡死时使用，未保存数据会丢失。 */
    KILL,
}