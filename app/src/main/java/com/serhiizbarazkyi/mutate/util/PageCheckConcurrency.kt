package com.serhiizbarazkyi.mutate.util

import android.util.Log
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.data.NetworkClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object PageCheckLocks {
    private class LockEntry {
        val mutex = Mutex()
        var refCount = 0
    }

    private val pageMutexes = ConcurrentHashMap<Long, LockEntry>()

    suspend fun <T> withPageLock(pageId: Long, block: suspend () -> T): T {
        if (pageId <= 0L) return block()
        val entry = pageMutexes.compute(pageId) { _, existing ->
            (existing ?: LockEntry()).apply { refCount++ }
        }!!
        try {
            return entry.mutex.withLock {
                block()
            }
        } finally {
            pageMutexes.computeIfPresent(pageId) { _, existing ->
                if (existing === entry) {
                    existing.refCount--
                    if (existing.refCount <= 0) null else existing
                } else {
                    existing
                }
            }
        }
    }

    fun removeLock(pageId: Long) {
        if (pageId > 0L) {
            pageMutexes.computeIfPresent(pageId) { _, existing ->
                if (existing.refCount <= 0) null else existing
            }
        }
    }
}

/**
 * Checks a list of pages in parallel with two concurrent limits:
 * - globally no more than [globalConcurrency] requests at once (to avoid
 *   overloading the device network/CPU);
 * - for a SINGLE domain no more than [perDomainConcurrency] requests at once —
 *   otherwise several tracked pages on the same site would hit it with
 *   multiple parallel requests, which is at least impolite to the target server.
 *
  * [onPageStarted]/[onPageFinished] — hooks for UI state (e.g.
 * `refreshingPages[page.id] = true/false` in ViewModel); Worker simply
 * does not pass them because it does not need UI state.
 */
suspend fun checkPagesConcurrently(
    pages: List<WebPage>,
    checker: PageChecker,
    notify: Boolean,
    globalConcurrency: Int = 4,
    perDomainConcurrency: Int = 2,
    onPageStarted: (WebPage) -> Unit = {},
    onPageFinished: (WebPage) -> Unit = {}
): List<Pair<WebPage, PageChecker.CheckResult>> {
    val globalSemaphore = Semaphore(globalConcurrency)
    val domainSemaphores = ConcurrentHashMap<String, Semaphore>()

    fun semaphoreFor(domain: String): Semaphore =
        domainSemaphores.computeIfAbsent(domain) { Semaphore(perDomainConcurrency) }

    val results = supervisorScope {
        pages.map { page ->
            async {
                val domain = getDomain(page.url)
                // Acquire the per-domain semaphore first to prevent a single domain from
                // consuming all global semaphore permits and starving other hosts.
                semaphoreFor(domain).withPermit {
                    globalSemaphore.withPermit {
                        onPageStarted(page)
                        try {
                            val result = withContext(Dispatchers.IO) {
                                checker.checkPage(page, notify = notify)
                            }
                            page to result
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            runCatching {
                                Log.e("PageCheckConcurrency", "Failed to check page ${page.id}: ${e.message}", e)
                            }
                            page to PageChecker.CheckResult.Failed(e.message)
                        } finally {
                            onPageFinished(page)
                        }
                    }
                }
            }
        }.awaitAll()
    }

    // Persist cookies to disk once after completing all concurrent requests
    NetworkClient.flushCookies()
    return results
}
