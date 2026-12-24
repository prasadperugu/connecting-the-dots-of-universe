package dev.prasad.ctdou.data.remote.dto

import dev.prasad.ctdou.model.FeedPageResult
import dev.prasad.ctdou.model.SpacePost
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * Retrofit/kotlinx.serialization DTOs mirroring sd_newsfeed.pdf Step 2 API design
 * and Spaceflight News API v4 response payload.
 */
@Serializable
data class FeedApiResponseDto(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<ArticleDto> = emptyList()
)

@Serializable
data class ArticleDto(
    val id: Long,
    val title: String,
    val url: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("news_site") val newsSite: String = "Space News",
    val summary: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val authors: List<AuthorDto> = emptyList()
)

@Serializable
data class AuthorDto(
    val name: String = ""
)

@Serializable
data class PostInteractionRequestDto(
    val requestId: String,
    val type: String
)

@Serializable
data class NewPostRequestDto(
    val requestId: String,
    val content: String,
    val attachments: List<NewAttachmentDto> = emptyList()
)

@Serializable
data class NewAttachmentDto(
    val type: String,
    val contentUrl: String,
    val caption: String? = null
)

fun FeedApiResponseDto.toDomain(nowMillis: Long = System.currentTimeMillis()): FeedPageResult {
    return FeedPageResult(
        posts = results.mapIndexed { index, dto -> dto.toDomain(nowMillis, sortOrder = nowMillis - index) },
        nextPageUrl = next?.takeIf { it.isNotBlank() }
    )
}

fun ArticleDto.toDomain(
    nowMillis: Long = System.currentTimeMillis(),
    sortOrder: Long = nowMillis
): SpacePost {
    val idStr = id.toString()
    val safeDate = publishedAt.take(10).ifBlank { "Recent" }
    val escapedTitle = escapeHtml(title)
    val escapedSite = escapeHtml(newsSite)
    val escapedDate = escapeHtml(safeDate)
    val escapedSummary = escapeHtml(summary.ifBlank { "Latest updates from the cosmos." })
    val authorLine = authors.mapNotNull { it.name.takeIf(String::isNotBlank) }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(", ")
        ?.let { " | <b>By:</b> ${escapeHtml(it)}" }
        .orEmpty()

    val htmlContent = """
        <h1>$escapedTitle</h1>
        <p><b>Source:</b> $escapedSite | <i>Published: $escapedDate</i>$authorLine</p>
        <p>$escapedSummary</p>
        <p>Astronomers and space exploration agencies continue to monitor these developments as humanity pushes the boundaries of space research.</p>
        ${if (url.isNotBlank()) "<p><a href=\"$url\">Read the full report at $escapedSite</a></p>" else ""}
    """.trimIndent()

    val positiveHash = idStr.hashCode().let { if (it == Int.MIN_VALUE) 0 else abs(it) }
    return SpacePost(
        id = idStr,
        title = title,
        summary = summary.ifBlank { "Latest updates from the cosmos." },
        contentHtml = htmlContent,
        imageUrl = imageUrl,
        newsSite = newsSite,
        publishedAt = safeDate,
        url = url,
        likeCount = (positiveHash % 240) + 10,
        shareCount = (positiveHash % 43) + 2,
        attachmentCount = if (imageUrl.isNotEmpty()) 1 else 0,
        cachedAt = nowMillis,
        sortOrder = sortOrder
    )
}

private fun escapeHtml(value: String): String =
    value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
