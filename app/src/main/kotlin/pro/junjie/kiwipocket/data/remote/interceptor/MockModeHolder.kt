package pro.junjie.kiwipocket.data.remote.interceptor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * mock 模式的内存开关。[enabled] 为 true 时，[MockKiwiVmInterceptor] 返回内置演示数据，
 * 不发起真实网络请求。
 *
 * 默认关闭：已有可用于联调的真实 VPS，应用应走真实接口。
 * 仅在无网络 / 演示场景下手动开启。后续会在设置项中与此开关联动，并持久化。
 */
@Singleton
class MockModeHolder @Inject constructor() {

    @Volatile
    var enabled: Boolean = false
}