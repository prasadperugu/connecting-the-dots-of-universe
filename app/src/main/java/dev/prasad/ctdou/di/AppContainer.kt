package dev.prasad.ctdou.di

import android.content.Context
import dev.prasad.ctdou.data.local.PostsDatabaseHelper
import dev.prasad.ctdou.data.local.SpaceNewsLocalDataSource
import dev.prasad.ctdou.data.local.SqlitePostsDao
import dev.prasad.ctdou.data.local.SqliteUserInteractionsDao
import dev.prasad.ctdou.data.remote.SpaceNewsRemoteDataSource
import dev.prasad.ctdou.data.repository.SpaceNewsRepository

class AppContainer(context: Context) {
    private val dbHelper = PostsDatabaseHelper(context)
    private val postsDao = SqlitePostsDao(dbHelper)
    private val userInteractionsDao = SqliteUserInteractionsDao(dbHelper)

    val localDataSource = SpaceNewsLocalDataSource(postsDao, userInteractionsDao)
    val remoteDataSource = SpaceNewsRemoteDataSource()
    val spaceNewsRepository = SpaceNewsRepository(localDataSource, remoteDataSource)
}
