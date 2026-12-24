package dev.prasad.ctdou.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "author_articles")
data class AuthorArticleEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val snippet: String,
    @ColumnInfo(name = "content_html") val contentHtml: String = "",
    val url: String = "",
    @ColumnInfo(name = "published_at") val publishedAt: String = "",
    val categories: String = "",
    @ColumnInfo(name = "read_time_minutes") val readTimeMinutes: Int = 4,
    @ColumnInfo(name = "is_bookmarked") val isBookmarked: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Long = 0L
)
