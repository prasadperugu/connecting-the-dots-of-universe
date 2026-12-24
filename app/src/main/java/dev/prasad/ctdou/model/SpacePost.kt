package dev.prasad.ctdou.model

data class PostAttachment(
    val id: String,
    val type: String = "IMAGE",
    val contentUrl: String,
    val previewImageUrl: String? = null,
    val caption: String? = null
)

data class SpacePost(
    val id: String,
    val title: String,
    val summary: String,
    val contentHtml: String = "",
    val imageUrl: String = "",
    val newsSite: String = "Universe Hub",
    val publishedAt: String = "",
    val url: String = "",
    val likeCount: Int = 0,
    val shareCount: Int = 0,
    val isLiked: Boolean = false,
    val isShared: Boolean = false,
    val isBookmarked: Boolean = false,
    val isUserCreated: Boolean = false,
    val attachmentCount: Int = if (imageUrl.isNotEmpty()) 1 else 0,
    val cachedAt: Long = System.currentTimeMillis(),
    val lastViewedAt: Long = 0L,
    val sortOrder: Long = System.currentTimeMillis()
)

data class FeedPageResult(
    val posts: List<SpacePost>,
    val nextPageUrl: String? = null
)
