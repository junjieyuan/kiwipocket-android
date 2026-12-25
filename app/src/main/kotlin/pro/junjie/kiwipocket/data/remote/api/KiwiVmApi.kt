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
}