package dev.prasad.ctdou.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.prasad.ctdou.data.local.AuthorArticlesDao
import dev.prasad.ctdou.data.local.CanvasNotesDao
import dev.prasad.ctdou.data.local.PostsDao
import dev.prasad.ctdou.data.local.UserInteractionsDao
import dev.prasad.ctdou.data.local.room.PostsDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providePostsDatabase(
        @ApplicationContext context: Context
    ): PostsDatabase = Room.databaseBuilder(
        context,
        PostsDatabase::class.java,
        PostsDatabase.DATABASE_NAME
    )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    @Provides
    fun providePostsDao(database: PostsDatabase): PostsDao = database.postsDao()

    @Provides
    fun provideUserInteractionsDao(database: PostsDatabase): UserInteractionsDao =
        database.userInteractionsDao()

    @Provides
    fun provideAuthorArticlesDao(database: PostsDatabase): AuthorArticlesDao =
        database.authorArticlesDao()

    @Provides
    fun provideCanvasNotesDao(database: PostsDatabase): CanvasNotesDao =
        database.canvasNotesDao()
}
