package dev.prasad.ctdou.data.remote

import dev.prasad.ctdou.di.ImageOkHttpClient
import dev.prasad.ctdou.model.AuthorArticle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.IOException
import java.io.StringReader
import javax.inject.Inject
import javax.inject.Singleton
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max

/**
 * Fetches live Medium stories for @prasadperugu via RSS using the non-auth OkHttpClient
 * so Spaceflight News API Bearer tokens are never sent to Medium.
 */
@Singleton
open class AuthorRssRemoteDataSource @Inject constructor(
    @param:ImageOkHttpClient private val okHttpClient: OkHttpClient
) {
    open suspend fun fetchStories(): Result<List<AuthorArticle>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(MEDIUM_RSS_URL)
                .header("User-Agent", "Mozilla/5.0 (Android; CTDOU)")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("HTTP ${response.code} loading Medium feed")
                    )
                }
                val xml = response.body.string()
                Result.success(parseRssXml(xml))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseRssXml(xml: String): List<AuthorArticle> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
        val items = doc.getElementsByTagName("item")
        val now = System.currentTimeMillis()
        val result = mutableListOf<AuthorArticle>()

        for (i in 0 until items.length) {
            val element = items.item(i) as? Element ?: continue
            val title = element.firstText("title")?.trim().orEmpty()
            if (title.isBlank()) continue

            val guid = element.firstText("guid")?.trim()
            val link = element.firstText("link")?.trim().orEmpty()
            val pubDate = element.firstText("pubDate")?.trim().orEmpty()
            val encodedHtml = element.firstText("content:encoded")?.trim().orEmpty()
            val descriptionHtml = element.firstText("description")?.trim().orEmpty()
            val contentHtml = encodedHtml.ifBlank { descriptionHtml }

            val categories = mutableListOf<String>()
            val categoryNodes = element.getElementsByTagName("category")
            for (c in 0 until categoryNodes.length) {
                val value = categoryNodes.item(c).textContent?.trim()
                if (!value.isNullOrBlank()) categories.add(value)
            }

            val plainText = stripHtml(contentHtml)
            val snippet = plainText.take(150).let {
                if (plainText.length > 150) "$it…" else it
            }.ifBlank { "Read this story by Prasad Perugu on Medium." }
            val words = plainText.split(Regex("\\s+")).count { it.isNotBlank() }
            val readMinutes = max(1, (words / 180))

            result.add(
                AuthorArticle(
                    id = guid?.ifBlank { null } ?: link.ifBlank { "author-$i" },
                    title = title,
                    snippet = snippet,
                    contentHtml = contentHtml.ifBlank { "<p>$snippet</p>" },
                    url = link.ifBlank { MEDIUM_PROFILE_URL },
                    publishedAt = formatShortPubDate(pubDate),
                    categories = categories.take(3),
                    readTimeMinutes = readMinutes,
                    sortOrder = now - i
                )
            )
        }
        return result
    }

    fun fallbackStories(): List<AuthorArticle> {
        val now = System.currentTimeMillis()
        return listOf(
            AuthorArticle(
                id = "https://medium.com/p/c3e4750f40fa",
                title = "Null in KOTLIN",
                snippet = "Safe call (?.), Elvis operator (?:), and why compile-time null safety kills NullPointerExceptions.",
                contentHtml = "<h2>Key Rule to Remember</h2><p>The right side of the safe call operator (<b>?.</b>) executes only when the variable is NOT null. If it is null, supply a default value using the Elvis operator (<b>?:</b>).</p>",
                url = "https://medium.com/@prasadperugu/null-in-kotlin-c3e4750f40fa",
                publishedAt = "Jan 2026",
                categories = listOf("Kotlin", "Android"),
                readTimeMinutes = 4,
                sortOrder = now
            ),
            AuthorArticle(
                id = "https://medium.com/p/0d795524ec43",
                title = "Activity Lifecycle — Android",
                snippet = "Mapping onCreate, onStart, onResume, onPause, onStop, and onDestroy with hands-on Logcat experiments.",
                contentHtml = "<h2>Activity Lifecycle</h2><p>Activity serves as the glue between the Android system and your UI. Understanding each callback keeps state predictable across configuration changes.</p>",
                url = "https://medium.com/@prasadperugu/activity-lifecycle-android-0d795524ec43",
                publishedAt = "Nov 2023",
                categories = listOf("Android", "Compose"),
                readTimeMinutes = 5,
                sortOrder = now - 1
            ),
            AuthorArticle(
                id = "https://medium.com/p/8865471c20bc",
                title = "Data Class in Kotlin — Part 2",
                snippet = "Diving deeper into copy(), destructuring declarations, equals()/hashCode(), and componentN() functions.",
                contentHtml = "<h2>Data Classes Deep Dive</h2><p>Kotlin data classes remove boilerplate while giving you value semantics for UI state and domain models.</p>",
                url = "https://medium.com/@prasadperugu/data-class-in-kotlin-part-2-8865471c20bc",
                publishedAt = "2023",
                categories = listOf("Kotlin"),
                readTimeMinutes = 4,
                sortOrder = now - 2
            )
        )
    }

    private fun Element.firstText(tagName: String): String? {
        val list = getElementsByTagName(tagName)
        return if (list.length > 0) list.item(0).textContent else null
    }

    private fun stripHtml(html: String): String =
        html.replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun formatShortPubDate(raw: String): String {
        // e.g. "Wed, 21 Jan 2026 15:14:29 GMT" -> "21 Jan 2026"
        val parts = raw.substringAfter(", ", raw).split(" ")
        return if (parts.size >= 3) "${parts[0]} ${parts[1]} ${parts[2]}" else raw.take(12)
    }

    companion object {
        const val MEDIUM_RSS_URL = "https://medium.com/feed/@prasadperugu"
        const val MEDIUM_PROFILE_URL = "https://medium.com/@prasadperugu"
    }
}
