package com.alvarogg.bip.core.network.di

import com.alvarogg.bip.core.network.BuildConfig
import com.alvarogg.bip.core.network.EmtJson
import com.alvarogg.bip.core.network.api.EmtApi
import com.alvarogg.bip.core.network.api.EmtAuthApi
import com.alvarogg.bip.core.network.auth.EmtAuthInterceptor
import com.alvarogg.bip.core.network.auth.EmtCredentials
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import javax.inject.Singleton
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    private const val EMT_BASE_URL = "https://openapi.emtmadrid.es/"

    @Provides
    @Singleton
    fun emtCredentials(): EmtCredentials = EmtCredentials(
        clientId = BuildConfig.EMT_CLIENT_ID,
        passKey = BuildConfig.EMT_PASS_KEY,
    )

    @Provides
    fun timeSource(): TimeSource = TimeSource.Monotonic

    /** No auth interceptor (it would call itself) and no logging (the answer holds the token). */
    @Provides
    @Singleton
    fun emtAuthApi(): EmtAuthApi = Retrofit.Builder()
        .baseUrl(EMT_BASE_URL)
        .client(OkHttpClient())
        .build()
        .create()

    /**
     * The OkHttp client is built here rather than provided in the graph, so the token interceptor
     * can never end up on requests to other hosts.
     */
    @Provides
    @Singleton
    fun emtApi(authInterceptor: EmtAuthInterceptor): EmtApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .apply { if (BuildConfig.DEBUG) addInterceptor(debugLogging()) }
            .build()
        return Retrofit.Builder()
            .baseUrl(EMT_BASE_URL)
            .client(client)
            .addConverterFactory(EmtJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create()
    }

    private fun debugLogging() = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
        redactHeader(EmtAuthInterceptor.ACCESS_TOKEN_HEADER)
    }
}
