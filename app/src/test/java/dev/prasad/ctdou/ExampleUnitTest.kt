package dev.prasad.ctdou

import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.ui.component.parseHtmlToAnnotatedString
import dev.prasad.ctdou.ui.model.toDetailUiModel
import dev.prasad.ctdou.ui.model.toPreviewUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun parseHtmlToAnnotatedString_parsesHeadingAndBold() {
        val html = "<h1>James Webb</h1><p>Discovers <b>Water Vapor</b> in space.</p>"
        val annotated = parseHtmlToAnnotatedString(html)
        assertTrue(annotated.text.contains("James Webb"))
        assertTrue(annotated.text.contains("Water Vapor"))
    }

    @Test
    fun uiModelMappers_mapDomainPostToPreviewAndDetailModels() {
        val post = SpacePost(
            id = "42",
            title = "Webb Update",
            summary = "Short summary",
            contentHtml = "<p>Full article</p>",
            imageUrl = "https://example.org/jwst.jpg",
            newsSite = "NASA",
            publishedAt = "2026-12-20",
            url = "https://example.org/article",
            likeCount = 15,
            shareCount = 4,
            isLiked = true,
            isBookmarked = true,
            attachmentCount = 1
        )

        val preview = post.toPreviewUiModel()
        val detail = post.toDetailUiModel()

        assertEquals("42", preview.id)
        assertEquals("NASA", preview.sourceLabel)
        assertEquals("https://example.org/jwst.jpg", preview.previewImageUrl)
        assertTrue(preview.isLiked)
        assertTrue(preview.isBookmarked)

        assertEquals("42", detail.id)
        assertEquals("<p>Full article</p>", detail.contentHtml)
        assertEquals("https://example.org/article", detail.articleUrl)
        assertEquals(1, detail.attachmentCount)
    }
}
