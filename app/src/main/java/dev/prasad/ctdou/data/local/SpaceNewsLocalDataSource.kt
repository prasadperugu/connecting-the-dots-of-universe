package dev.prasad.ctdou.data.local

import dev.prasad.ctdou.data.local.room.toDomain
import dev.prasad.ctdou.data.local.room.toEntity
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local Single Source of Truth (SSOT) backed by Room DAOs (sd_newsfeed.pdf Step 4).
 *
 * Room automatically re-emits Flows on table writes, enforcing Backend -> Local DB -> UI.
 * Also applies the hybrid cache eviction policy:
 * - TTL: 15 days default for regular posts
 * - Minimum threshold: keep at least 50 posts for offline reading
 * - LRU: evict least-recently-viewed posts when exceeding maxCachedPosts
 */
@Singleton
class SpaceNewsLocalDataSource @Inject constructor(
    private val postsDao: PostsDao,
    private val interactionsDao: UserInteractionsDao
) {
    private val ttlMillis: Long = TimeUnit.DAYS.toMillis(DEFAULT_TTL_DAYS)
    private val minRetainedPosts: Int = DEFAULT_MIN_RETAINED_POSTS
    private val maxCachedPosts: Int = DEFAULT_MAX_CACHED_POSTS

    val posts: Flow<List<SpacePost>> =
        postsDao.observeAllPosts().map { entities -> entities.map { it.toDomain() } }

    val interactions: Flow<List<UserInteraction>> =
        interactionsDao.observeAllOrdered().map { entities -> entities.map { it.toDomain() } }

    fun observePost(postId: String): Flow<SpacePost?> =
        postsDao.observePostById(postId).map { it?.toDomain() }

    suspend fun getCurrentPosts(): List<SpacePost> =
        postsDao.getAllPosts().map { it.toDomain() }

    suspend fun upsertPosts(newPosts: List<SpacePost>, nowMillis: Long = System.currentTimeMillis()) {
        if (newPosts.isEmpty()) return
        val protectedIds = interactionsDao.getActivePostIds().toSet()
        val existingById = postsDao.getAllPosts().associateBy { it.id }

        val merged = newPosts.map { incoming ->
            val existing = existingById[incoming.id]?.toDomain()
            when {
                existing == null -> incoming.copy(cachedAt = nowMillis)
                existing.isUserCreated || incoming.id in protectedIds -> {
                    existing.copy(
                        title = if (existing.isUserCreated) existing.title else incoming.title,
                        summary = if (existing.isUserCreated) existing.summary else incoming.summary,
                        contentHtml = if (existing.isUserCreated) existing.contentHtml else incoming.contentHtml,
                        imageUrl = if (existing.isUserCreated) existing.imageUrl else incoming.imageUrl,
                        cachedAt = nowMillis
                    )
                }
                else -> incoming.copy(
                    likeCount = maxOf(incoming.likeCount, existing.likeCount),
                    shareCount = maxOf(incoming.shareCount, existing.shareCount),
                    isLiked = existing.isLiked,
                    isShared = existing.isShared,
                    isBookmarked = existing.isBookmarked,
                    lastViewedAt = existing.lastViewedAt,
                    cachedAt = nowMillis
                )
            }.toEntity()
        }
        postsDao.insertOrReplacePosts(merged)
    }

    suspend fun addPost(post: SpacePost) {
        postsDao.insertOrReplacePost(post.toEntity())
    }

    suspend fun updatePost(postId: String, transform: (SpacePost) -> SpacePost): SpacePost? {
        val current = postsDao.getPostById(postId)?.toDomain() ?: return null
        val updated = transform(current)
        postsDao.insertOrReplacePost(updated.toEntity())
        return updated
    }

    suspend fun markPostViewed(postId: String, viewedAt: Long = System.currentTimeMillis()) {
        postsDao.updateLastViewed(postId, viewedAt)
    }

    suspend fun applyEvictionPolicy(nowMillis: Long = System.currentTimeMillis()): Int {
        val allPosts = postsDao.getAllPosts().map { it.toDomain() }
        val totalCount = allPosts.size
        if (totalCount <= minRetainedPosts) return 0

        val protectedIds = interactionsDao.getActivePostIds().toSet()
        val evictable = allPosts
            .filter { !it.isUserCreated && !it.isBookmarked && it.id !in protectedIds }
            .sortedWith(compareBy<SpacePost> { it.lastViewedAt }.thenBy { it.cachedAt })

        val ttlCutoff = nowMillis - ttlMillis
        val maxAllowedRemovals = (totalCount - minRetainedPosts).coerceAtLeast(0)
        val toRemove = linkedSetOf<String>()

        for (post in evictable) {
            if (toRemove.size >= maxAllowedRemovals) break
            if (post.cachedAt in 1 until ttlCutoff) {
                toRemove.add(post.id)
            }
        }

        if (totalCount - toRemove.size > maxCachedPosts) {
            for (post in evictable) {
                if (toRemove.size >= maxAllowedRemovals) break
                if (post.id !in toRemove) {
                    toRemove.add(post.id)
                    if (totalCount - toRemove.size <= maxCachedPosts) break
                }
            }
        }

        return if (toRemove.isEmpty()) 0 else postsDao.deletePostsByIds(toRemove.toList())
    }

    suspend fun enqueueInteraction(interaction: UserInteraction): UserInteraction {
        val rowId = interactionsDao.enqueue(interaction.toEntity())
        return interaction.copy(dbId = rowId)
    }

    suspend fun removeInteraction(interactionId: String) {
        interactionsDao.deleteByRequestId(interactionId)
    }

    suspend fun updateInteractionStatus(
        interactionId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        interactionsDao.updateStatus(interactionId, status, failureCount, updatedAt)
    }

    suspend fun getPendingOrFailedInteractionsOrdered(): List<UserInteraction> =
        interactionsDao.getByStatusesOrdered().map { it.toDomain() }

    companion object {
        const val DEFAULT_TTL_DAYS = 15L
        const val DEFAULT_MIN_RETAINED_POSTS = 50
        const val DEFAULT_MAX_CACHED_POSTS = 200
    }
}
