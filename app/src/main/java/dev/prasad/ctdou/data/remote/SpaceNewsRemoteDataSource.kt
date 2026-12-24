package dev.prasad.ctdou.data.remote

import dev.prasad.ctdou.model.FeedPageResult
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

open class SpaceNewsRemoteDataSource {

    /**
     * Fetches a page of articles using cursor/next-link pagination (sd_newsfeed.pdf Step 2, p. 22-23).
     * Returns Result.failure on network/HTTP errors instead of silently swallowing them,
     * so the repository can keep cached SSOT posts visible and surface an offline banner.
     */
    open suspend fun fetchArticles(
        pageUrl: String? = null,
        limit: Int = DEFAULT_PAGE_LIMIT
    ): Result<FeedPageResult> = withContext(Dispatchers.IO) {
        val targetUrl = pageUrl ?: "$BASE_ARTICLES_URL?limit=$limit"
        var connection: HttpURLConnection? = null
        try {
            val url = URL(targetUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_OK) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                Result.success(parseFeedPage(responseText))
            } else {
                Result.failure(IOException("HTTP $code while loading space news feed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Simulates POST /v1/posts/{postId}/interactions or POST /v1/posts backend sync.
     * Override in tests or replace with a real backend client when available.
     */
    open suspend fun syncInteraction(interaction: UserInteraction): Result<Unit> = withContext(Dispatchers.IO) {
        delay(250L)
        Result.success(Unit)
    }

    internal fun parseFeedPage(jsonText: String): FeedPageResult {
        val jsonObject = JSONObject(jsonText)
        val nextUrl = if (jsonObject.isNull("next")) null else jsonObject.optString("next").ifBlank { null }
        val results = jsonObject.optJSONArray("results") ?: return FeedPageResult(emptyList(), nextUrl)
        val now = System.currentTimeMillis()
        val posts = mutableListOf<SpacePost>()

        for (i in 0 until results.length()) {
            val item = results.getJSONObject(i)
            val id = item.optLong("id", i.toLong()).toString()
            val title = item.optString("title", "Space Discovery")
            val summary = item.optString("summary", "Latest updates from the cosmos.")
            val articleUrl = item.optString("url", "")
            val imageUrl = item.optString("image_url", "")
            val newsSite = item.optString("news_site", "Space News")
            val publishedAt = item.optString("published_at", "Recently")

            val escapedTitle = escapeHtml(title)
            val escapedSite = escapeHtml(newsSite)
            val escapedDate = escapeHtml(publishedAt.take(10))
            val escapedSummary = escapeHtml(summary)

            val htmlContent = """
                <h1>$escapedTitle</h1>
                <p><b>Source:</b> $escapedSite | <i>Published: $escapedDate</i></p>
                <p>$escapedSummary</p>
                <p>Astronomers and space exploration agencies continue to monitor these developments as humanity pushes the boundaries of space research.</p>
                ${if (articleUrl.isNotBlank()) "<p><a href=\"$articleUrl\">Read the full report at $escapedSite</a></p>" else ""}
            """.trimIndent()

            posts.add(
                SpacePost(
                    id = id,
                    title = title,
                    summary = summary,
                    contentHtml = htmlContent,
                    imageUrl = imageUrl,
                    newsSite = newsSite,
                    publishedAt = publishedAt.take(10),
                    url = articleUrl,
                    likeCount = (id.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) } % 240) + 10,
                    shareCount = (id.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) } % 43) + 2,
                    attachmentCount = if (imageUrl.isNotEmpty()) 1 else 0,
                    cachedAt = now,
                    sortOrder = now - i
                )
            )
        }
        return FeedPageResult(posts = posts, nextPageUrl = nextUrl)
    }

    /**
     * Offline seed data used only if the local DB is completely empty and initial network fetch fails.
     */
    fun getFallbackSpacePosts(): List<SpacePost> {
        val now = System.currentTimeMillis()
        return listOf(
            SpacePost(
                id = "seed-101",
                title = "James Webb Telescope Discovers Atmospheric Water Vapor on Exoplanet",
                summary = "JWST spectra reveal clear signatures of water vapor and cloud decks in the atmosphere of a gas giant planet orbiting a distant star.",
                contentHtml = "<h1>James Webb Telescope Water Vapor Discovery</h1><p><b>Source:</b> NASA Webb | <i>Published: 2026-02-15</i></p><p>Astronomers using the <b>James Webb Space Telescope</b> have captured precise transmission spectroscopy of an exoplanet atmosphere, showing cloud structures and atmospheric water vapor.</p><ul><li>Instrument: NIRSpec &amp; MIRI</li><li>Target: Distant hot gas giant</li></ul>",
                imageUrl = "https://images-assets.nasa.gov/image/PIA25649/PIA25649~orig.jpg",
                newsSite = "NASA Spaceflight",
                publishedAt = "2026-02-15",
                likeCount = 142,
                shareCount = 38,
                cachedAt = now,
                sortOrder = now
            ),
            SpacePost(
                id = "seed-102",
                title = "Artemis III Crew Completes Lunar Habitat Simulator Tests",
                summary = "Astronauts test life-support, communications, and lunar rover deployment systems inside the high-fidelity lunar base simulator.",
                contentHtml = "<h1>Artemis III Simulator Progress</h1><p><b>Source:</b> NASA Artemis | <i>Published: 2026-02-14</i></p><p>The Artemis III crew has successfully completed an intensive 48-hour simulation of surface operations at the Moon's South Pole.</p>",
                imageUrl = "https://images-assets.nasa.gov/image/NHQ202303030001/NHQ202303030001~orig.jpg",
                newsSite = "SpaceX & NASA",
                publishedAt = "2026-02-14",
                likeCount = 289,
                shareCount = 64,
                cachedAt = now,
                sortOrder = now - 1
            )
        )
    }

    private fun escapeHtml(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    companion object {
        private const val BASE_ARTICLES_URL = "https://api.spaceflightnewsapi.net/v4/articles/"
        const val DEFAULT_PAGE_LIMIT = 15
        private const val TIMEOUT_MS = 8000
    }
}
