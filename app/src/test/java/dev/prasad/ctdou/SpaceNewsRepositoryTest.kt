package dev.prasad.ctdou

import dev.prasad.ctdou.data.local.PostsDao
import dev.prasad.ctdou.data.local.SpaceNewsLocalDataSource
import dev.prasad.ctdou.data.local.UserInteractionsDao
import dev.prasad.ctdou.data.remote.SpaceNewsRemoteDataSource
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.model.FeedPageResult
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SpaceNewsRepositoryTest {

    @Test
    fun refreshFeed_andCursorPagination_appendWithoutDuplicates() = runBlocking {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        val remote = FakeRemoteDataSource(
            pages = mapOf(
                null to Result.success(
                    FeedPageResult(
                        posts = listOf(samplePost("1", "First")),
                        nextPageUrl = "https://api.example/page2"
                    )
                ),
                "https://api.example/page2" to Result.success(
                    FeedPageResult(
                        posts = listOf(samplePost("2", "Second")),
                        nextPageUrl = null
                    )
                )
            )
        )
        val repo = createRepository(postsDao, interactionsDao, remote)

        assertTrue(repo.refreshFeed().isSuccess)
        assertTrue(repo.hasMorePages.value)
        assertEquals(listOf("1"), repo.observeFeed().first().map { it.id })

        val nextResult = repo.loadNextPage()
        assertTrue(nextResult.isSuccess)
        assertFalse(nextResult.getOrThrow())
        assertFalse(repo.hasMorePages.value)
        assertEquals(setOf("1", "2"), repo.observeFeed().first().map { it.id }.toSet())
    }

    @Test
    fun optimisticLike_permanentFailure_rollsBackAndMarksCancelled() = runBlocking {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        postsDao.insertOrReplacePost(samplePost("1", "Mars Update", likeCount = 10))
        val remote = FakeRemoteDataSource(
            syncResultProvider = { Result.failure(IOException("Network down")) }
        )
        val repo = createRepository(postsDao, interactionsDao, remote)
        repo.loadInitialCache()

        repo.toggleLike("1")

        val post = repo.observePost("1").first()!!
        assertFalse(post.isLiked)
        assertEquals(10, post.likeCount)
        val recorded = interactionsDao.getAllInteractionsOrdered().single()
        assertEquals(InteractionType.LIKE, recorded.type)
        assertEquals(InteractionStatus.CANCELLED, recorded.status)
        assertEquals(3, recorded.failureCount)
    }

    @Test
    fun createPost_permanentFailure_keepsPostAndMarksFailedForRetry() = runBlocking {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        val remote = FakeRemoteDataSource(
            syncResultProvider = { Result.failure(IOException("Offline")) }
        )
        val repo = createRepository(postsDao, interactionsDao, remote)

        repo.createPost("Europa Plume", "Ice plume spotted", "<b>Detail</b>", "")

        val feed = repo.observeFeed().first()
        assertEquals(1, feed.size)
        assertTrue(feed.single().isUserCreated)
        assertEquals(1, repo.observeFailedCreatePostCount().first())
        val interaction = interactionsDao.getAllInteractionsOrdered().single()
        assertEquals(InteractionType.CREATE_POST, interaction.type)
        assertEquals(InteractionStatus.FAILED, interaction.status)
    }

    @Test
    fun offlineRefresh_keepsExistingCachedPostsAndReturnsFailure() = runBlocking {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        postsDao.insertOrReplacePost(samplePost("cached-1", "Cached Article"))
        val remote = FakeRemoteDataSource(
            pages = mapOf(null to Result.failure(IOException("No internet")))
        )
        val repo = createRepository(postsDao, interactionsDao, remote)

        val result = repo.refreshFeed()

        assertTrue(result.isFailure)
        assertEquals(listOf("cached-1"), repo.observeFeed().first().map { it.id })
    }

    @Test
    fun fifoQueue_flushesInteractionsInInsertionOrder() = runBlocking {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        postsDao.insertOrReplacePost(samplePost("1", "Star"))
        interactionsDao.enqueue(
            UserInteraction(id = "r1", postId = "1", type = InteractionType.LIKE)
        )
        interactionsDao.enqueue(
            UserInteraction(id = "r2", postId = "1", type = InteractionType.BOOKMARK)
        )
        interactionsDao.enqueue(
            UserInteraction(id = "r3", postId = "1", type = InteractionType.UNLIKE)
        )
        val remote = FakeRemoteDataSource()
        val repo = createRepository(postsDao, interactionsDao, remote)
        repo.loadInitialCache()

        repo.flushPendingInteractions()

        assertEquals(
            listOf("r1", "r2", "r3"),
            remote.syncedRequestIds
        )
        assertTrue(interactionsDao.getAllInteractionsOrdered().isEmpty())
    }

    @Test
    fun offlineRefresh_onEmptyDb_seedsFallbackPosts() = runBlocking {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        val remote = FakeRemoteDataSource(
            pages = mapOf(null to Result.failure(IOException("No internet")))
        )
        val repo = createRepository(postsDao, interactionsDao, remote)

        val result = repo.refreshFeed()

        assertTrue(result.isFailure)
        assertTrue(repo.observeFeed().first().isNotEmpty())
    }

    private fun createRepository(
        postsDao: PostsDao,
        interactionsDao: UserInteractionsDao,
        remote: SpaceNewsRemoteDataSource
    ): SpaceNewsRepository {
        val local = SpaceNewsLocalDataSource(postsDao, interactionsDao)
        return SpaceNewsRepository(
            localDataSource = local,
            remoteDataSource = remote,
            ioDispatcher = Dispatchers.Unconfined,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
            initialBackoffMillis = 0L,
            maxSyncAttempts = 3
        )
    }

    private fun samplePost(id: String, title: String, likeCount: Int = 5) = SpacePost(
        id = id,
        title = title,
        summary = "Summary for $title",
        likeCount = likeCount,
        publishedAt = "2026-02-20"
    )
}

private class FakeRemoteDataSource(
    private val pages: Map<String?, Result<FeedPageResult>> = emptyMap(),
    private val syncResultProvider: (UserInteraction) -> Result<Unit> = { Result.success(Unit) }
) : SpaceNewsRemoteDataSource() {
    val syncedRequestIds = mutableListOf<String>()

    override suspend fun fetchArticles(pageUrl: String?, limit: Int): Result<FeedPageResult> {
        return pages[pageUrl] ?: Result.success(FeedPageResult(emptyList(), null))
    }

    override suspend fun syncInteraction(interaction: UserInteraction): Result<Unit> {
        syncedRequestIds.add(interaction.id)
        return syncResultProvider(interaction)
    }
}

private class FakePostsDao : PostsDao {
    private val storage = linkedMapOf<String, SpacePost>()

    override fun getAllPosts(): List<SpacePost> = storage.values.toList()

    override fun getPostById(postId: String): SpacePost? = storage[postId]

    override fun insertOrReplacePost(post: SpacePost) {
        storage[post.id] = post
    }

    override fun upsertPostsPreservingState(newPosts: List<SpacePost>, protectedPostIds: Set<String>) {
        newPosts.forEach { incoming ->
            val existing = storage[incoming.id]
            storage[incoming.id] = when {
                existing == null -> incoming
                existing.isUserCreated || incoming.id in protectedPostIds -> existing
                else -> incoming.copy(
                    isLiked = existing.isLiked,
                    isShared = existing.isShared,
                    isBookmarked = existing.isBookmarked
                )
            }
        }
    }

    override fun updatePost(postId: String, transform: (SpacePost) -> SpacePost): SpacePost? {
        val current = storage[postId] ?: return null
        val updated = transform(current)
        storage[postId] = updated
        return updated
    }

    override fun markPostViewed(postId: String, viewedAt: Long) {
        val current = storage[postId] ?: return
        storage[postId] = current.copy(lastViewedAt = viewedAt)
    }

    override fun evictOldPosts(
        ttlCutoffMillis: Long,
        minRetainedPosts: Int,
        maxCachedPosts: Int,
        protectedPostIds: Set<String>
    ): Int = 0
}

private class FakeUserInteractionsDao : UserInteractionsDao {
    private var nextDbId = 1L
    private val items = mutableListOf<UserInteraction>()

    override fun getAllInteractionsOrdered(): List<UserInteraction> = items.sortedBy { it.dbId }

    override fun getPendingOrFailedInteractionsOrdered(): List<UserInteraction> =
        items.filter { it.status == InteractionStatus.PENDING || it.status == InteractionStatus.FAILED }
            .sortedBy { it.dbId }

    override fun getActivePostIds(): Set<String> =
        getPendingOrFailedInteractionsOrdered().map { it.postId }.toSet()

    override fun enqueue(interaction: UserInteraction): UserInteraction {
        items.removeAll { it.id == interaction.id }
        val saved = interaction.copy(dbId = nextDbId++)
        items.add(saved)
        return saved
    }

    override fun deleteByRequestId(requestId: String) {
        items.removeAll { it.id == requestId }
    }

    override fun updateStatus(
        requestId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long
    ) {
        val idx = items.indexOfFirst { it.id == requestId }
        if (idx >= 0) {
            items[idx] = items[idx].copy(
                status = status,
                failureCount = failureCount,
                updatedAt = updatedAt
            )
        }
    }
}
