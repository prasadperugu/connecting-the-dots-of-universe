package dev.prasad.ctdou

import dev.prasad.ctdou.data.remote.AuthorRssRemoteDataSource
import dev.prasad.ctdou.model.CanvasDrawingData
import dev.prasad.ctdou.model.CanvasPoint
import dev.prasad.ctdou.model.CanvasStroke
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CosmicFeaturesTest {

    @Test
    fun parseRssXml_extractsMediumStoryFieldsCleanly() {
        val sampleXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
              <channel>
                <item>
                  <title><![CDATA[Null in KOTLIN]]></title>
                  <link>https://medium.com/@prasadperugu/null-in-kotlin-c3e4750f40fa</link>
                  <guid isPermaLink="false">https://medium.com/p/c3e4750f40fa</guid>
                  <category><![CDATA[kotlin]]></category>
                  <category><![CDATA[android]]></category>
                  <pubDate>Wed, 21 Jan 2026 15:14:29 GMT</pubDate>
                  <content:encoded><![CDATA[<p>Safe call (?.) and <b>Elvis operator</b> (?:) prevent NPEs.</p>]]></content:encoded>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val source = AuthorRssRemoteDataSource(OkHttpClient())
        val items = source.parseRssXml(sampleXml)

        assertEquals(1, items.size)
        val story = items.single()
        assertEquals("Null in KOTLIN", story.title)
        assertEquals("https://medium.com/p/c3e4750f40fa", story.id)
        assertEquals("21 Jan 2026", story.publishedAt)
        assertEquals(listOf("kotlin", "android"), story.categories)
        assertTrue(story.snippet.contains("Safe call"))
        assertTrue(story.readTimeMinutes >= 1)
    }

    @Test
    fun canvasDrawingData_roundTripsThroughKotlinxSerialization() {
        val json = Json
        val original = CanvasDrawingData(
            strokes = listOf(
                CanvasStroke(
                    points = listOf(CanvasPoint(10f, 20f), CanvasPoint(50f, 80f)),
                    colorArgb = 0xFF5EEAD4L,
                    strokeWidth = 6f
                )
            ),
            dots = listOf(CanvasPoint(100f, 150f), CanvasPoint(200f, 250f))
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<CanvasDrawingData>(encoded)

        assertEquals(original, decoded)
    }
}
