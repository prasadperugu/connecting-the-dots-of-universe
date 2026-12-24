package dev.prasad.ctdou.data.local

import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.UserInteraction

/**
 * Relational DAO abstraction for ordered offline user interaction queue (sd_newsfeed.pdf Figure 3.7 & p. 38-39).
 */
interface UserInteractionsDao {
    fun getAllInteractionsOrdered(): List<UserInteraction>
    fun getPendingOrFailedInteractionsOrdered(): List<UserInteraction>
    fun getActivePostIds(): Set<String>
    fun enqueue(interaction: UserInteraction): UserInteraction
    fun deleteByRequestId(requestId: String)
    fun updateStatus(
        requestId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long
    )
}
