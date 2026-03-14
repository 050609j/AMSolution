package com.amsolution.di

import android.content.Context
import com.amsolution.BuildConfig
import com.amsolution.data.repository.AlgorithmRepository
import com.amsolution.data.repository.MarketRepository
import com.amsolution.engine.backtest.HistoricalDataRepository
import com.amsolution.engine.block.AccountDataProvider
import com.amsolution.engine.block.ActionExecutor
import com.amsolution.engine.block.FinanceDataProvider
import com.amsolution.engine.nlp.NLPService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG)
                HttpLoggingInterceptor.Level.BODY
            else
                HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @Named("anthropic_api_key")
    fun provideAnthropicApiKey(): String = BuildConfig.ANTHROPIC_API_KEY

    @Provides
    @Singleton
    @Named("finance_api_key")
    fun provideFinanceApiKey(): String = BuildConfig.FINANCE_API_KEY

    @Provides
    @Singleton
    fun provideNLPService(
        okHttpClient: OkHttpClient,
        @Named("anthropic_api_key") apiKey: String
    ): NLPService = NLPService(okHttpClient, apiKey)

    // 아래 바인딩들은 실제 구현체로 교체 필요
    // 현재는 Mock 구현체 사용

    @Provides
    @Singleton
    fun provideFinanceDataProvider(): FinanceDataProvider =
        MockFinanceDataProvider()

    @Provides
    @Singleton
    fun provideAccountDataProvider(): AccountDataProvider =
        MockAccountDataProvider()

    @Provides
    @Singleton
    fun provideActionExecutor(): ActionExecutor =
        MockActionExecutor()

    @Provides
    @Singleton
    fun provideAlgorithmRepository(
        @ApplicationContext context: Context
    ): AlgorithmRepository = MockAlgorithmRepository()

    @Provides
    @Singleton
    fun provideMarketRepository(): MarketRepository = MockMarketRepository()

    @Provides
    @Singleton
    fun provideHistoricalDataRepository(): HistoricalDataRepository =
        MockHistoricalDataRepository()
}
