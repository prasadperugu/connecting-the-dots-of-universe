package dev.prasad.ctdou.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.prasad.ctdou.data.local.room.UserInteractionEntity
import dev.prasad.ctdou.model.InteractionStatus
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for ordered offline user interactions queue (sd_newsfeed.pdf Figure 3.7 & p. 38-39).
 */
@Dao
interface UserInteractionsDao {

    @Query("SELECT * FROM user_interactions ORDER BY db_id ASC")
    fun observeAllOrdered(): Flow<List<UserInteractionEntity>>

    @Query("SELECT * FROM user_interactions ORDER BY db_id ASC")
    suspend fun getAllOrdered(): List<UserInteractionEntity>

    @Query("SELECT * FROM user_interactions WHERE status IN (:statuses) ORDER BY db_id ASC")
    suspend fun getByStatusesOrdered(
        statuses: List<InteractionStatus> = listOf(InteractionStatus.PENDING, InteractionStatus.FAILED)
    ): List<UserInteractionEntity>

    @Query("SELECT DISTINCT post_id FROM user_interactions WHERE status IN (:statuses)")
    suspend fun getActivePostIds(
        statuses: List<InteractionStatus> = listOf(InteractionStatus.PENDING, InteractionStatus.FAILED)
    ): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(interaction: UserInteractionEntity): Long

    @Query("DELETE FROM user_interactions WHERE request_id = :requestId")
    suspend fun deleteByRequestId(requestId: String)

    @Query(
        "UPDATE user_interactions SET status = :status, failure_count = :failureCount, updated_at = :updatedAt WHERE request_id = :requestId"
    )
    suspend fun updateStatus(
        requestId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long
    )
}
