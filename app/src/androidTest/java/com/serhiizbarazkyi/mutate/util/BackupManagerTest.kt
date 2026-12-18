package com.serhiizbarazkyi.mutate.util

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serhiizbarazkyi.mutate.AppDatabase
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.WebPageDao
import com.serhiizbarazkyi.mutate.withEncryptedSecrets
import kotlinx.coroutines.runBlocking
import android.content.Context
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.GeneralSecurityException

@RunWith(AndroidJUnit4::class)
class BackupManagerTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: WebPageDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.webPageDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun seedSampleData(): Long {
        val pageId = dao.insertWebPage(
            WebPage(
                url = "https://example.com/item?id=42",
                name = "Test Monitor",
                lastChecked = 1_700_000_000_000L,
                hasChanges = true,
                checkIntervalMin = 30L,
                cssSelector = ".price",
                ignoreSelector = ".ads",
                regexPattern = "\\d+",
                keywords = "in stock",
                triggerType = TriggerType.PRICE_DROP,
                category = "Shopping",
                notifyOnErrors = true,
                isActive = true,
                lastEtag = "\"etag-1\"",
                lastModifiedHeader = "Wed, 21 Oct 2026 07:28:00 GMT",
                lastStatusCode = 200,
                lastResponseTimeMs = 240L,
                lastContentLengthBytes = 1024L,
                colorTag = 1,
                autoArchive = true,
                isDesktopMode = true,
                isPinned = true,
                isCustomSchedule = true,
                scheduleDays = 31,
                scheduleStartHour = 8,
                scheduleEndHour = 20,
                proxyType = 1,
                proxyHost = "127.0.0.1",
                proxyPort = 8080,
                proxyUsername = "user",
                proxyPassword = "secret",
                customHeaders = "X-Test: 1",
                isAdaptivePolling = false,
                useJsRender = true,
                triggerTypes = "${TriggerType.PRICE_DROP.code},${TriggerType.KEYWORD_APPEARED.code}",
                numericThreshold = "100",
                keywordDisappeared = "sold out",
                numericGreaterThan = "200",
                jsRenderDelaySeconds = 3,
                minChangeWords = 5,
                createdAt = 1_699_000_000_000L,
                lastChangedAt = 1_699_500_000_000L,
                errorSince = 0L,
                hasUnreadError = false
            ).withEncryptedSecrets()
        )
        dao.insertOrUpdateContent(
            WebPageContent(
                pageId = pageId,
                lastContent = "Price: 899 USD",
                oldContent = "Price: 999 USD"
            )
        )
        dao.insertSnapshot(
            PageSnapshot(
                pageId = pageId,
                timestamp = 1_699_500_000_000L,
                addedCount = 1,
                removedCount = 1,
                addedText = "Price: 899 USD",
                removedText = "Price: 999 USD",
                archiveUrl = "https://web.archive.org/web/2026/https://example.com/item?id=42"
            )
        )
        return pageId
    }

    @Test
    fun plainBackup_roundTripPreservesPagesContentsAndSnapshots() = runBlocking {
        val originalPageId = seedSampleData()

        val output = ByteArrayOutputStream()
        BackupManager.exportStreaming(dao, output, password = null)
        val bytes = output.toByteArray()

        assertFalse(BackupManager.isStreamEncrypted(ByteArrayInputStream(bytes)))

        val imported = BackupManager.importFromStream(ByteArrayInputStream(bytes), password = null)

        assertEquals(1, imported.pages.size)
        assertEquals(listOf(originalPageId), imported.originalPageIds)
        assertTrue(imported.secretsExcluded)

        val page = imported.pages.first()
        assertEquals("Test Monitor", page.name)
        assertEquals("https://example.com/item?id=42", page.url)
        assertEquals(TriggerType.PRICE_DROP, page.triggerType)
        assertEquals("${TriggerType.PRICE_DROP.code},${TriggerType.KEYWORD_APPEARED.code}", page.triggerTypes)
        assertEquals("Shopping", page.category)
        assertEquals(30L, page.checkIntervalMin)
        assertEquals(".price", page.cssSelector)
        assertEquals(".ads", page.ignoreSelector)
        assertEquals("\\d+", page.regexPattern)
        assertEquals("", page.customHeaders)
        assertEquals("", page.proxyUsername)
        assertEquals("", page.proxyPassword)
        assertEquals(1, page.proxyType)
        assertEquals("127.0.0.1", page.proxyHost)
        assertEquals(8080, page.proxyPort)
        assertEquals(3, page.jsRenderDelaySeconds)
        assertEquals(5, page.minChangeWords)
        assertEquals(1_699_000_000_000L, page.createdAt)
        assertEquals(1_699_500_000_000L, page.lastChangedAt)

        assertEquals(1, imported.contents.size)
        assertEquals("Price: 899 USD", imported.contents.first().lastContent)
        assertEquals("Price: 999 USD", imported.contents.first().oldContent)

        assertEquals(1, imported.snapshots.size)
        assertEquals(originalPageId, imported.snapshots.first().pageId)
        assertEquals(1_699_500_000_000L, imported.snapshots.first().timestamp)
        assertEquals("https://web.archive.org/web/2026/https://example.com/item?id=42", imported.snapshots.first().archiveUrl)
    }

    @Test
    fun encryptedBackup_roundTripAndPasswordValidation() = runBlocking {
        val originalPageId = seedSampleData()
        val password = "StrongPassword!2026"

        val output = ByteArrayOutputStream()
        BackupManager.exportStreaming(dao, output, password = password)
        val bytes = output.toByteArray()

        assertTrue(BackupManager.isStreamEncrypted(ByteArrayInputStream(bytes)))

        // Missing password must fail with GeneralSecurityException
        try {
            BackupManager.importFromStream(ByteArrayInputStream(bytes), password = null)
            fail("Expected GeneralSecurityException when password is missing")
        } catch (_: GeneralSecurityException) {
            // Expected
        }

        // Wrong password must fail AES-GCM tag verification
        try {
            BackupManager.importFromStream(ByteArrayInputStream(bytes), password = "WrongPassword")
            fail("Expected GeneralSecurityException when password is incorrect")
        } catch (_: GeneralSecurityException) {
            // Expected
        }

        val imported = BackupManager.importFromStream(ByteArrayInputStream(bytes), password = password)
        assertEquals(1, imported.pages.size)
        assertEquals(listOf(originalPageId), imported.originalPageIds)
        assertFalse(imported.secretsExcluded)
        assertEquals("Test Monitor", imported.pages.first().name)
        assertEquals("X-Test: 1", imported.pages.first().customHeaders)
        assertEquals("user", imported.pages.first().proxyUsername)
        assertEquals("secret", imported.pages.first().proxyPassword)
        assertEquals("Price: 899 USD", imported.contents.first().lastContent)
        assertEquals(1, imported.snapshots.size)
    }

    @Test
    fun importFromStream_handlesNullJsonFieldsAndRejectsUnsafeUrls() {
        val jsonWithNulls = """
            {
              "version": 1,
              "pages": [
                {
                  "id": 10,
                  "url": "https://example.com/ok",
                  "name": null,
                  "lastEtag": null,
                  "lastContent": "Hello",
                  "oldContent": null,
                  "proxyPort": 99999
                }
              ],
              "snapshots": [
                {
                  "pageId": 10,
                  "timestamp": 1700000000000,
                  "addedCount": 1,
                  "removedCount": 0,
                  "addedText": "Hello",
                  "removedText": null,
                  "archiveUrl": "javascript:alert(1)"
                }
              ]
            }
        """.trimIndent()

        val imported = BackupManager.importFromStream(
            ByteArrayInputStream(jsonWithNulls.toByteArray(Charsets.UTF_8)),
            cacheDir = ApplicationProvider.getApplicationContext<Context>().cacheDir
        )
        assertEquals(1, imported.pages.size)
        assertEquals("example.com", imported.pages.first().name)
        assertEquals(0, imported.pages.first().proxyPort)
        assertEquals("", imported.snapshots.first().archiveUrl)

        val unsafeUrlJson = """{"version":1,"pages":[{"id":1,"url":"file:///etc/passwd","name":"Bad"}],"snapshots":[]}"""
        try {
            BackupManager.importFromStream(ByteArrayInputStream(unsafeUrlJson.toByteArray(Charsets.UTF_8)))
            fail("Expected IllegalArgumentException for non-HTTP URL scheme")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }

    @Test
    fun encryptedBackup_importsLegacy100kPbkdf2EnvelopeWithoutIterationsField() {
        val password = "LegacyPassword123"
        val plainPayload = """{"version":1,"pages":[{"id":5,"url":"https://example.com/legacy","name":"Legacy"}],"snapshots":[]}"""
        val salt = ByteArray(16) { it.toByte() }
        val iv = ByteArray(12) { (it + 1).toByte() }

        val keySpec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
        val key = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(keySpec).encoded
        keySpec.clearPassword()

        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            javax.crypto.spec.SecretKeySpec(key, "AES"),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        val cipherBytes = cipher.doFinal(plainPayload.toByteArray(Charsets.UTF_8))

        val b64 = java.util.Base64.getEncoder()
        val legacyEnvelope = """{"version":1,"encrypted":true,"salt":"${b64.encodeToString(salt)}","iv":"${b64.encodeToString(iv)}","cipherText":"${b64.encodeToString(cipherBytes)}"}"""

        val imported = BackupManager.importFromStream(
            ByteArrayInputStream(legacyEnvelope.toByteArray(Charsets.UTF_8)),
            password = password,
            cacheDir = ApplicationProvider.getApplicationContext<Context>().cacheDir
        )
        assertEquals(1, imported.pages.size)
        assertEquals("Legacy", imported.pages.first().name)
    }

    @Test
    fun encryptedBackup_importsReorderedEnvelopeWhereCipherTextComesFirst() = runBlocking {
        val pageId = seedSampleData()
        val largeContent = "Long monitored paragraph text. ".repeat(800)
        dao.insertOrUpdateContent(
            WebPageContent(
                pageId = pageId,
                lastContent = largeContent,
                oldContent = "Previous content"
            )
        )

        val password = "ReorderedSecret!2026"
        val output = ByteArrayOutputStream()
        BackupManager.exportStreaming(dao, output, password = password)

        val originalEnvelope = JSONObject(output.toByteArray().toString(Charsets.UTF_8))
        val reorderedJson = """
            {
              "cipherText": ${JSONObject.quote(originalEnvelope.getString("cipherText"))},
              "iv": ${JSONObject.quote(originalEnvelope.getString("iv"))},
              "salt": ${JSONObject.quote(originalEnvelope.getString("salt"))},
              "iterations": ${originalEnvelope.getInt("iterations")},
              "encrypted": ${originalEnvelope.getBoolean("encrypted")},
              "version": ${originalEnvelope.getInt("version")}
            }
        """.trimIndent()
        val reorderedBytes = reorderedJson.toByteArray(Charsets.UTF_8)

        assertTrue(reorderedBytes.size > 16 * 1024)
        assertTrue(BackupManager.isStreamEncrypted(ByteArrayInputStream(reorderedBytes)))

        val cacheDir = ApplicationProvider.getApplicationContext<Context>().cacheDir
        val importedWithCache = BackupManager.importFromStream(
            ByteArrayInputStream(reorderedBytes),
            password = password,
            cacheDir = cacheDir
        )
        assertEquals(1, importedWithCache.pages.size)
        assertEquals("Test Monitor", importedWithCache.pages.first().name)
        assertEquals(largeContent, importedWithCache.contents.first().lastContent)
        assertEquals(1, importedWithCache.snapshots.size)

        val importedInMemory = BackupManager.importFromStream(
            ByteArrayInputStream(reorderedBytes),
            password = password,
            cacheDir = null
        )
        assertEquals(1, importedInMemory.pages.size)
        assertEquals(largeContent, importedInMemory.contents.first().lastContent)
    }

    @Test
    fun importFromStream_rejectsInvalidJsonWithoutPagesOrUnencryptedFlag() {
        val cacheDir = ApplicationProvider.getApplicationContext<Context>().cacheDir

        val missingPagesJson = """{"version":1,"hello":"world"}"""
        try {
            BackupManager.importFromStream(
                ByteArrayInputStream(missingPagesJson.toByteArray(Charsets.UTF_8)),
                cacheDir = cacheDir
            )
            fail("Expected IllegalArgumentException when pages array is missing")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val nonArrayPagesJson = """{"version":1,"pages":"invalid"}"""
        try {
            BackupManager.importFromStream(
                ByteArrayInputStream(nonArrayPagesJson.toByteArray(Charsets.UTF_8)),
                cacheDir = cacheDir
            )
            fail("Expected IllegalArgumentException when pages is not an array")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val malformedEncryptedJson = """{"version":1,"encrypted":true,"pages":[]}"""
        try {
            BackupManager.importFromStream(
                ByteArrayInputStream(malformedEncryptedJson.toByteArray(Charsets.UTF_8)),
                cacheDir = cacheDir
            )
            fail("Expected GeneralSecurityException when encrypted flag is true without valid envelope")
        } catch (_: GeneralSecurityException) {
            // Expected
        }

        val unsupportedVersionJson = """{"version":2,"pages":[],"snapshots":[]}"""
        try {
            BackupManager.importFromStream(
                ByteArrayInputStream(unsupportedVersionJson.toByteArray(Charsets.UTF_8)),
                cacheDir = cacheDir
            )
            fail("Expected IllegalArgumentException for unsupported backup version")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val validEmptyBackup = """{"version":1,"pages":[],"snapshots":[]}"""
        val emptyImported = BackupManager.importFromStream(
            ByteArrayInputStream(validEmptyBackup.toByteArray(Charsets.UTF_8)),
            cacheDir = cacheDir
        )
        assertTrue(emptyImported.pages.isEmpty())
        assertTrue(emptyImported.snapshots.isEmpty())
    }
}