package dev.prasad.ctdou.data.local

import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/**
 * Local SSOT wrapper around PostsDao & UserInteractionsDao (sd_newsfeed.pdf Step 4).
 *
 * Emits reactive snapshots to the repository and enforces the hybrid cache eviction policy:
 * - TTL: 15 days default for regular posts
 * - Minimum threshold: keep at least 50 posts for offline reading
 * - LRU: prioritize recently viewed posts when exceeding maxCachedPosts
 */
class SpaceNewsLocalDataSource(
    private val postsDao: PostsDao,
    private val interactionsDao: UserInteractionsDao,
    private val ttlMillis: Long = TimeUnit.DAYS.toMillis(DEFAULT_TTL_DAYS),
    private val minRetainedPosts: Int = DEFAULT_MIN_RETAINED_POSTS,
    private val maxCachedPosts: Int = DEFAULT_MAX_CACHED_POSTS
) {
    private val _posts = MutableStateFlow<List<SpacePost>>(emptyList())
    val posts: Flow<List<SpacePost>> = _posts.asStateFlow()

    private val _interactions = MutableStateFlow<List<UserInteraction>>(emptyList())
    val interactions: Flow<List<UserInteraction>> = _interactions.asStateFlow()

    private val lock = Any()

    fun loadInitialCache() {
        synchronized(lock) {
            emitCurrentPostsLocked()
            emitCurrentInteractionsLocked()
        }
    }

    fun observePost(postId: String): Flow<SpacePost?> =
        posts.map { list -> list.firstOrNull { it.id == postId } }

    fun getCurrentPosts(): List<SpacePost> = _posts.value

    fun upsertPosts(newPosts: List<SpacePost>) {
        synchronized(lock) {
            val protectedIds = interactionsDao.getActivePostIds()
            postsDao.upsertPostsPreservingState(newPosts, protectedIds)
            emitCurrentPostsLocked()
        }
    }

    fun addPost(post: SpacePost) {
        synchronized(lock) {
            postsDao.insertOrReplacePost(post)
            emitCurrentPostsLocked()
        }
    }

    fun updatePost(postId: String, transform: (SpacePost) -> SpacePost): SpacePost? {
        synchronized(lock) {
            val updated = postsDao.updatePost(postId, transform)
            if (updated != null) {
                emitCurrentPostsLocked()
            }
            return updated
        }
    }

    fun markPostViewed(postId: String, viewedAt: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            postsDao.markPostViewed(postId, viewedAt)
            emitCurrentPostsLocked()
        }
    }

    fun applyEvictionPolicy(nowMillis: Long = System.currentTimeMillis()): Int {
        synchronized(lock) {
            val protectedIds = interactionsDao.getActivePostIds()
            val evicted = postsDao.evictOldPosts(
                ttlCutoffMillis = nowMillis - ttlMillis,
                minRetainedPosts = minRetainedPosts,
                maxCachedPosts = maxCachedPosts,
                protectedPostIds = protectedIds
            )
            if (evicted > 0) {
                emitCurrentPostsLocked()
            }
            return evicted
        }
    }

    fun enqueueInteraction(interaction: UserInteraction): UserInteraction {
        synchronized(lock) {
            val saved = interactionsDao.enqueue(interaction)
            emitCurrentInteractionsLocked()
            return saved
        }
    }

    fun removeInteraction(interactionId: String) {
        synchronized(lock) {
            interactionsDao.deleteByRequestId(interactionId)
            emitCurrentInteractionsLocked()
        }
    }

    fun updateInteractionStatus(
        interactionId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        synchronized(lock) {
            interactionsDao.updateStatus(interactionId, status, failureCount, updatedAt)
            emitCurrentInteractionsLocked()
        }
    }

    fun getPendingOrFailedInteractionsOrdered(): List<UserInteraction> {
        synchronized(lock) {
            return interactionsDao.getPendingOrFailedInteractionsOrdered()
        }
    }

    private fun emitCurrentPostsLocked() {
        _posts.value = postsDao.getAllPosts()
    }

    private fun emitCurrentInteractionsLocked() {
        _interactions.value = interactionsDao.getAllInteractionsOrdered()
    }

    companion object {
        const val DEFAULT_TTL_DAYS = 15L
        const val DEFAULT_MIN_RETAINED_POSTS = 50
        const val DEFAULT_MAX_CACHED_POSTS = 200
    }
}
