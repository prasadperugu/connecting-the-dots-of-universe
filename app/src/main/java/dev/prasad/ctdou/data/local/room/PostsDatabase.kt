package dev.prasad.ctdou.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import dev.prasad.ctdou.data.local.AuthorArticlesDao
import dev.prasad.ctdou.data.local.CanvasNotesDao
import dev.prasad.ctdou.data.local.PostsDao
import dev.prasad.ctdou.data.local.UserInteractionsDao

@Database(
    entities = [
        PostEntity::class,
        UserInteractionEntity::class,
        AuthorArticleEntity::class,
        CanvasNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PostsDatabase : RoomDatabase() {
    abstract fun postsDao(): PostsDao
    abstract fun userInteractionsDao(): UserInteractionsDao
    abstract fun authorArticlesDao(): AuthorArticlesDao
    abstract fun canvasNotesDao(): CanvasNotesDao

    companion object {
        const val DATABASE_NAME = "ctdou_posts_room.db"
    }
}
