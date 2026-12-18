package com.serhiizbarazkyi.mutate

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serhiizbarazkyi.mutate.util.SecretCipher
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebPageDaoAndCryptoTest {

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

    @Test
    fun secretCipher_roundTripEncryptsAndRejectsUnprefixedPayload() {
        val secret = "123456:ABC-bot_token"
        val encrypted = SecretCipher.encrypt(secret)

        assertTrue(SecretCipher.isEncrypted(encrypted))
        assertFalse(SecretCipher.isEncrypted("unencrypted-payload"))
        assertNotEquals(secret, encrypted)
        assertEquals(secret, SecretCipher.decrypt(encrypted))
        assertNull(SecretCipher.decryptOrNull("unencrypted-payload"))
        assertEquals("", SecretCipher.decrypt("unencrypted-payload"))
        assertEquals(SecretCipher.DecryptResult.Empty, SecretCipher.decryptDetailed(""))
        val actualSuccess = SecretCipher.decryptDetailed(encrypted)
        assertTrue(actualSuccess is SecretCipher.DecryptResult.Success)
        if (actualSuccess is SecretCipher.DecryptResult.Success) {
            assertEquals(secret, actualSuccess.value)
        }
        assertEquals(SecretCipher.DecryptResult.Failed, SecretCipher.decryptDetailed("unencrypted-payload"))
        assertEquals(SecretCipher.DecryptResult.Failed, SecretCipher.decryptDetailed("enc:v1:corrupted-payload"))
        assertNull(SecretCipher.decryptOrNull("enc:v1:corrupted-payload"))
        assertEquals("", SecretCipher.decrypt("enc:v1:corrupted-payload"))
        assertEquals("", SecretCipher.encrypt(""))
        assertEquals("", SecretCipher.decrypt(""))
    }

    @Test
    fun webPageSecrets_roundTripPreservesCredentials() {
        val original = WebPage(
            name = "Protected",
            url = "https://example.com",
            lastChecked = 0L,
            proxyUsername = "proxy-user",
            proxyPassword = "p@ssword!",
            customHeaders = "Cookie: session=xyz\nAuthorization: Bearer abc"
        )

        val encrypted = original.withEncryptedSecrets()
        assertTrue(encrypted.proxyUsername.startsWith("enc:v1:"))
        assertTrue(encrypted.proxyPassword.startsWith("enc:v1:"))
        assertTrue(encrypted.customHeaders.startsWith("enc:v1:"))

        val decrypted = encrypted.withDecryptedSecrets()
        assertEquals(original.proxyUsername, decrypted.proxyUsername)
        assertEquals(original.proxyPassword, decrypted.proxyPassword)
        assertEquals(original.customHeaders, decrypted.customHeaders)
    }

    @Test
    fun daoFailureStatus_pinsErrorSinceAndClearsUnreadOnReadOrPause() = runBlocking {
        val pageId = dao.insertWebPage(
            WebPage(
                name = "Test",
                url = "https://example.com",
                lastChecked = 0L,
                isActive = true
            )
        )

        dao.updateCheckFailureStatus(pageId, lastChecked = 1000L, statusCode = 503, responseTimeMs = 120L, forceUnread = false)
        var page = dao.getPageById(pageId)!!
        assertEquals(1000L, page.errorSince)
        assertTrue(page.hasUnreadError)

        dao.markPageAsRead(pageId)
        page = dao.getPageById(pageId)!!
        assertFalse(page.hasUnreadError)
        assertEquals(1000L, page.errorSince)

        // Same status code without forceUnread keeps errorSince pinned and unread cleared
        dao.updateCheckFailureStatus(pageId, lastChecked = 2000L, statusCode = 503, responseTimeMs = 110L, forceUnread = false)
        page = dao.getPageById(pageId)!!
        assertEquals(1000L, page.errorSince)
        assertFalse(page.hasUnreadError)

        // New status code updates errorSince and marks unread again
        dao.updateCheckFailureStatus(pageId, lastChecked = 3000L, statusCode = 403, responseTimeMs = 95L, forceUnread = false)
        page = dao.getPageById(pageId)!!
        assertEquals(3000L, page.errorSince)
        assertTrue(page.hasUnreadError)

        // Pausing clears unread error flag
        dao.updatePageActiveStatus(pageId, isActive = false)
        page = dao.getPageById(pageId)!!
        assertFalse(page.hasUnreadError)
    }
}