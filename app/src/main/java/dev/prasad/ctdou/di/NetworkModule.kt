package dev.prasad.ctdou.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.prasad.ctdou.BuildConfig
import dev.prasad.ctdou.data.remote.SpaceNewsApiService
import dev.prasad.ctdou.data.remote.interceptor.AuthInterceptor
import dev.prasad.ctdou.data.remote.interceptor.TokenRefreshAuthenticator
import dev.prasad.ctdou.data.repository.TokenProvider
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private val apiHost: String?
        get() = BuildConfig.API_BASE_URL.toHttpUrlOrNull()?.host

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideAuthInterceptor(tokenProvider: TokenProvider): AuthInterceptor =
        AuthInterceptor(
            tokenProvider = tokenProvider,
            userAgent = "CTDOU-Android/${BuildConfig.VERSION_NAME}",
            allowedHost = apiHost
        )

    @Provides
    @Singleton
    fun provideTokenRefreshAuthenticator(tokenProvider: TokenProvider): TokenRefreshAuthenticator =
        TokenRefreshAuthenticator(
            tokenProvider = tokenProvider,
            allowedHost = apiHost
        )

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader(AuthInterceptor.HEADER_AUTHORIZATION)
        }

    @Provides
    @Singleton
    @ApiOkHttpClient
    fun provideApiOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenRefreshAuthenticator: TokenRefreshAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .authenticator(tokenRefreshAuthenticator)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * Separate OkHttpClient for Coil image loading so API auth tokens and
     * `Accept: application/json` headers are never sent to third-party image CDNs.
     */
    @Provides
    @Singleton
    @ImageOkHttpClient
    fun provideImageOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(
        @ApiOkHttpClient okHttpClient: OkHttpClient,
        json: Json
    ): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun provideSpaceNewsApiService(retrofit: Retrofit): SpaceNewsApiService =
        retrofit.create(SpaceNewsApiService::class.java)
}
