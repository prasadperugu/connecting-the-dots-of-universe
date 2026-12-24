package dev.prasad.ctdou.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.prasad.ctdou.data.local.room.AuthorArticleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthorArticlesDao {
    @Query("SELECT * FROM author_articles ORDER BY sort_order DESC")
    fun observeAll(): Flow<List<AuthorArticleEntity>>

    @Query("SELECT * FROM author_articles WHERE is_bookmarked = 1 ORDER BY sort_order DESC")
    fun observeBookmarked(): Flow<List<AuthorArticleEntity>>

    @Query("SELECT * FROM author_articles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<AuthorArticleEntity?>

    @Query("SELECT * FROM author_articles")
    suspend fun getAll(): List<AuthorArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AuthorArticleEntity>)

    @Query("UPDATE author_articles SET is_bookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)
}
