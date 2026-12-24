package dev.prasad.ctdou.data.repository

import dev.prasad.ctdou.data.local.SpaceNewsLocalDataSource
import dev.prasad.ctdou.data.remote.SpaceNewsRemoteDataSource
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

class SpaceNewsRepository(
    private val localDataSource: SpaceNewsLocalDataSource,
    private val remoteDataSource: SpaceNewsRemoteDataSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher),
    private val initialBackoffMillis: Long = DEFAULT_INITIAL_BACKOFF_MS,
    private val maxSyncAttempts: Int = DEFAULT_MAX_SYNC_ATTEMPTS
) {
    private val syncMutex = Mutex()
    private val _hasMorePages = MutableStateFlow(true)
    val hasMorePages: StateFlow<Boolean> = _hasMorePages.asStateFlow()

    @Volatile
    private var nextPageUrl: String? = null

    @Volatile
    private var isLoadingPage: Boolean = false

    fun observeFeed(): Flow<List<SpacePost>> = localDataSource.posts

    fun observePost(postId: String): Flow<SpacePost?> = localDataSource.observePost(postId)

    fun observePendingInteractionCount(): Flow<Int> =
        localDataSource.interactions.map { list ->
            list.count { it.status == InteractionStatus.PENDING || it.status == InteractionStatus.FAILED }
        }

    fun observeFailedCreatePostCount(): Flow<Int> =
        localDataSource.interactions.map { list ->
            list.count { it.type == InteractionType.CREATE_POST && it.status == InteractionStatus.FAILED }
        }

    suspend fun loadInitialCache() = withContext(ioDispatcher) {
        localDataSource.loadInitialCache()
    }

    /**
     * Fetches the first page of the feed, persists it in SQLite (SSOT), applies eviction,
     * and flushes queued offline interactions in FIFO order.
     */
    suspend fun refreshFeed(): Result<Unit> = withContext(ioDispatcher) {
        localDataSource.loadInitialCache()
        val result = remoteDataSource.fetchArticles(pageUrl = null)
        result.fold(
            onSuccess = { page ->
                nextPageUrl = page.nextPageUrl
                _hasMorePages.value = page.nextPageUrl != null
                localDataSource.upsertPosts(page.posts)
                localDataSource.applyEvictionPolicy()
                flushPendingInteractions()
                Result.success(Unit)
            },
            onFailure = { error ->
                // Seed offline sample posts ONLY if local cache is completely empty
                if (localDataSource.getCurrentPosts().isEmpty()) {
                    localDataSource.upsertPosts(remoteDataSource.getFallbackSpacePosts())
                }
                Result.failure(error)
            }
        )
    }

    /**
     * Cursor-based pagination (sd_newsfeed.pdf Step 2, p. 22-23).
     * Loads the next page using the backend's `next` URL and appends into SQLite SSOT.
     */
    suspend fun loadNextPage(): Result<Boolean> = withContext(ioDispatcher) {
        val cursorUrl = nextPageUrl ?: return@withContext Result.success(false)
        if (isLoadingPage) return@withContext Result.success(false)

        isLoadingPage = true
        try {
            val result = remoteDataSource.fetchArticles(pageUrl = cursorUrl)
            result.fold(
                onSuccess = { page ->
                    nextPageUrl = page.nextPageUrl
                    val hasMore = page.nextPageUrl != null
                    _hasMorePages.value = hasMore
                    localDataSource.upsertPosts(page.posts)
                    localDataSource.applyEvictionPolicy()
                    Result.success(hasMore)
                },
                onFailure = { error ->
                    Result.failure(error)
                }
            )
        } finally {
            isLoadingPage = false
        }
    }

    /**
     * Optimistic Like interaction (sd_newsfeed.pdf Figure 3.8).
     * 1. Immediately updates local DB (SSOT) so feed & detail screens both update reactively.
     * 2. Persists interaction in AUTOINCREMENT queue.
     * 3. Flushes queue in FIFO order with exponential backoff & rollback on permanent failure.
     */
    fun toggleLike(postId: String) {
        scope.launch {
            var isNowLiked: Boolean? = null
            localDataSource.updatePost(postId) { post ->
                val target = !post.isLiked
                isNowLiked = target
                post.copy(
                    isLiked = target,
                    likeCount = if (target) post.likeCount + 1 else (post.likeCount - 1).coerceAtLeast(0)
                )
            }
            val nowLiked = isNowLiked ?: return@launch
            enqueueAndFlush(
                UserInteraction(
                    id = UUID.randomUUID().toString(),
                    postId = postId,
                    type = if (nowLiked) InteractionType.LIKE else InteractionType.UNLIKE
                )
            )
        }
    }

    /**
     * Optimistic Share interaction.
     */
    fun toggleShare(postId: String) {
        scope.launch {
            var isNowShared: Boolean? = null
            localDataSource.updatePost(postId) { post ->
                val target = !post.isShared
                isNowShared = target
                post.copy(
                    isShared = target,
                    shareCount = if (target) post.shareCount + 1 else (post.shareCount - 1).coerceAtLeast(0)
                )
            }
            val nowShared = isNowShared ?: return@launch
            enqueueAndFlush(
                UserInteraction(
                    id = UUID.randomUUID().toString(),
                    postId = postId,
                    type = if (nowShared) InteractionType.SHARE else InteractionType.UNSHARE
                )
            )
        }
    }

    /**
     * Optimistic Bookmark interaction (sd_newsfeed.pdf p. 38-39).
     * Bookmarked posts are also protected from LRU/TTL cache eviction.
     */
    fun toggleBookmark(postId: String) {
        scope.launch {
            var isNowBookmarked: Boolean? = null
            localDataSource.updatePost(postId) { post ->
                val target = !post.isBookmarked
                isNowBookmarked = target
                post.copy(isBookmarked = target)
            }
            val nowBookmarked = isNowBookmarked ?: return@launch
            enqueueAndFlush(
                UserInteraction(
                    id = UUID.randomUUID().toString(),
                    postId = postId,
                    type = if (nowBookmarked) InteractionType.BOOKMARK else InteractionType.UNBOOKMARK
                )
            )
        }
    }

    /**
     * Optimistic Post Creation.
     */
    fun createPost(title: String, summary: String, contentHtml: String, imageUrl: String) {
        scope.launch {
            val now = System.currentTimeMillis()
            val newPostId = "local-${UUID.randomUUID()}"
            val cleanImageUrl = imageUrl.trim()
            val newPost = SpacePost(
                id = newPostId,
                title = title.trim(),
                summary = summary.trim().ifEmpty { title.trim() },
                contentHtml = contentHtml.ifBlank { "<h1>${title.trim()}</h1><p>${summary.trim()}</p>" },
                imageUrl = cleanImageUrl.ifEmpty { DEFAULT_POST_IMAGE_URL },
                newsSite = "Space Lover Post",
                publishedAt = "Just now",
                isUserCreated = true,
                attachmentCount = 1,
                cachedAt = now,
                lastViewedAt = now,
                sortOrder = now
            )
            localDataSource.addPost(newPost)
            enqueueAndFlush(
                UserInteraction(
                    id = UUID.randomUUID().toString(),
                    postId = newPostId,
                    type = InteractionType.CREATE_POST,
                    payload = newPost.title,
                    timestamp = now,
                    updatedAt = now
                )
            )
        }
    }

    fun markPostViewed(postId: String) {
        scope.launch {
            localDataSource.markPostViewed(postId)
        }
    }

    fun retryPendingSync() {
        scope.launch {
            flushPendingInteractions()
        }
    }

    internal suspend fun flushPendingInteractions() {
        syncMutex.withLock {
            val orderedQueue = localDataSource.getPendingOrFailedInteractionsOrdered()
            for (interaction in orderedQueue) {
                syncSingleInteractionWithBackoff(interaction)
            }
        }
    }

    private suspend fun enqueueAndFlush(interaction: UserInteraction) {
        localDataSource.enqueueInteraction(interaction)
        flushPendingInteractions()
    }

    private suspend fun syncSingleInteractionWithBackoff(interaction: UserInteraction) {
        var attempts = interaction.failureCount
        var backoffDelay = initialBackoffMillis

        while (attempts < maxSyncAttempts) {
            attempts++
            val result = remoteDataSource.syncInteraction(interaction)
            if (result.isSuccess) {
                localDataSource.removeInteraction(interaction.id)
                return
            }

            val now = System.currentTimeMillis()
            if (attempts < maxSyncAttempts) {
                localDataSource.updateInteractionStatus(
                    interactionId = interaction.id,
                    status = InteractionStatus.FAILED,
                    failureCount = attempts,
                    updatedAt = now
                )
                delay(backoffDelay)
                backoffDelay *= 2
            } else {
                handlePermanentFailure(interaction, attempts, now)
            }
        }
    }

    /**
     * Error handling strategy (sd_newsfeed.pdf p. 40):
     * - For non-critical actions (like/share/bookmark), mark CANCELLED and roll back UI state.
     * - For critical actions (CREATE_POST), retain as FAILED so the user can retry manually.
     */
    private fun handlePermanentFailure(interaction: UserInteraction, attempts: Int, now: Long) {
        if (interaction.type == InteractionType.CREATE_POST) {
            localDataSource.updateInteractionStatus(
                interactionId = interaction.id,
                status = InteractionStatus.FAILED,
                failureCount = attempts,
                updatedAt = now
            )
            return
        }

        localDataSource.updateInteractionStatus(
            interactionId = interaction.id,
            status = InteractionStatus.CANCELLED,
            failureCount = attempts,
            updatedAt = now
        )
        rollbackOptimisticMutation(interaction)
    }

    private fun rollbackOptimisticMutation(interaction: UserInteraction) {
        localDataSource.updatePost(interaction.postId) { post ->
            when (interaction.type) {
                InteractionType.LIKE -> post.copy(
                    isLiked = false,
                    likeCount = (post.likeCount - 1).coerceAtLeast(0)
                )
                InteractionType.UNLIKE -> post.copy(
                    isLiked = true,
                    likeCount = post.likeCount + 1
                )
                InteractionType.SHARE -> post.copy(
                    isShared = false,
                    shareCount = (post.shareCount - 1).coerceAtLeast(0)
                )
                InteractionType.UNSHARE -> post.copy(
                    isShared = true,
                    shareCount = post.shareCount + 1
                )
                InteractionType.BOOKMARK -> post.copy(isBookmarked = false)
                InteractionType.UNBOOKMARK -> post.copy(isBookmarked = true)
                InteractionType.CREATE_POST -> post
            }
        }
    }

    companion object {
        const val DEFAULT_INITIAL_BACKOFF_MS = 500L
        const val DEFAULT_MAX_SYNC_ATTEMPTS = 3
        private const val DEFAULT_POST_IMAGE_URL = "https://images-assets.nasa.gov/image/PIA25649/PIA25649~orig.jpg"
    }
}
