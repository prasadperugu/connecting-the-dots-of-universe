package dev.prasad.ctdou.data.remote.interceptor

import dev.prasad.ctdou.data.repository.TokenProvider
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * OkHttp Authenticator handling HTTP 401 token expiry safely:
 * - Single-flight refresh guarded by a lock to prevent refresh stampedes on concurrent 401s.
 * - Reuses an already-refreshed token if another thread refreshed it first.
 * - Caps retries to prevent infinite 401 loops.
 */
class TokenRefreshAuthenticator(
    private val tokenProvider: TokenProvider,
    private val maxRetryCount: Int = DEFAULT_MAX_RETRIES,
    private val allowedHost: String? = null
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= maxRetryCount) {
            return null
        }

        val failedRequest = response.request
        if (allowedHost != null && !failedRequest.url.host.equals(allowedHost, ignoreCase = true)) {
            return null
        }
        if (failedRequest.header(AuthInterceptor.HEADER_NO_AUTH).equals("true", ignoreCase = true)) {
            return null
        }

        val requestToken = failedRequest
            .header(AuthInterceptor.HEADER_AUTHORIZATION)
            ?.removePrefix(AuthInterceptor.BEARER_PREFIX)
            ?.trim()

        synchronized(lock) {
            val latestToken = tokenProvider.getCurrentAccessTokenBlocking()
            // Another concurrent request already refreshed the token — retry immediately with it
            val tokenToUse = if (!latestToken.isNullOrBlank() && latestToken != requestToken) {
                latestToken
            } else {
                tokenProvider.refreshAccessTokenBlocking(requestToken)
            } ?: return null

            return failedRequest.newBuilder()
                .header(
                    AuthInterceptor.HEADER_AUTHORIZATION,
                    "${AuthInterceptor.BEARER_PREFIX}$tokenToUse"
                )
                .build()
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        const val DEFAULT_MAX_RETRIES = 2
    }
}
