package dev.prasad.ctdou.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType
import dev.prasad.ctdou.model.SpacePost
import dev.prasad.ctdou.model.UserInteraction

/**
 * Relational SQLite database implementing Posts DB (sd_newsfeed.pdf Step 4).
 * Stores cached posts with LRU/TTL metadata and an AUTOINCREMENT user_interactions queue.
 */
class PostsDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_POSTS (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                summary TEXT NOT NULL,
                content_html TEXT NOT NULL DEFAULT '',
                image_url TEXT NOT NULL DEFAULT '',
                news_site TEXT NOT NULL DEFAULT 'Universe Hub',
                published_at TEXT NOT NULL DEFAULT '',
                url TEXT NOT NULL DEFAULT '',
                like_count INTEGER NOT NULL DEFAULT 0,
                share_count INTEGER NOT NULL DEFAULT 0,
                is_liked INTEGER NOT NULL DEFAULT 0,
                is_shared INTEGER NOT NULL DEFAULT 0,
                is_bookmarked INTEGER NOT NULL DEFAULT 0,
                is_user_created INTEGER NOT NULL DEFAULT 0,
                attachment_count INTEGER NOT NULL DEFAULT 0,
                cached_at INTEGER NOT NULL DEFAULT 0,
                last_viewed_at INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_posts_order ON $TABLE_POSTS(is_user_created DESC, published_at DESC, sort_order DESC)")
        db.execSQL("CREATE INDEX idx_posts_eviction ON $TABLE_POSTS(last_viewed_at ASC, cached_at ASC)")

        db.execSQL(
            """
            CREATE TABLE $TABLE_INTERACTIONS (
                db_id INTEGER PRIMARY KEY AUTOINCREMENT,
                request_id TEXT NOT NULL UNIQUE,
                post_id TEXT NOT NULL,
                user_id TEXT NOT NULL DEFAULT 'local-user',
                type TEXT NOT NULL,
                payload TEXT NOT NULL DEFAULT '',
                timestamp INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                failure_count INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_interactions_status ON $TABLE_INTERACTIONS(status, db_id ASC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_INTERACTIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_POSTS")
        onCreate(db)
    }

    companion object {
        const val DATABASE_NAME = "ctdou_posts.db"
        const val DATABASE_VERSION = 1
        const val TABLE_POSTS = "posts"
        const val TABLE_INTERACTIONS = "user_interactions"
    }
}

class SqlitePostsDao(private val dbHelper: PostsDatabaseHelper) : PostsDao {

    override fun getAllPosts(): List<SpacePost> {
        val posts = mutableListOf<SpacePost>()
        val db = dbHelper.readableDatabase
        db.query(
            PostsDatabaseHelper.TABLE_POSTS,
            null,
            null,
            null,
            null,
            null,
            "is_user_created DESC, published_at DESC, sort_order DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                posts.add(cursor.toSpacePost())
            }
        }
        return posts
    }

    override fun getPostById(postId: String): SpacePost? {
        val db = dbHelper.readableDatabase
        db.query(
            PostsDatabaseHelper.TABLE_POSTS,
            null,
            "id = ?",
            arrayOf(postId),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toSpacePost() else null
        }
    }

    override fun insertOrReplacePost(post: SpacePost) {
        val db = dbHelper.writableDatabase
        db.insertWithOnConflict(
            PostsDatabaseHelper.TABLE_POSTS,
            null,
            post.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    override fun upsertPostsPreservingState(newPosts: List<SpacePost>, protectedPostIds: Set<String>) {
        if (newPosts.isEmpty()) return
        val db = dbHelper.writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            newPosts.forEach { incoming ->
                val existing = queryPostInternal(db, incoming.id)
                val merged = if (existing == null) {
                    incoming.copy(cachedAt = now)
                } else if (existing.isUserCreated || incoming.id in protectedPostIds) {
                    // Preserve optimistic local edits/interactions while refreshing metadata
                    existing.copy(
                        title = if (existing.isUserCreated) existing.title else incoming.title,
                        summary = if (existing.isUserCreated) existing.summary else incoming.summary,
                        contentHtml = if (existing.isUserCreated) existing.contentHtml else incoming.contentHtml,
                        imageUrl = if (existing.isUserCreated) existing.imageUrl else incoming.imageUrl,
                        cachedAt = now
                    )
                } else {
                    incoming.copy(
                        likeCount = maxOf(incoming.likeCount, existing.likeCount),
                        shareCount = maxOf(incoming.shareCount, existing.shareCount),
                        isLiked = existing.isLiked,
                        isShared = existing.isShared,
                        isBookmarked = existing.isBookmarked,
                        lastViewedAt = existing.lastViewedAt,
                        cachedAt = now
                    )
                }
                db.insertWithOnConflict(
                    PostsDatabaseHelper.TABLE_POSTS,
                    null,
                    merged.toContentValues(),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun updatePost(postId: String, transform: (SpacePost) -> SpacePost): SpacePost? {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val current = queryPostInternal(db, postId) ?: return null
            val updated = transform(current)
            db.insertWithOnConflict(
                PostsDatabaseHelper.TABLE_POSTS,
                null,
                updated.toContentValues(),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            db.setTransactionSuccessful()
            return updated
        } finally {
            db.endTransaction()
        }
    }

    override fun markPostViewed(postId: String, viewedAt: Long) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("last_viewed_at", viewedAt)
        }
        db.update(
            PostsDatabaseHelper.TABLE_POSTS,
            values,
            "id = ?",
            arrayOf(postId)
        )
    }

    override fun evictOldPosts(
        ttlCutoffMillis: Long,
        minRetainedPosts: Int,
        maxCachedPosts: Int,
        protectedPostIds: Set<String>
    ): Int {
        val db = dbHelper.writableDatabase
        var evictedCount = 0
        db.beginTransaction()
        try {
            val allPosts = getAllPostsInternal(db)
            val totalCount = allPosts.size
            if (totalCount <= minRetainedPosts) {
                db.setTransactionSuccessful()
                return 0
            }

            // Never evict user-created, bookmarked, or pending-interaction posts
            val evictable = allPosts
                .filter { !it.isUserCreated && !it.isBookmarked && it.id !in protectedPostIds }
                // Least recently used first, then oldest cached first
                .sortedWith(compareBy<SpacePost> { it.lastViewedAt }.thenBy { it.cachedAt })

            val maxAllowedRemovals = (totalCount - minRetainedPosts).coerceAtLeast(0)
            val toRemove = linkedSetOf<String>()

            // 1. TTL eviction (respecting minimum threshold)
            for (post in evictable) {
                if (toRemove.size >= maxAllowedRemovals) break
                if (post.cachedAt in 1 until ttlCutoffMillis) {
                    toRemove.add(post.id)
                }
            }

            // 2. LRU eviction if still above maxCachedPosts
            val remainingAfterTtl = totalCount - toRemove.size
            if (remainingAfterTtl > maxCachedPosts) {
                val extraNeeded = (remainingAfterTtl - maxCachedPosts)
                    .coerceAtMost(maxAllowedRemovals - toRemove.size)
                for (post in evictable) {
                    if (extraNeeded <= 0 || toRemove.size >= maxAllowedRemovals) break
                    if (post.id !in toRemove) {
                        toRemove.add(post.id)
                        if (totalCount - toRemove.size <= maxCachedPosts) break
                    }
                }
            }

            toRemove.forEach { postId ->
                evictedCount += db.delete(
                    PostsDatabaseHelper.TABLE_POSTS,
                    "id = ?",
                    arrayOf(postId)
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return evictedCount
    }

    private fun queryPostInternal(db: SQLiteDatabase, postId: String): SpacePost? {
        db.query(
            PostsDatabaseHelper.TABLE_POSTS,
            null,
            "id = ?",
            arrayOf(postId),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toSpacePost() else null
        }
    }

    private fun getAllPostsInternal(db: SQLiteDatabase): List<SpacePost> {
        val posts = mutableListOf<SpacePost>()
        db.query(
            PostsDatabaseHelper.TABLE_POSTS,
            null,
            null,
            null,
            null,
            null,
            "is_user_created DESC, published_at DESC, sort_order DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                posts.add(cursor.toSpacePost())
            }
        }
        return posts
    }

    private fun SpacePost.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("title", title)
        put("summary", summary)
        put("content_html", contentHtml)
        put("image_url", imageUrl)
        put("news_site", newsSite)
        put("published_at", publishedAt)
        put("url", url)
        put("like_count", likeCount)
        put("share_count", shareCount)
        put("is_liked", if (isLiked) 1 else 0)
        put("is_shared", if (isShared) 1 else 0)
        put("is_bookmarked", if (isBookmarked) 1 else 0)
        put("is_user_created", if (isUserCreated) 1 else 0)
        put("attachment_count", attachmentCount)
        put("cached_at", cachedAt)
        put("last_viewed_at", lastViewedAt)
        put("sort_order", sortOrder)
    }

    private fun Cursor.toSpacePost(): SpacePost = SpacePost(
        id = getString(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")),
        summary = getString(getColumnIndexOrThrow("summary")),
        contentHtml = getString(getColumnIndexOrThrow("content_html")),
        imageUrl = getString(getColumnIndexOrThrow("image_url")),
        newsSite = getString(getColumnIndexOrThrow("news_site")),
        publishedAt = getString(getColumnIndexOrThrow("published_at")),
        url = getString(getColumnIndexOrThrow("url")),
        likeCount = getInt(getColumnIndexOrThrow("like_count")),
        shareCount = getInt(getColumnIndexOrThrow("share_count")),
        isLiked = getInt(getColumnIndexOrThrow("is_liked")) == 1,
        isShared = getInt(getColumnIndexOrThrow("is_shared")) == 1,
        isBookmarked = getInt(getColumnIndexOrThrow("is_bookmarked")) == 1,
        isUserCreated = getInt(getColumnIndexOrThrow("is_user_created")) == 1,
        attachmentCount = getInt(getColumnIndexOrThrow("attachment_count")),
        cachedAt = getLong(getColumnIndexOrThrow("cached_at")),
        lastViewedAt = getLong(getColumnIndexOrThrow("last_viewed_at")),
        sortOrder = getLong(getColumnIndexOrThrow("sort_order"))
    )
}

class SqliteUserInteractionsDao(private val dbHelper: PostsDatabaseHelper) : UserInteractionsDao {

    override fun getAllInteractionsOrdered(): List<UserInteraction> {
        val result = mutableListOf<UserInteraction>()
        val db = dbHelper.readableDatabase
        db.query(
            PostsDatabaseHelper.TABLE_INTERACTIONS,
            null,
            null,
            null,
            null,
            null,
            "db_id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toUserInteraction())
            }
        }
        return result
    }

    override fun getPendingOrFailedInteractionsOrdered(): List<UserInteraction> {
        val result = mutableListOf<UserInteraction>()
        val db = dbHelper.readableDatabase
        db.query(
            PostsDatabaseHelper.TABLE_INTERACTIONS,
            null,
            "status IN (?, ?)",
            arrayOf(InteractionStatus.PENDING.name, InteractionStatus.FAILED.name),
            null,
            null,
            "db_id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursor.toUserInteraction())
            }
        }
        return result
    }

    override fun getActivePostIds(): Set<String> {
        val ids = mutableSetOf<String>()
        val db = dbHelper.readableDatabase
        db.query(
            true,
            PostsDatabaseHelper.TABLE_INTERACTIONS,
            arrayOf("post_id"),
            "status IN (?, ?)",
            arrayOf(InteractionStatus.PENDING.name, InteractionStatus.FAILED.name),
            null,
            null,
            null,
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                ids.add(cursor.getString(0))
            }
        }
        return ids
    }

    override fun enqueue(interaction: UserInteraction): UserInteraction {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("request_id", interaction.id)
            put("post_id", interaction.postId)
            put("user_id", interaction.userId)
            put("type", interaction.type.name)
            put("payload", interaction.payload)
            put("timestamp", interaction.timestamp)
            put("updated_at", interaction.updatedAt)
            put("failure_count", interaction.failureCount)
            put("status", interaction.status.name)
        }
        val rowId = db.insertWithOnConflict(
            PostsDatabaseHelper.TABLE_INTERACTIONS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        return interaction.copy(dbId = rowId)
    }

    override fun deleteByRequestId(requestId: String) {
        val db = dbHelper.writableDatabase
        db.delete(
            PostsDatabaseHelper.TABLE_INTERACTIONS,
            "request_id = ?",
            arrayOf(requestId)
        )
    }

    override fun updateStatus(
        requestId: String,
        status: InteractionStatus,
        failureCount: Int,
        updatedAt: Long
    ) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("status", status.name)
            put("failure_count", failureCount)
            put("updated_at", updatedAt)
        }
        db.update(
            PostsDatabaseHelper.TABLE_INTERACTIONS,
            values,
            "request_id = ?",
            arrayOf(requestId)
        )
    }

    private fun Cursor.toUserInteraction(): UserInteraction = UserInteraction(
        dbId = getLong(getColumnIndexOrThrow("db_id")),
        id = getString(getColumnIndexOrThrow("request_id")),
        postId = getString(getColumnIndexOrThrow("post_id")),
        userId = getString(getColumnIndexOrThrow("user_id")),
        type = InteractionType.valueOf(getString(getColumnIndexOrThrow("type"))),
        payload = getString(getColumnIndexOrThrow("payload")),
        timestamp = getLong(getColumnIndexOrThrow("timestamp")),
        updatedAt = getLong(getColumnIndexOrThrow("updated_at")),
        failureCount = getInt(getColumnIndexOrThrow("failure_count")),
        status = InteractionStatus.valueOf(getString(getColumnIndexOrThrow("status")))
    )
}
