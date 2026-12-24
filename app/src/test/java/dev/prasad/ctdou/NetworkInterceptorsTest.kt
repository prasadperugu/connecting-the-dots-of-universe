package dev.prasad.ctdou

import dev.prasad.ctdou.data.remote.SpaceNewsApiService
import dev.prasad.ctdou.data.remote.dto.toDomain
import dev.prasad.ctdou.data.remote.interceptor.AuthInterceptor
import dev.prasad.ctdou.data.remote.interceptor.TokenRefreshAuthenticator
import dev.prasad.ctdou.data.repository.TokenProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.atomic.AtomicInteger

class NetworkInterceptorsTest {

    private lateinit var mockWebServer: MockWebServer

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
    }

    @After
    fun tearDown() {
        mockWebServer.close()
    }

    @Test
    fun authInterceptor_attachesBearerTokenAndAcceptHeader() {
        val tokenProvider = FakeTokenProvider(initialToken = "jwt-123")
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenProvider, userAgent = "CTDOU-Test/1.0"))
            .build()
        mockWebServer.enqueue(MockResponse(code = 200, body = "{}"))

        client.newCall(Request.Builder().url(mockWebServer.url("/v4/articles/")).build()).execute().close()

        val recorded = mockWebServer.takeRequest()
        assertEquals("Bearer jwt-123", recorded.headers[AuthInterceptor.HEADER_AUTHORIZATION])
        assertEquals("application/json", recorded.headers[AuthInterceptor.HEADER_ACCEPT])
        assertEquals("CTDOU-Test/1.0", recorded.headers[AuthInterceptor.HEADER_USER_AGENT])
    }

    @Test
    fun authInterceptor_skipsAuthAndStripsMarkerWhenNoAuthHeaderSet() {
        val tokenProvider = FakeTokenProvider(initialToken = "jwt-123")
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenProvider))
            .build()
        mockWebServer.enqueue(MockResponse(code = 200, body = "{}"))

        val req = Request.Builder()
            .url(mockWebServer.url("/v1/auth/refresh"))
            .header(AuthInterceptor.HEADER_NO_AUTH, "true")
            .build()
        client.newCall(req).execute().close()

        val recorded = mockWebServer.takeRequest()
        assertNull(recorded.headers[AuthInterceptor.HEADER_AUTHORIZATION])
        assertNull(recorded.headers[AuthInterceptor.HEADER_NO_AUTH])
    }

    @Test
    fun authInterceptor_doesNotLeakTokenOrJsonAcceptHeaderToThirdPartyHost() {
        val tokenProvider = FakeTokenProvider(initialToken = "secret-jwt")
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AuthInterceptor(
                    tokenProvider = tokenProvider,
                    userAgent = "CTDOU-Test/1.0",
                    allowedHost = "api.spaceflightnewsapi.net"
                )
            )
            .build()
        mockWebServer.enqueue(MockResponse(code = 200, body = "image-bytes"))

        client.newCall(Request.Builder().url(mockWebServer.url("/hero.jpg")).build()).execute().close()

        val recorded = mockWebServer.takeRequest()
        assertNull(recorded.headers[AuthInterceptor.HEADER_AUTHORIZATION])
        assertNull(recorded.headers[AuthInterceptor.HEADER_ACCEPT])
    }

    @Test
    fun tokenRefreshAuthenticator_refreshesOnceOn401AndRetriesRequest() {
        val tokenProvider = FakeTokenProvider(
            initialToken = "expired-token",
            refreshedToken = "fresh-token"
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenProvider))
            .authenticator(TokenRefreshAuthenticator(tokenProvider, maxRetryCount = 2))
            .build()

        mockWebServer.enqueue(MockResponse(code = 401, body = "Unauthorized"))
        mockWebServer.enqueue(MockResponse(code = 200, body = """{"ok":true}"""))

        val response = client.newCall(
            Request.Builder().url(mockWebServer.url("/v1/posts")).build()
        ).execute()

        assertEquals(200, response.code)
        response.close()
        assertEquals(1, tokenProvider.refreshCalls.get())
        assertEquals("Bearer expired-token", mockWebServer.takeRequest().headers["Authorization"])
        assertEquals("Bearer fresh-token", mockWebServer.takeRequest().headers["Authorization"])
    }

    @Test
    fun tokenRefreshAuthenticator_stopsAfterMaxRetriesOnRepeated401() {
        val tokenProvider = FakeTokenProvider(
            initialToken = "expired-1",
            refreshedToken = "expired-2"
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenProvider))
            .authenticator(TokenRefreshAuthenticator(tokenProvider, maxRetryCount = 2))
            .build()

        mockWebServer.enqueue(MockResponse(code = 401))
        mockWebServer.enqueue(MockResponse(code = 401))

        val response = client.newCall(
            Request.Builder().url(mockWebServer.url("/v1/posts")).build()
        ).execute()

        assertEquals(401, response.code)
        response.close()
        assertEquals(1, tokenProvider.refreshCalls.get())
    }

    @Test
    fun retrofitService_parsesFeedPageAndCursorWithKotlinxSerialization() = runTest {
        val json = Json { ignoreUnknownKeys = true }
        val tokenProvider = FakeTokenProvider(initialToken = "live-demo")
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenProvider))
            .build()
        val service = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SpaceNewsApiService::class.java)

        mockWebServer.enqueue(
            MockResponse(
                code = 200,
                body = """
                    {
                      "count": 100,
                      "next": "https://api.spaceflightnewsapi.net/v4/articles/?limit=15&offset=15",
                      "previous": null,
                      "results": [
                        {
                          "id": 42,
                          "title": "Europa Clipper Update",
                          "url": "https://example.org/europa",
                          "image_url": "https://example.org/europa.jpg",
                          "news_site": "NASA",
                          "summary": "New trajectory confirmed.",
                          "published_at": "2026-12-20T12:00:00Z",
                          "unknown_future_field": true,
                          "authors": [{"name": "Jane Doe"}]
                        }
                      ]
                    }
                """.trimIndent()
            )
        )

        val page = service.getArticles(limit = 15).toDomain()

        assertEquals(1, page.posts.size)
        assertEquals("42", page.posts.single().id)
        assertEquals("Europa Clipper Update", page.posts.single().title)
        assertEquals("2026-12-20", page.posts.single().publishedAt)
        assertEquals(
            "https://api.spaceflightnewsapi.net/v4/articles/?limit=15&offset=15",
            page.nextPageUrl
        )
        assertEquals("Bearer live-demo", mockWebServer.takeRequest().headers["Authorization"])
    }
}

private class FakeTokenProvider(
    initialToken: String,
    private val refreshedToken: String? = null
) : TokenProvider {
    @Volatile
    private var token: String? = initialToken
    val refreshCalls = AtomicInteger(0)

    override fun getCurrentAccessTokenBlocking(): String? = token

    override fun refreshAccessTokenBlocking(expiredToken: String?): String? {
        refreshCalls.incrementAndGet()
        token = refreshedToken
        return refreshedToken
    }
}
