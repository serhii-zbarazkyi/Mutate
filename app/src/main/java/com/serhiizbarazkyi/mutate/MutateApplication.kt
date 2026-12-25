package com.serhiizbarazkyi.mutate

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.serhiizbarazkyi.mutate.data.AddSiteDraftStore
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.data.WebPageRepository
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.IcoDecoder
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.buffer
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MutateApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var preloadedPages: List<WebPage>? = null
        private set

    fun consumePreloadedPages(): List<WebPage>? {
        val pages = preloadedPages
        preloadedPages = null
        return pages
    }

    @Volatile
    var preloadedPreferences: UserPreferences? = null
        private set

    @Volatile
    private var prefsDeferred: kotlinx.coroutines.Deferred<UserPreferences?>? = null

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(com.serhiizbarazkyi.mutate.util.LanguageHelper.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        // Preload DataStore, Room, and Coil on IO while the OS launches the first Activity.
        val prefsRepository = UserPreferencesRepository(this@MutateApplication)
        val deferred = appScope.async {
            runCatching {
                prefsRepository.userPreferencesFlow.first()
            }.getOrNull()
        }
        prefsDeferred = deferred

        appScope.launch {
            val pagesDeferred = async {
                runCatching {
                    AppDatabase.getDatabase(this@MutateApplication).webPageDao()
                        .getAllWebPagesOrdered()
                        .map { WebPageRepository.decryptPageWithCache(it) }
                }.getOrNull()
            }
            launch {
                runCatching { Coil.imageLoader(this@MutateApplication) }
            }
            launch {
                runCatching { AddSiteDraftStore.loadDraft(this@MutateApplication) }
            }
            launch {
                runCatching {
                    com.serhiizbarazkyi.mutate.util.BackupManager.cleanupStaleTempFiles(cacheDir)
                }
            }
            preloadedPreferences = deferred.await()
            preloadedPages = pagesDeferred.await()

            // Keep cached preferences live so Activity recreation never sees stale onboarding/theme state
            prefsRepository.userPreferencesFlow.collect { latest ->
                preloadedPreferences = latest
            }
        }
    }

    suspend fun awaitPreloadedPreferences(): UserPreferences? {
        return preloadedPreferences ?: prefsDeferred?.await()
    }

    override fun newImageLoader(): ImageLoader {
        val faviconClient = NetworkClient.plainNoCookieClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", NetworkClient.MOBILE_USER_AGENT)
                    .header(
                        "Accept",
                        "image/webp,image/png,image/x-icon,image/vnd.microsoft.icon,image/*;q=0.8,*/*;q=0.1"
                    )
                    .build()
                val response = chain.proceed(request)
                val contentLength = response.body.contentLength()
                if (contentLength > FaviconStore.MAX_FAVICON_BYTES) {
                    response.close()
                    throw IOException("Favicon exceeds size limit")
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                if (contentType.contains("svg") ||
                    contentType.contains("text/html") ||
                    contentType.contains("application/xhtml")
                ) {
                    response.close()
                    throw IOException("Unsupported favicon content type: $contentType")
                }
                if (contentLength < 0L) {
                    val originalBody = response.body
                    val boundedSource = object : ForwardingSource(originalBody.source()) {
                        private var totalRead = 0L

                        override fun read(sink: Buffer, byteCount: Long): Long {
                            val bytesRead = super.read(sink, byteCount)
                            if (bytesRead > 0L) {
                                totalRead += bytesRead
                                if (totalRead > FaviconStore.MAX_FAVICON_BYTES) {
                                    throw IOException("Favicon exceeds size limit")
                                }
                            }
                            return bytesRead
                        }
                    }.buffer()
                    response.newBuilder()
                        .body(boundedSource.asResponseBody(originalBody.contentType(), -1L))
                        .build()
                } else {
                    response
                }
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient { faviconClient }
            .components {
                add(IcoDecoder.Factory())
            }
            .respectCacheHeaders(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(20L * 1024 * 1024)
                    .build()
            }
            .build()
    }
}