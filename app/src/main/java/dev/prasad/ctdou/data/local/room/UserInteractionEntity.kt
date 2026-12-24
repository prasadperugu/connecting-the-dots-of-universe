package dev.prasad.ctdou.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType
import dev.prasad.ctdou.model.UserInteraction

/**
 * Room entity for ordered offline user interactions (sd_newsfeed.pdf p. 38-39).
 * Uses autoGenerate primary key to preserve strict FIFO ordering.
 */
@Entity(
    tableName = "user_interactions",
    indices = [
        Index(value = ["request_id"], unique = true),
        Index(value = ["status", "db_id"])
    ]
)
data class UserInteractionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "db_id") val dbId: Long = 0L,
    @ColumnInfo(name = "request_id") val requestId: String,
    @ColumnInfo(name = "post_id") val postId: String,
    @ColumnInfo(name = "user_id") val userId: String,
    val type: InteractionType,
    val payload: String = "",
    val timestamp: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "failure_count") val failureCount: Int = 0,
    val status: InteractionStatus = InteractionStatus.PENDING
)

fun UserInteractionEntity.toDomain(): UserInteraction = UserInteraction(
    dbId = dbId,
    id = requestId,
    postId = postId,
    userId = userId,
    type = type,
    payload = payload,
    timestamp = timestamp,
    updatedAt = updatedAt,
    failureCount = failureCount,
    status = status
)

fun UserInteraction.toEntity(): UserInteractionEntity = UserInteractionEntity(
    dbId = dbId,
    requestId = id,
    postId = postId,
    userId = userId,
    type = type,
    payload = payload,
    timestamp = timestamp,
    updatedAt = updatedAt,
    failureCount = failureCount,
    status = status
)
