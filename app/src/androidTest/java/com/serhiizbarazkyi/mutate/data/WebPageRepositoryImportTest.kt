package com.serhiizbarazkyi.mutate.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serhiizbarazkyi.mutate.AppDatabase
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.withDecryptedSecrets
import com.serhiizbarazkyi.mutate.withEncryptedSecrets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WebPageRepositoryImportTest {

    private lateinit var context: Context
    private lateinit var repository: WebPageRepository
    private val createdPageIds = mutableSetOf<Long>()
    private val tempFiles = mutableListOf<File>()
    private val uniqueTestUrl = "https://import-test-${System.currentTimeMillis()}.example.com/item"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = WebPageRepository(context)
    }

    @After
    fun tearDown() = runBlocking {
        if (createdPageIds.isNotEmpty()) {
            AppDatabase.getDatabase(context).webPageDao().deletePagesByIds(createdPageIds)
        }
        tempFiles.forEach { runCatching { it.delete() } }
    }

    @Test
    fun importBackupFromUri_mergesCompositeKeyPreservesSecretsAndDeduplicatesSnapshots() = runBlocking {
        val dao = AppDatabase.getDatabase(context).webPageDao()

        val existingId = dao.insertWebPage(
            WebPage(
                name = "Original Secret Monitor",
                url = uniqueTestUrl,
                lastChecked = 1_000L,
                cssSelector = ".price",
                triggerType = TriggerType.PRICE_DROP,
                triggerTypes = "${TriggerType.PRICE_DROP.code}",
                proxyType = 1,
                proxyHost = "127.0.0.1",
                proxyPort = 8080,
                proxyUsername = "secret-user",
                proxyPassword = "secret-password",
                customHeaders = "Authorization: Bearer secret-token",
                createdAt = 500L
            ).withEncryptedSecrets()
        )
        createdPageIds.add(existingId)
        dao.insertOrUpdateContent(
            WebPageContent(pageId = existingId, lastContent = "Price: 900 USD", oldContent = "")
        )
        dao.insertSnapshot(
            PageSnapshot(
                pageId = existingId,
                timestamp = 2_000L,
                addedCount = 1,
                removedCount = 1,
                addedText = "Price: 900 USD",
                removedText = "Price: 1000 USD"
            )
        )

        val backupJson = """
            {
              "version": 1,
              "secretsExcluded": true,
              "pages": [
                {
                  "id": 777,
                  "name": "Updated Monitor Name",
                  "url": "$uniqueTestUrl",
                  "cssSelector": ".price",
                  "triggerType": ${TriggerType.PRICE_DROP.code},
                  "triggerTypes": "${TriggerType.PRICE_DROP.code}",
                  "proxyType": 1,
                  "proxyHost": "127.0.0.1",
                  "proxyPort": 8080,
                  "proxyUsername": "",
                  "proxyPassword": "",
                  "customHeaders": "",
                  "lastContent": "Price: 850 USD",
                  "oldContent": "Price: 900 USD",
                  "lastChecked": 3000
                }
              ],
              "snapshots": [
                {
                  "pageId": 777,
                  "timestamp": 2000,
                  "addedCount": 1,
                  "removedCount": 1,
                  "addedText": "Price: 900 USD",
                  "removedText": "Price: 1000 USD",
                  "archiveUrl": ""
                },
                {
                  "pageId": 777,
                  "timestamp": 3000,
                  "addedCount": 1,
                  "removedCount": 1,
                  "addedText": "Price: 850 USD",
                  "removedText": "Price: 900 USD",
                  "archiveUrl": ""
                }
              ]
            }
        """.trimIndent()

        val tempFile = File.createTempFile("repo_import_", ".json", context.cacheDir).also {
            it.writeText(backupJson, Charsets.UTF_8)
            tempFiles.add(it)
        }

        val result = repository.importBackupFromUri(Uri.fromFile(tempFile), password = null)
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())

        val updatedPage = dao.getPageById(existingId)!!.withDecryptedSecrets()
        assertEquals("Updated Monitor Name", updatedPage.name)
        assertEquals("secret-user", updatedPage.proxyUsername)
        assertEquals("secret-password", updatedPage.proxyPassword)
        assertEquals("Authorization: Bearer secret-token", updatedPage.customHeaders)
        assertEquals(500L, updatedPage.createdAt)
        assertEquals(3_000L, updatedPage.lastChangedAt)

        val updatedContent = dao.getContentForPage(existingId)!!
        assertEquals("Price: 850 USD", updatedContent.lastContent)
        assertEquals("Price: 900 USD", updatedContent.oldContent)

        val snapshots = dao.getSnapshotsForPage(existingId).first()
        assertEquals(2, snapshots.size)
        assertEquals(listOf(3_000L, 2_000L), snapshots.map { it.timestamp })

        val olderBackupWithoutSnapshots = """
            {
              "version": 1,
              "secretsExcluded": true,
              "pages": [
                {
                  "id": 777,
                  "name": "Updated Again",
                  "url": "$uniqueTestUrl",
                  "cssSelector": ".price",
                  "triggerType": ${TriggerType.PRICE_DROP.code},
                  "triggerTypes": "${TriggerType.PRICE_DROP.code}",
                  "lastChangedAt": 0
                }
              ],
              "snapshots": []
            }
        """.trimIndent()
        val secondFile = File.createTempFile("repo_import_preserve_", ".json", context.cacheDir).also {
            it.writeText(olderBackupWithoutSnapshots, Charsets.UTF_8)
            tempFiles.add(it)
        }
        val secondResult = repository.importBackupFromUri(Uri.fromFile(secondFile), password = null)
        assertTrue(secondResult.isSuccess)
        assertEquals(3_000L, dao.getPageById(existingId)!!.lastChangedAt)
    }
}