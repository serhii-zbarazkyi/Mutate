package com.serhiizbarazkyi.mutate.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serhiizbarazkyi.mutate.TriggerType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddSiteDraftStoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AddSiteDraftStore.clearDraft(context)
        waitForCondition { readStoredPayload() == null }
    }

    @After
    fun tearDown() {
        AddSiteDraftStore.clearDraft(context)
        waitForCondition { readStoredPayload() == null }
    }

    private fun readStoredPayload(): String? =
        context.getSharedPreferences("mutate_add_site_draft", Context.MODE_PRIVATE)
            .getString("encrypted_draft_json", null)

    private fun waitForCondition(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            Thread.sleep(25L)
        }
    }

    @Test
    fun saveLoadAndClearDraft_encryptsAtRestAndPreservesAllFields() {
        val draft = AddSiteDraft(
            name = "Hardware Store",
            url = "https://example.com/gpu",
            selectedInterval = 60L,
            isCustomInterval = true,
            customIntervalInput = "60",
            isCustomSchedule = true,
            scheduleDays = 31,
            scheduleStartHour = 8,
            scheduleEndHour = 21,
            selectedTriggerTypes = setOf(TriggerType.PRICE_DROP, TriggerType.STOCK_STATUS),
            colorTag = 2,
            cssSelector = ".price-box",
            ignoreSelector = "text:Main\n.ads",
            regexPattern = "\\d+",
            keywords = "in stock",
            keywordDisappeared = "sold out",
            numericThreshold = "500",
            numericGreaterThan = "100",
            category = "Shopping",
            autoArchive = true,
            isDesktopMode = true,
            notifyOnErrors = false,
            isCustomHeadersEnabled = true,
            customHeaders = "X-Secret-Token: super-secret-header",
            isAdaptivePolling = false,
            useJsRender = false,
            isProxyEnabled = true,
            proxyType = 2,
            proxyHost = "127.0.0.1",
            proxyPort = "1080",
            proxyUsername = "proxyUser",
            proxyPassword = "super-secret-proxy-password",
            jsRenderDelaySeconds = 5,
            minChangeWords = 20,
            expandedSections = setOf("site", "filters")
        )

        AddSiteDraftStore.saveDraft(context, draft)
        assertEquals(draft, AddSiteDraftStore.loadDraft(context))

        waitForCondition { readStoredPayload() != null }
        val rawStored = readStoredPayload()
        assertNotNull(rawStored)
        assertTrue(rawStored!!.startsWith("enc:v1:"))
        assertFalse(rawStored.contains("super-secret-proxy-password"))
        assertFalse(rawStored.contains("super-secret-header"))

        AddSiteDraftStore.clearDraft(context)
        assertNull(AddSiteDraftStore.loadDraft(context))
        waitForCondition { readStoredPayload() == null }
        assertNull(readStoredPayload())
    }

    @Test
    fun savingDefaultEmptyDraft_clearsPreviouslySavedDraft() {
        val nonEmpty = AddSiteDraft(url = "https://example.com")
        AddSiteDraftStore.saveDraft(context, nonEmpty)
        assertNotNull(AddSiteDraftStore.loadDraft(context))

        AddSiteDraftStore.saveDraft(context, AddSiteDraft())
        assertNull(AddSiteDraftStore.loadDraft(context))
    }
}