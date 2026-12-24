package dev.prasad.ctdou

import dev.prasad.ctdou.data.local.PostsDao
import dev.prasad.ctdou.data.local.SpaceNewsLocalDataSource
import dev.prasad.ctdou.data.local.UserInteractionsDao
import dev.prasad.ctdou.data.local.room.PostEntity
import dev.prasad.ctdou.data.local.room.UserInteractionEntity
import dev.prasad.ctdou.data.local.room.toEntity
import dev.prasad.ctdou.data.remote.SpaceNewsRemoteDataSource
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.data.repository.UserRepository
import dev.prasad.ctdou.data.repository.UserSession
import dev.prasad.ctdou.data.sync.SyncScheduler
import dev.prasad.ctdou.model.FeedPageResult
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SpaceNewsRepositoryTest {

    @Test
    fun refreshFeed_andCursorPagination_appendWithoutDuplicates() = runTest {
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
        val repo = createRepository(postsDao, interactionsDao, remote, this)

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
    fun optimisticLike_permanentFailure_rollsBackAndMarksCancelled() = runTest {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        postsDao.insertOrReplacePost(samplePost("1", "Mars Update", likeCount = 10).toEntity())
        val remote = FakeRemoteDataSource(
            syncResultProvider = { Result.failure(IOException("Network down")) }
        )
        val repo = createRepository(postsDao, interactionsDao, remote, this)

        repo.toggleLike("1")
        advanceUntilIdle()

        val post = repo.observePost("1").first()!!
        assertFalse(post.isLiked)
        assertEquals(10, post.likeCount)
        val recorded = interactionsDao.getAllOrdered().single()
        assertEquals(InteractionType.LIKE, recorded.type)
        assertEquals(InteractionStatus.CANCELLED, recorded.status)
        assertEquals(3, recorded.failureCount)
    }

    @Test
    fun createPost_permanentFailure_keepsPostSchedulesWorkManagerAndMarksFailed() = runTest {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        val syncScheduler = FakeSyncScheduler()
        val remote = FakeRemoteDataSource(
            syncResultProvider = { Result.failure(IOException("Offline")) }
        )
        val repo = createRepository(postsDao, interactionsDao, remote, this, syncScheduler)

        repo.createPost("Europa Plume", "Ice plume spotted", "<b>Detail</b>", "")
        advanceUntilIdle()

        val feed = repo.observeFeed().first()
        assertEquals(1, feed.size)
        assertTrue(feed.single().isUserCreated)
        assertEquals(1, repo.observeFailedCreatePostCount().first())
        assertEquals(1, syncScheduler.scheduledCount)
        val interaction = interactionsDao.getAllOrdered().single()
        assertEquals(InteractionType.CREATE_POST, interaction.type)
        assertEquals(InteractionStatus.FAILED, interaction.status)
    }

    @Test
    fun offlineRefresh_keepsExistingCachedPostsAndReturnsFailure() = runTest {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        postsDao.insertOrReplacePost(samplePost("cached-1", "Cached Article").toEntity())
        val remote = FakeRemoteDataSource(
            pages = mapOf(null to Result.failure(IOException("No internet")))
        )
        val repo = createRepository(postsDao, interactionsDao, remote, this)

        val result = repo.refreshFeed()

        assertTrue(result.isFailure)
        assertEquals(listOf("cached-1"), repo.observeFeed().first().map { it.id })
    }

    @Test
    fun fifoQueue_flushesInteractionsInInsertionOrder() = runTest {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        postsDao.insertOrReplacePost(samplePost("1", "Star").toEntity())
        val now = System.currentTimeMillis()
        interactionsDao.enqueue(
            UserInteractionEntity(requestId = "r1", postId = "1", userId = "u1", type = InteractionType.LIKE, timestamp = now, updatedAt = now)
        )
        interactionsDao.enqueue(
            UserInteractionEntity(requestId = "r2", postId = "1", userId = "u1", type = InteractionType.BOOKMARK, timestamp = now, updatedAt = now)
        )
        interactionsDao.enqueue(
            UserInteractionEntity(requestId = "r3", postId = "1", userId = "u1", type = InteractionType.UNLIKE, timestamp = now, updatedAt = now)
        )
        val remote = FakeRemoteDataSource()
        val repo = createRepository(postsDao, interactionsDao, remote, this)

        val allResolved = repo.flushPendingInteractions()

        assertTrue(allResolved)
        assertEquals(listOf("r1", "r2", "r3"), remote.syncedRequestIds)
        assertTrue(interactionsDao.getAllOrdered().isEmpty())
    }

    @Test
    fun offlineRefresh_onEmptyDb_seedsFallbackPosts() = runTest {
        val postsDao = FakePostsDao()
        val interactionsDao = FakeUserInteractionsDao()
        val remote = FakeRemoteDataSource(
            pages = mapOf(null to Result.failure(IOException("No internet")))
        )
        val repo = createRepository(postsDao, interactionsDao, remote, this)

        val result = repo.refreshFeed()

        assertTrue(result.isFailure)
        assertTrue(repo.observeFeed().first().isNotEmpty())
    }

    private fun createRepository(
        postsDao: PostsDao,
        interactionsDao: UserInteractionsDao,
        remote: SpaceNewsRemoteDataSource,
        testScope: TestScope,
        syncScheduler: SyncScheduler = FakeSyncScheduler()
    ): SpaceNewsRepository {
        val dispatcher = StandardTestDispatcher(testScope.testScheduler)
        val local = SpaceNewsLocalDataSource(postsDao, interactionsDao)
        return SpaceNewsRepository(
            localDataSource = local,
            remoteDataSource = remote,
            userRepository = FakeUserRepository(),
            syncScheduler = syncScheduler,
            ioDispatcher = dispatcher,
            scope = CoroutineScope(dispatcher)
        ).apply {
            initialBackoffMillis = 0L
            maxSyncAttempts = 3
        }
    }

    private fun samplePost(id: String, title: String, likeCount: Int = 5) = SpacePost(
        id = id,
        title = title,
        summary = "Summary for $title",
        likeCount = likeCount,
        publishedAt = "2026-02-20"
    )
}

private class FakeSyncScheduler : SyncScheduler {
    var scheduledCount = 0
    override fun schedulePendingSync() {
        scheduledCount++
    }
}

private class FakeUserRepository : UserRepository {
    private val session = UserSession(
        userId = "test-user",
        accessToken = "test-access",
        refreshToken = "test-refresh"
    )

    override fun observeSession(): Flow<UserSession> = MutableStateFlow(session)
    override suspend fun getSession(): UserSession = session
    override suspend fun updateTokens(accessToken: String, refreshToken: String) = Unit
    override suspend fun clearSession() = Unit
    override fun getCurrentAccessTokenBlocking(): String = session.accessToken
    override fun refreshAccessTokenBlocking(expiredToken: String?): String = "refreshed"
}

private class FakeRemoteDataSource(
    private val pages: Map<String?, Result<FeedPageResult>> = emptyMap(),
    private val syncResultProvider: (UserInteraction) -> Result<Unit> = { Result.success(Unit) }
) : SpaceNewsRemoteDataSource {
    val syncedRequestIds = mutableListOf<String>()

    override suspend fun fetchArticles(pageUrl: String?, limit: Int): Result<FeedPageResult> {
        return pages[pageUrl] ?: Result.success(FeedPageResult(emptyList(), null))
    }

    override suspend fun syncInteraction(interaction: UserInteraction): Result<Unit> {
        syncedRequestIds.add(interaction.id)
        return syncResultProvider(interaction)
    }

    override fun getFallbackSpacePosts(): List<SpacePost> = listOf(
        SpacePost(id = "seed-1", title = "Fallback", summary = "Offline seed")
    )
}

private class FakePostsDao : PostsDao {
    private val state = MutableStateFlow<Map<String, PostEntity>>(linkedMapOf())

    override fun observeAllPosts(): Flow<List<PostEntity>> = state.map { it.values.toList() }

    override fun observePostById(postId: String): Flow<PostEntity?> = state.map { it[postId] }

    override suspend fun getAllPosts(): List<PostEntity> = state.value.values.toList()

    override suspend fun getPostById(postId: String): PostEntity? = state.value[postId]

    override suspend fun insertOrReplacePost(post: PostEntity) {
        state.value = state.value.toMutableMap().apply { put(post.id, post) }
    }

    override suspend fun insertOrReplacePosts(posts: List<PostEntity>) {
        state.value = state.value.toMutableMap().apply {
            posts.forEach { put(it.id, it) }
        }
    }

    override suspend fun updateLastViewed(postId: String, viewedAt: Long) {
        val current = state.value[postId] ?: return
        insertOrReplacePost(current.copy(lastViewedAt = viewedAt))
    }

    override suspend fun deletePostsByIds(postIds: List<String>): Int {
        val map = state.value.toMutableMap()
        var removed = 0
        postIds.forEach { if (map.remove(it) != null) removed++ }
        state.value = map
        return removed
    }
}

private class FakeUserInteractionsDao : UserInteractionsDao {
    private var nextDbId = 1L
    private val state = MutableStateFlow<List<UserInteractionEntity>>(emptyList())

    override fun observeAllOrdered(): Flow<List<UserInteractionEntity>> =
        state.map { list -> list.sortedBy { it.dbId } }

    override suspend fun getAllOrdered(): List<UserInteractionEntity> =
        state.value.sortedBy { it.dbId }

    override suspend fun getByStatusesOrdered(
        statuses: List<InteractionStatus>
    ): List<UserInteractionEntity> =
        state.value.filter { it.status in statuses }.sortedBy { it.dbId }

    override suspend fun getActivePostIds(statuses: List<InteractionStatus>): List<String> =
        getByStatusesOrdered(statuses).map { it.postId }.distinct()

    override suspend fun enqueue(interaction: UserInteractionEntity): Long {
        val dbId = nextDbId++
        val saved = interaction.copy(dbId = dbId)
        state.value = state.value.filterNot { it.requestId == interaction.requestId } + saved
        return dbId
    }

    override suspend fun deleteByRequestId(requestId: String) {
        state.value = state.value.filterNot { it.requestId == requestId }
    }

    override suspend fun updateStatus(
        requestId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long
    ) {
        state.value = state.value.map {
            if (it.requestId == requestId) {
                it.copy(status = status, failureCount = failureCount, updatedAt = updatedAt)
            } else {
                it
            }
        }
    }
}
