package dev.prasad.ctdou.data.repository

import dev.prasad.ctdou.data.local.AuthorArticlesDao
import dev.prasad.ctdou.data.local.room.AuthorArticleEntity
import dev.prasad.ctdou.data.remote.AuthorRssRemoteDataSource
import dev.prasad.ctdou.di.ApplicationScope
import dev.prasad.ctdou.di.IoDispatcher
import dev.prasad.ctdou.model.AuthorArticle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed Single Source of Truth for @prasadperugu Medium stories.
 */
@Singleton
class AuthorRepository @Inject constructor(
    private val dao: AuthorArticlesDao,
    private val remote: AuthorRssRemoteDataSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:ApplicationScope private val scope: CoroutineScope
) {
    fun observeArticles(): Flow<List<AuthorArticle>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeBookmarked(): Flow<List<AuthorArticle>> =
        dao.observeBookmarked().map { list -> list.map { it.toDomain() } }

    fun observeArticle(id: String): Flow<AuthorArticle?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun refresh(): Result<Unit> = withContext(ioDispatcher) {
        val result = remote.fetchStories()
        result.fold(
            onSuccess = { fetched ->
                val existingBookmarks = dao.getAll().associate { it.id to it.isBookmarked }
                val merged = fetched.map { item ->
                    item.copy(isBookmarked = existingBookmarks[item.id] ?: false).toEntity()
                }
                if (merged.isNotEmpty()) {
                    dao.insertAll(merged)
                }
                Result.success(Unit)
            },
            onFailure = { error ->
                if (dao.getAll().isEmpty()) {
                    dao.insertAll(remote.fallbackStories().map { it.toEntity() })
                }
                Result.failure(error)
            }
        )
    }

    fun toggleBookmark(id: String, currentValue: Boolean) {
        scope.launch {
            dao.setBookmarked(id, !currentValue)
        }
    }
}

private fun AuthorArticleEntity.toDomain() = AuthorArticle(
    id = id,
    title = title,
    snippet = snippet,
    contentHtml = contentHtml,
    url = url,
    publishedAt = publishedAt,
    categories = categories.split(",").map { it.trim() }.filter { it.isNotBlank() },
    readTimeMinutes = readTimeMinutes,
    isBookmarked = isBookmarked,
    sortOrder = sortOrder
)

private fun AuthorArticle.toEntity() = AuthorArticleEntity(
    id = id,
    title = title,
    snippet = snippet,
    contentHtml = contentHtml,
    url = url,
    publishedAt = publishedAt,
    categories = categories.joinToString(","),
    readTimeMinutes = readTimeMinutes,
    isBookmarked = isBookmarked,
    sortOrder = sortOrder
)
