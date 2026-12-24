package dev.prasad.ctdou.data.local

import dev.prasad.ctdou.model.SpacePost

/**
 * Relational DAO abstraction for cached posts (sd_newsfeed.pdf Figure 3.7).
 */
interface PostsDao {
    fun getAllPosts(): List<SpacePost>
    fun getPostById(postId: String): SpacePost?
    fun insertOrReplacePost(post: SpacePost)
    fun upsertPostsPreservingState(newPosts: List<SpacePost>, protectedPostIds: Set<String>)
    fun updatePost(postId: String, transform: (SpacePost) -> SpacePost): SpacePost?
    fun markPostViewed(postId: String, viewedAt: Long)
    fun evictOldPosts(
        ttlCutoffMillis: Long,
        minRetainedPosts: Int,
        maxCachedPosts: Int,
        protectedPostIds: Set<String>
    ): Int
}
