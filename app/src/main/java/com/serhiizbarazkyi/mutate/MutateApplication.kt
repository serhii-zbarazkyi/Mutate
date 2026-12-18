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
                        .map { it.withDecryptedSecrets() }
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
        return ImageLoader.Builder(this)
            .okHttpClient { NetworkClient.plainNoCookieClient }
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