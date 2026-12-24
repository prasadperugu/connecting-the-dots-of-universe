package dev.prasad.ctdou

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import dev.prasad.ctdou.ui.component.HtmlEncoder
import dev.prasad.ctdou.ui.component.parseHtmlToAnnotatedString
import dev.prasad.ctdou.ui.component.sanitizeHtml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeHtmlRendererTest {

    @Test
    fun sanitizeHtml_removesScriptsIframesAndEventHandlers() {
        val raw = """
            <h1 onclick="alert(1)">Webb Update</h1>
            <script>stealCookies()</script>
            <iframe src="https://evil.example"></iframe>
            <p>Safe <b>bold</b> text</p>
        """.trimIndent()

        val cleaned = sanitizeHtml(raw)
        assertFalse(cleaned.contains("script", ignoreCase = true))
        assertFalse(cleaned.contains("stealCookies"))
        assertFalse(cleaned.contains("iframe", ignoreCase = true))
        assertFalse(cleaned.contains("onclick", ignoreCase = true))
        assertTrue(cleaned.contains("<b>bold</b>"))
    }

    @Test
    fun parseHtml_decodesEntitiesAppliesStylesAndBlocksJavascriptLinks() {
        val html = """
            <h1>Cosmos &amp; Stars</h1>
            <p><b>Bold</b> and <i>italic</i></p>
            <ul><li>First item</li></ul>
            <a href="javascript:alert(1)">Unsafe</a>
            <a href="https://www.nasa.gov">NASA</a>
        """.trimIndent()

        val annotated = parseHtmlToAnnotatedString(html)
        val text = annotated.text

        assertTrue(text.contains("Cosmos & Stars"))
        assertTrue(text.contains("• First item"))
        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        // Only the https link should produce a LinkAnnotation
        assertEquals(1, annotated.getLinkAnnotations(0, text.length).size)
    }

    @Test
    fun htmlEncoder_appendsBulletsIntoExistingList() {
        val initial = HtmlEncoder.appendBullet("", "Water vapor detected")
        val updated = HtmlEncoder.appendBullet(initial, "Cloud decks observed")
        assertTrue(updated.contains("<li>Water vapor detected</li>"))
        assertTrue(updated.contains("<li>Cloud decks observed</li>"))
        assertEquals(1, Regex("</ul>", RegexOption.IGNORE_CASE).findAll(updated).count())
    }
}
