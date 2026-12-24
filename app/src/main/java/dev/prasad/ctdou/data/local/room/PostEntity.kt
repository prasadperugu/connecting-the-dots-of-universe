package dev.prasad.ctdou.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.prasad.ctdou.model.SpacePost

@Entity(
    tableName = "posts",
    indices = [
        Index(value = ["is_user_created", "published_at", "sort_order"]),
        Index(value = ["last_viewed_at", "cached_at"])
    ]
)
data class PostEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val summary: String,
    @ColumnInfo(name = "content_html") val contentHtml: String = "",
    @ColumnInfo(name = "image_url") val imageUrl: String = "",
    @ColumnInfo(name = "news_site") val newsSite: String = "Universe Hub",
    @ColumnInfo(name = "published_at") val publishedAt: String = "",
    val url: String = "",
    @ColumnInfo(name = "like_count") val likeCount: Int = 0,
    @ColumnInfo(name = "share_count") val shareCount: Int = 0,
    @ColumnInfo(name = "is_liked") val isLiked: Boolean = false,
    @ColumnInfo(name = "is_shared") val isShared: Boolean = false,
    @ColumnInfo(name = "is_bookmarked") val isBookmarked: Boolean = false,
    @ColumnInfo(name = "is_user_created") val isUserCreated: Boolean = false,
    @ColumnInfo(name = "attachment_count") val attachmentCount: Int = 0,
    @ColumnInfo(name = "cached_at") val cachedAt: Long = 0L,
    @ColumnInfo(name = "last_viewed_at") val lastViewedAt: Long = 0L,
    @ColumnInfo(name = "sort_order") val sortOrder: Long = 0L
)

fun PostEntity.toDomain(): SpacePost = SpacePost(
    id = id,
    title = title,
    summary = summary,
    contentHtml = contentHtml,
    imageUrl = imageUrl,
    newsSite = newsSite,
    publishedAt = publishedAt,
    url = url,
    likeCount = likeCount,
    shareCount = shareCount,
    isLiked = isLiked,
    isShared = isShared,
    isBookmarked = isBookmarked,
    isUserCreated = isUserCreated,
    attachmentCount = attachmentCount,
    cachedAt = cachedAt,
    lastViewedAt = lastViewedAt,
    sortOrder = sortOrder
)

fun SpacePost.toEntity(): PostEntity = PostEntity(
    id = id,
    title = title,
    summary = summary,
    contentHtml = contentHtml,
    imageUrl = imageUrl,
    newsSite = newsSite,
    publishedAt = publishedAt,
    url = url,
    likeCount = likeCount,
    shareCount = shareCount,
    isLiked = isLiked,
    isShared = isShared,
    isBookmarked = isBookmarked,
    isUserCreated = isUserCreated,
    attachmentCount = attachmentCount,
    cachedAt = cachedAt,
    lastViewedAt = lastViewedAt,
    sortOrder = sortOrder
)
