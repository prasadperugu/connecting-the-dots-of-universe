package dev.prasad.ctdou

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp
import dev.prasad.ctdou.di.ImageOkHttpClient
import okhttp3.OkHttpClient
import javax.inject.Inject

/**
 * Hilt entry point configuring:
 * - WorkManager with HiltWorkerFactory for @HiltWorker background sync
 * - Coil ImageLoader with a dedicated non-auth OkHttpClient and 150 MB disk cache (PDF p. 36)
 */
@HiltAndroidApp
class CtdouApp : Application(), Configuration.Provider, ImageLoaderFactory {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    @ImageOkHttpClient
    lateinit var imageOkHttpClient: OkHttpClient

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(imageOkHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L) // 150 MB disk cache (PDF p. 36)
                    .build()
            }
            .crossfade(true)
            .build()
}
