package dev.prasad.ctdou.data.remote.interceptor

import dev.prasad.ctdou.data.repository.TokenProvider
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp application interceptor that attaches standard API headers and Bearer token
 * (sd_newsfeed.pdf Step 2, p. 21 & 23).
 *
 * Security hardening:
 * - Only attaches `Authorization` and `Accept: application/json` to [allowedHost] (when provided)
 *   so API tokens are never leaked to third-party CDNs or image hosts.
 * - Requests carrying `No-Auth: true` (e.g., login or token refresh endpoints) bypass
 *   Bearer token injection and the marker header is stripped before hitting the wire.
 */
class AuthInterceptor(
    private val tokenProvider: TokenProvider,
    private val userAgent: String = "CTDOU-Android",
    private val allowedHost: String? = null
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val skipAuth = original.header(HEADER_NO_AUTH).equals("true", ignoreCase = true)
        val isAllowedHost = allowedHost == null || original.url.host.equals(allowedHost, ignoreCase = true)

        val builder = original.newBuilder()
            .removeHeader(HEADER_NO_AUTH)

        if (!isAllowedHost) {
            return chain.proceed(builder.build())
        }

        builder
            .header(HEADER_ACCEPT, CONTENT_TYPE_JSON)
            .header(HEADER_USER_AGENT, userAgent)

        if (!skipAuth && original.header(HEADER_AUTHORIZATION) == null) {
            tokenProvider.getCurrentAccessTokenBlocking()?.let { token ->
                builder.header(HEADER_AUTHORIZATION, "$BEARER_PREFIX$token")
            }
        }

        return chain.proceed(builder.build())
    }

    companion object {
        const val HEADER_AUTHORIZATION = "Authorization"
        const val HEADER_ACCEPT = "Accept"
        const val HEADER_USER_AGENT = "User-Agent"
        const val HEADER_NO_AUTH = "No-Auth"
        const val CONTENT_TYPE_JSON = "application/json"
        const val BEARER_PREFIX = "Bearer "
    }
}
