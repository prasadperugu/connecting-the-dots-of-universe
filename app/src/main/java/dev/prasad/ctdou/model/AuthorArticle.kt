package dev.prasad.ctdou.model

data class AuthorArticle(
    val id: String,
    val title: String,
    val snippet: String,
    val contentHtml: String = "",
    val url: String = "",
    val publishedAt: String = "",
    val categories: List<String> = emptyList(),
    val readTimeMinutes: Int = 4,
    val isBookmarked: Boolean = false,
    val sortOrder: Long = 0L
)
