package pro.junjie.kiwipocket.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import pro.junjie.kiwipocket.BuildConfig
import pro.junjie.kiwipocket.data.remote.api.KiwiVmApi
import pro.junjie.kiwipocket.data.remote.interceptor.MockKiwiVmInterceptor
import pro.junjie.kiwipocket.data.remote.interceptor.MaskingHttpLogger
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttp(
        mockInterceptor: MockKiwiVmInterceptor,
        maskingLogger: MaskingHttpLogger,
    ): OkHttpClient {
        val loggingInterceptor =
            HttpLoggingInterceptor(maskingLogger).apply {
                // 仅 debug 构建输出请求 / 响应体；凭证始终经 MaskingHttpLogger 脱敏。
                level =
                    if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                    else HttpLoggingInterceptor.Level.BASIC
            }
        return OkHttpClient.Builder()
            // 官方文档：getLiveServiceInfo 可能耗时最长 15 秒，OkHttp 默认 10 秒读超时会不够。
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(mockInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .build()

    @Provides
    @Singleton
    fun provideKiwiVmApi(retrofit: Retrofit): KiwiVmApi = retrofit.create(KiwiVmApi::class.java)

    private const val BASE_URL = "https://api.64clouds.com/"
}