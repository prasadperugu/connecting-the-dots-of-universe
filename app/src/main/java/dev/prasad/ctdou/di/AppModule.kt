package dev.prasad.ctdou.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.prasad.ctdou.data.remote.RetrofitSpaceNewsRemoteDataSource
import dev.prasad.ctdou.data.remote.SpaceNewsRemoteDataSource
import dev.prasad.ctdou.data.repository.DataStoreUserRepository
import dev.prasad.ctdou.data.repository.TokenProvider
import dev.prasad.ctdou.data.repository.UserRepository
import dev.prasad.ctdou.data.sync.SyncScheduler
import dev.prasad.ctdou.data.sync.WorkManagerSyncScheduler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindingsModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: DataStoreUserRepository): UserRepository

    @Binds
    @Singleton
    abstract fun bindTokenProvider(impl: DataStoreUserRepository): TokenProvider

    @Binds
    @Singleton
    abstract fun bindRemoteDataSource(
        impl: RetrofitSpaceNewsRemoteDataSource
    ): SpaceNewsRemoteDataSource

    @Binds
    @Singleton
    abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler
}

@Module
@InstallIn(SingletonComponent::class)
object AppCoroutinesModule {

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
}
