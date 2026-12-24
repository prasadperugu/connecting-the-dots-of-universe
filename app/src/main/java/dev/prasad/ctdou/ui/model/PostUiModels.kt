package dev.prasad.ctdou.ui.model

import dev.prasad.ctdou.model.SpacePost

/**
 * Two-tier UI models separating list and detail screens from data/domain models
 * (sd_newsfeed.pdf p. 22, 25, 31-32).
 */
data class PostPreviewUiModel(
    val id: String,
    val title: String,
    val summary: String,
    val previewImageUrl: String,
    val sourceLabel: String,
    val publishedAt: String,
    val likeCount: Int,
    val shareCount: Int,
    val isLiked: Boolean,
    val isShared: Boolean,
    val isBookmarked: Boolean,
    val isUserCreated: Boolean
)

data class PostDetailUiModel(
    val id: String,
    val title: String,
    val contentHtml: String,
    val imageUrl: String,
    val sourceLabel: String,
    val publishedAt: String,
    val articleUrl: String,
    val likeCount: Int,
    val shareCount: Int,
    val isLiked: Boolean,
    val isShared: Boolean,
    val isBookmarked: Boolean,
    val isUserCreated: Boolean,
    val attachmentCount: Int
)

fun SpacePost.toPreviewUiModel(): PostPreviewUiModel = PostPreviewUiModel(
    id = id,
    title = title,
    summary = summary,
    previewImageUrl = imageUrl,
    sourceLabel = newsSite,
    publishedAt = publishedAt,
    likeCount = likeCount,
    shareCount = shareCount,
    isLiked = isLiked,
    isShared = isShared,
    isBookmarked = isBookmarked,
    isUserCreated = isUserCreated
)

fun SpacePost.toDetailUiModel(): PostDetailUiModel = PostDetailUiModel(
    id = id,
    title = title,
    contentHtml = contentHtml,
    imageUrl = imageUrl,
    sourceLabel = newsSite,
    publishedAt = publishedAt,
    articleUrl = url,
    likeCount = likeCount,
    shareCount = shareCount,
    isLiked = isLiked,
    isShared = isShared,
    isBookmarked = isBookmarked,
    isUserCreated = isUserCreated,
    attachmentCount = attachmentCount
)
