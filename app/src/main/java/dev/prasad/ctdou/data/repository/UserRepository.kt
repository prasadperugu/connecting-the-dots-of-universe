package dev.prasad.ctdou.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ctdou_user_session"
)

data class UserSession(
    val userId: String = DEFAULT_USER_ID,
    val accessToken: String = DEFAULT_ACCESS_TOKEN,
    val refreshToken: String = DEFAULT_REFRESH_TOKEN
) {
    companion object {
        const val DEFAULT_USER_ID = "authenticated-space-explorer"
        const val DEFAULT_ACCESS_TOKEN = "demo-access-token"
        const val DEFAULT_REFRESH_TOKEN = "demo-refresh-token"
    }
}

/**
 * Abstraction consumed by OkHttp's AuthInterceptor and TokenRefreshAuthenticator.
 * Decouples networking from Android DataStore for fast JVM/MockWebServer unit tests.
 */
interface TokenProvider {
    fun getCurrentAccessTokenBlocking(): String?
    fun refreshAccessTokenBlocking(expiredToken: String?): String?
}

/**
 * User Repository (sd_newsfeed.pdf Figure 3.4) backed by Jetpack DataStore Preferences.
 */
interface UserRepository : TokenProvider {
    fun observeSession(): Flow<UserSession>
    suspend fun getSession(): UserSession
    suspend fun updateTokens(accessToken: String, refreshToken: String)
    suspend fun clearSession()
}

@Singleton
class DataStoreUserRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : UserRepository {

    private val refreshMutex = Mutex()

    @Volatile
    private var cachedSession: UserSession = UserSession()

    override fun observeSession(): Flow<UserSession> =
        context.sessionDataStore.data.map { prefs ->
            UserSession(
                userId = prefs[KEY_USER_ID] ?: UserSession.DEFAULT_USER_ID,
                accessToken = prefs[KEY_ACCESS_TOKEN] ?: UserSession.DEFAULT_ACCESS_TOKEN,
                refreshToken = prefs[KEY_REFRESH_TOKEN] ?: UserSession.DEFAULT_REFRESH_TOKEN
            ).also { cachedSession = it }
        }

    override suspend fun getSession(): UserSession = observeSession().first()

    override suspend fun updateTokens(accessToken: String, refreshToken: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
        }
        cachedSession = cachedSession.copy(
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    override suspend fun clearSession() {
        context.sessionDataStore.edit { it.clear() }
        cachedSession = UserSession(accessToken = "", refreshToken = "")
    }

    override fun getCurrentAccessTokenBlocking(): String? =
        cachedSession.accessToken.takeIf { it.isNotBlank() }

    /**
     * Single-flight token refresh helper.
     * In production, swap the simulated token minting with an auth Retrofit endpoint
     * annotated with `No-Auth: true` so AuthInterceptor skips attaching the expired token.
     */
    override fun refreshAccessTokenBlocking(expiredToken: String?): String? =
        kotlinx.coroutines.runBlocking {
            refreshMutex.withLock {
                val current = getSession()
                if (current.accessToken.isNotBlank() && current.accessToken != expiredToken) {
                    return@withLock current.accessToken
                }
                if (current.refreshToken.isBlank()) {
                    return@withLock null
                }
                val newAccessToken = "refreshed-${UUID.randomUUID().toString().take(8)}"
                updateTokens(accessToken = newAccessToken, refreshToken = current.refreshToken)
                newAccessToken
            }
        }

    private companion object {
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }
}
