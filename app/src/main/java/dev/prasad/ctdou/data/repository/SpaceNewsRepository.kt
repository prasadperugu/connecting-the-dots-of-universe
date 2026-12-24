package dev.prasad.ctdou.data.repository

import dev.prasad.ctdou.data.local.SpaceNewsLocalDataSource
import dev.prasad.ctdou.data.remote.SpaceNewsRemoteDataSource
import dev.prasad.ctdou.data.sync.SyncScheduler
import dev.prasad.ctdou.di.ApplicationScope
import dev.prasad.ctdou.di.IoDispatcher
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central repository enforcing Single Source of Truth (Backend -> Room DB -> Flow -> UI)
 * and optimistic writes with ordered FIFO background sync (sd_newsfeed.pdf Steps 3-4).
 */
@Singleton
class SpaceNewsRepository @Inject constructor(
    private val localDataSource: SpaceNewsLocalDataSource,
    private val remoteDataSource: SpaceNewsRemoteDataSource,
    private val userRepository: UserRepository,
    private val syncScheduler: SyncScheduler,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:ApplicationScope private val scope: CoroutineScope
) {
    private val syncMutex = Mutex()
    private val _hasMorePages = MutableStateFlow(true)
    val hasMorePages: StateFlow<Boolean> = _hasMorePages.asStateFlow()

    internal var initialBackoffMillis: Long = DEFAULT_INITIAL_BACKOFF_MS
    internal var maxSyncAttempts: Int = DEFAULT_MAX_SYNC_ATTEMPTS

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

    suspend fun refreshFeed(): Result<Unit> = withContext(ioDispatcher) {
        val result = remoteDataSource.fetchArticles(pageUrl = null)
        result.fold(
            onSuccess = { page ->
                nextPageUrl = page.nextPageUrl
                _hasMorePages.value = page.nextPageUrl != null
                localDataSource.upsertPosts(page.posts)
                localDataSource.applyEvictionPolicy()
                if (!flushPendingInteractions()) {
                    syncScheduler.schedulePendingSync()
                }
                Result.success(Unit)
            },
            onFailure = { error ->
                if (localDataSource.getCurrentPosts().isEmpty()) {
                    localDataSource.upsertPosts(remoteDataSource.getFallbackSpacePosts())
                }
                Result.failure(error)
            }
        )
    }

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
                onFailure = { error -> Result.failure(error) }
            )
        } finally {
            isLoadingPage = false
        }
    }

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
                postId = postId,
                type = if (nowLiked) InteractionType.LIKE else InteractionType.UNLIKE
            )
        }
    }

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
                postId = postId,
                type = if (nowShared) InteractionType.SHARE else InteractionType.UNSHARE
            )
        }
    }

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
                postId = postId,
                type = if (nowBookmarked) InteractionType.BOOKMARK else InteractionType.UNBOOKMARK
            )
        }
    }

    fun createPost(title: String, summary: String, contentHtml: String, imageUrl: String) {
        scope.launch {
            val now = System.currentTimeMillis()
            val newPostId = "local-${UUID.randomUUID()}"
            val cleanTitle = title.trim()
            val cleanSummary = summary.trim().ifEmpty { cleanTitle }
            val newPost = SpacePost(
                id = newPostId,
                title = cleanTitle,
                summary = cleanSummary,
                contentHtml = contentHtml.ifBlank { "<h1>$cleanTitle</h1><p>$cleanSummary</p>" },
                imageUrl = imageUrl.trim().ifEmpty { DEFAULT_POST_IMAGE_URL },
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
                postId = newPostId,
                type = InteractionType.CREATE_POST,
                payload = cleanTitle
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
            if (!flushPendingInteractions()) {
                syncScheduler.schedulePendingSync()
            }
        }
    }

    /**
     * Flushes queued interactions strictly in FIFO db_id order.
     * Returns true when no retryable items remain.
     */
    internal suspend fun flushPendingInteractions(): Boolean = syncMutex.withLock {
        val orderedQueue = localDataSource.getPendingOrFailedInteractionsOrdered()
        var allResolved = true
        for (interaction in orderedQueue) {
            val succeeded = syncSingleInteractionWithBackoff(interaction)
            if (!succeeded && interaction.type == InteractionType.CREATE_POST) {
                allResolved = false
            }
        }
        allResolved
    }

    private suspend fun enqueueAndFlush(
        postId: String,
        type: InteractionType,
        payload: String = ""
    ) {
        val session = userRepository.getSession()
        val now = System.currentTimeMillis()
        localDataSource.enqueueInteraction(
            UserInteraction(
                id = UUID.randomUUID().toString(),
                postId = postId,
                userId = session.userId,
                type = type,
                payload = payload,
                timestamp = now,
                updatedAt = now
            )
        )
        if (!flushPendingInteractions()) {
            syncScheduler.schedulePendingSync()
        }
    }

    private suspend fun syncSingleInteractionWithBackoff(interaction: UserInteraction): Boolean {
        var attempts = interaction.failureCount
        var backoffDelay = initialBackoffMillis

        while (attempts < maxSyncAttempts) {
            attempts++
            val result = remoteDataSource.syncInteraction(interaction)
            if (result.isSuccess) {
                localDataSource.removeInteraction(interaction.id)
                return true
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
                return false
            }
        }
        return false
    }

    private suspend fun handlePermanentFailure(
        interaction: UserInteraction,
        attempts: Int,
        now: Long
    ) {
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

    private suspend fun rollbackOptimisticMutation(interaction: UserInteraction) {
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
