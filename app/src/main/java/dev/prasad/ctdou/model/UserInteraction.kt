package dev.prasad.ctdou.model

enum class InteractionType {
    LIKE,
    UNLIKE,
    SHARE,
    UNSHARE,
    BOOKMARK,
    UNBOOKMARK,
    CREATE_POST
}

enum class InteractionStatus {
    PENDING,
    FAILED,
    CANCELLED
}

data class UserInteraction(
    val dbId: Long = 0L,
    val id: String,
    val postId: String,
    val userId: String = "local-user",
    val type: InteractionType,
    val payload: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val updatedAt: Long = timestamp,
    val failureCount: Int = 0,
    val status: InteractionStatus = InteractionStatus.PENDING
)
