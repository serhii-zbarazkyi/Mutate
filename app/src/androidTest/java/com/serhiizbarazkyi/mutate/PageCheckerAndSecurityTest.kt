package com.serhiizbarazkyi.mutate

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.util.ExternalAlertDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(AndroidJUnit4::class)
class PageCheckerAndSecurityTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var dao: WebPageDao

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.webPageDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun userPreferences_autoBackupDisabledByDefault() {
        val defaults = UserPreferences()
        assertFalse(defaults.autoBackupEnabled)
        assertFalse(defaults.autoBackupPasswordProtected)
    }

    @Test
    fun pageChecker_handlesBaseline304NoiseOnlyChangeRealDiffAndRecovery() = runBlocking {
        val responses = ArrayDeque(
            listOf(
                http200("<html><body><p>Headline item one. Detailed article text here.</p><p>5 хвилин тому</p></body></html>", etag = "\"v1\""),
                http304(),
                http200("<html><body><p>Headline item one. Detailed article text here.</p><p>6 хвилин тому</p></body></html>", etag = "\"v2\""),
                http200("<html><body><p>Headline item one. Detailed article text here.</p><p>Breaking news update published today.</p></body></html>", etag = "\"v3\""),
                http503(),
                http200("<html><body><p>Headline item one. Detailed article text here.</p><p>Breaking news update published today.</p></body></html>", etag = "\"v3\"")
            )
        )

        val server = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        val serverThread = thread {
            server.use { ss ->
                ss.soTimeout = 10_000
                while (responses.isNotEmpty()) {
                    ss.accept().use { socket ->
                        val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val nextResponse = responses.removeFirstOrNull() ?: http503()
                        socket.getOutputStream().write(nextResponse.toByteArray(Charsets.UTF_8))
                        socket.getOutputStream().flush()
                    }
                }
            }
        }

        val testUrl = "http://127.0.0.1:${server.localPort}/news"
        val pageId = dao.insertWebPage(
            WebPage(
                name = "Local News",
                url = testUrl,
                lastChecked = 0L,
                useJsRender = false,
                triggerType = TriggerType.ANY_CHANGE,
                triggerTypes = "${TriggerType.ANY_CHANGE.code},${TriggerType.PAGE_AVAILABLE.code}"
            )
        )
        dao.insertOrUpdateContent(WebPageContent(pageId = pageId))

        val prefs = UserPreferences(
            deviceNotificationsEnabled = false,
            historyRetentionDays = 30
        )
        val checker = PageChecker(
            context = context,
            dao = dao,
            preferencesRepository = UserPreferencesRepository(context),
            notificationHelper = null,
            isManualCheck = true,
            preloadedPrefs = prefs
        )

        // 1. Baseline saved
        val initial = dao.getPageById(pageId)!!
        assertEquals(PageChecker.CheckResult.BaselineSaved, checker.checkPage(initial, notify = false))

        // 2. 304 Not Modified
        val afterBaseline = dao.getPageById(pageId)!!
        assertEquals("\"v1\"", afterBaseline.lastEtag)
        assertEquals(PageChecker.CheckResult.Unchanged, checker.checkPage(afterBaseline, notify = false))

        // 3. Noise-only time-ago change must NOT create an empty 0/0 snapshot
        assertEquals(PageChecker.CheckResult.Unchanged, checker.checkPage(afterBaseline, notify = false))
        assertEquals(0, dao.getSnapshotsForPage(pageId).first().size)

        // 4. Real content change creates 1 snapshot
        val changedRes = checker.checkPage(afterBaseline, notify = false)
        assertTrue(changedRes is PageChecker.CheckResult.Changed)
        assertEquals(1, dao.getSnapshotsForPage(pageId).first().size)
        assertTrue(dao.getPageById(pageId)!!.hasChanges)

        // 5. 503 failure sets error status and unread flag
        val failedRes = checker.checkPage(afterBaseline, notify = false)
        assertTrue(failedRes is PageChecker.CheckResult.Failed)
        val failedPage = dao.getPageById(pageId)!!
        assertEquals(503, failedPage.lastStatusCode)
        assertTrue(failedPage.hasUnreadError)

        // 6. Recovery with PAGE_AVAILABLE triggers recovery change and clears error
        val recoveredRes = checker.checkPage(failedPage, notify = false)
        assertTrue(recoveredRes is PageChecker.CheckResult.Changed)
        val recoveredPage = dao.getPageById(pageId)!!
        assertEquals(200, recoveredPage.lastStatusCode)
        assertFalse(recoveredPage.hasUnreadError)
        assertEquals(2, dao.getSnapshotsForPage(pageId).first().size)
        assertEquals(6L, recoveredPage.totalChecks)
        assertEquals(5L, recoveredPage.successChecks)
        assertEquals(1L, recoveredPage.notModifiedCount)

        serverThread.join(5_000)
    }

    @Test
    fun externalAlertDispatcher_postsWebhookPayloadOverHttp() = runBlocking {
        var receivedRequestLine = ""
        var receivedBody = ""
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val serverThread = thread {
            server.use { ss ->
                ss.soTimeout = 5_000
                ss.accept().use { socket ->
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                    receivedRequestLine = reader.readLine().orEmpty()
                    var contentLength = 0
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("Content-Length:", ignoreCase = true)) {
                            contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                        }
                    }
                    if (contentLength > 0) {
                        val buf = CharArray(contentLength)
                        var readTotal = 0
                        while (readTotal < contentLength) {
                            val r = reader.read(buf, readTotal, contentLength - readTotal)
                            if (r == -1) break
                            readTotal += r
                        }
                        receivedBody = String(buf, 0, readTotal)
                    }
                    val resp = "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nOK"
                    socket.getOutputStream().write(resp.toByteArray(Charsets.UTF_8))
                    socket.getOutputStream().flush()
                }
            }
        }

        val webhookUrl = "http://127.0.0.1:${server.localPort}/webhook"
        val result = ExternalAlertDispatcher.sendWebhook(
            webhookUrl = webhookUrl,
            siteName = "Demo Site",
            siteUrl = "https://example.com",
            changeSummary = "Price dropped"
        )
        serverThread.join(5_000)

        assertTrue(result.isSuccess)
        assertTrue(receivedRequestLine.startsWith("POST /webhook"))
        assertTrue(receivedBody.contains("\"siteName\":\"Demo Site\""))
        assertTrue(receivedBody.contains("\"change\":\"Price dropped\""))
    }

    private fun http200(html: String, etag: String): String {
        val bytes = html.toByteArray(Charsets.UTF_8)
        return "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/html; charset=utf-8\r\n" +
                "ETag: $etag\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Connection: close\r\n\r\n" +
                html
    }

    private fun http304(): String =
        "HTTP/1.1 304 Not Modified\r\n" +
                "ETag: \"v1\"\r\n" +
                "Connection: close\r\n\r\n"

    private fun http503(): String =
        "HTTP/1.1 503 Service Unavailable\r\n" +
                "Retry-After: 30\r\n" +
                "Content-Length: 11\r\n" +
                "Connection: close\r\n\r\n" +
                "Unavailable"
}