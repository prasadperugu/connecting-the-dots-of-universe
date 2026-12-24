package dev.prasad.ctdou.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.prasad.ctdou.data.local.room.PostEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for cached posts (sd_newsfeed.pdf Figure 3.7).
 */
@Dao
interface PostsDao {

    @Query("SELECT * FROM posts ORDER BY is_user_created DESC, published_at DESC, sort_order DESC")
    fun observeAllPosts(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    fun observePostById(postId: String): Flow<PostEntity?>

    @Query("SELECT * FROM posts ORDER BY is_user_created DESC, published_at DESC, sort_order DESC")
    suspend fun getAllPosts(): List<PostEntity>

    @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
    suspend fun getPostById(postId: String): PostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplacePost(post: PostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplacePosts(posts: List<PostEntity>)

    @Query("UPDATE posts SET last_viewed_at = :viewedAt WHERE id = :postId")
    suspend fun updateLastViewed(postId: String, viewedAt: Long)

    @Query("DELETE FROM posts WHERE id IN (:postIds)")
    suspend fun deletePostsByIds(postIds: List<String>): Int
}
