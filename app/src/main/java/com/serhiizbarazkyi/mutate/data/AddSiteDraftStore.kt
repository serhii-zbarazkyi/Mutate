package com.serhiizbarazkyi.mutate.data

import android.content.Context
import androidx.core.content.edit
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.util.SecretCipher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.GeneralSecurityException

data class AddSiteDraft(
    val name: String = "",
    val url: String = "",
    val selectedInterval: Long = 15L,
    val isCustomInterval: Boolean = false,
    val customIntervalInput: String = "",
    val isCustomSchedule: Boolean = false,
    val scheduleDays: Int = 127,
    val scheduleStartHour: Int = 9,
    val scheduleEndHour: Int = 18,
    val selectedTriggerTypes: Set<TriggerType> = emptySet(),
    val colorTag: Int = 0,
    val cssSelector: String = "",
    val ignoreSelector: String = "",
    val regexPattern: String = "",
    val keywords: String = "",
    val keywordDisappeared: String = "",
    val numericThreshold: String = "",
    val numericGreaterThan: String = "",
    val category: String = "",
    val autoArchive: Boolean = false,
    val isDesktopMode: Boolean = false,
    val notifyOnErrors: Boolean = true,
    val isCustomHeadersEnabled: Boolean = false,
    val customHeaders: String = "",
    val isAdaptivePolling: Boolean = true,
    val useJsRender: Boolean = true,
    val isProxyEnabled: Boolean = false,
    val proxyType: Int = 1,
    val proxyHost: String = "",
    val proxyPort: String = "",
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val jsRenderDelaySeconds: Int = 0,
    val minChangeWords: Int = 0,
    val expandedSections: Set<String> = emptySet()
) {
    fun hasAnyContent(): Boolean =
        name.isNotBlank() ||
                url.isNotBlank() ||
                (category.isNotBlank() && !category.equals("General", ignoreCase = true)) ||
                colorTag != 0 ||
                selectedInterval != 15L ||
                isCustomInterval ||
                customIntervalInput.isNotBlank() ||
                isCustomSchedule ||
                scheduleDays != 127 ||
                scheduleStartHour != 9 ||
                scheduleEndHour != 18 ||
                cssSelector.isNotBlank() ||
                ignoreSelector.isNotBlank() ||
                regexPattern.isNotBlank() ||
                selectedTriggerTypes.isNotEmpty() ||
                keywords.isNotBlank() ||
                keywordDisappeared.isNotBlank() ||
                numericThreshold.isNotBlank() ||
                numericGreaterThan.isNotBlank() ||
                minChangeWords != 0 ||
                autoArchive ||
                isDesktopMode ||
                !notifyOnErrors ||
                !isAdaptivePolling ||
                !useJsRender ||
                jsRenderDelaySeconds != 0 ||
                (isCustomHeadersEnabled && customHeaders.isNotBlank()) ||
                (isProxyEnabled && (proxyHost.isNotBlank() || proxyPort.isNotBlank()))
}

object AddSiteDraftStore {

    private const val PREFS_NAME = "mutate_add_site_draft"
    private const val KEY_DRAFT_PAYLOAD = "encrypted_draft_json"

    private val diskScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val stateLock = Any()

    @Volatile
    private var hasLoaded = false

    @Volatile
    private var cachedDraft: AddSiteDraft? = null

    fun saveDraft(context: Context, draft: AddSiteDraft) {
        if (!draft.hasAnyContent()) {
            clearDraft(context)
            return
        }

        synchronized(stateLock) {
            if (hasLoaded && cachedDraft == draft) {
                return
            }
            cachedDraft = draft
            hasLoaded = true
        }

        val appContext = context.applicationContext
        diskScope.launch {
            writeDraftToPrefs(appContext, draft)
        }
    }

    fun loadDraft(context: Context): AddSiteDraft? {
        synchronized(stateLock) {
            if (hasLoaded) {
                return cachedDraft
            }
        }

        val loaded = readDraftFromPrefs(context.applicationContext)
        synchronized(stateLock) {
            if (!hasLoaded) {
                cachedDraft = loaded
                hasLoaded = true
            }
            return cachedDraft
        }
    }

    fun clearDraft(context: Context) {
        synchronized(stateLock) {
            if (hasLoaded && cachedDraft == null) {
                return
            }
            cachedDraft = null
            hasLoaded = true
        }

        val appContext = context.applicationContext
        diskScope.launch {
            appContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit {
                    remove(KEY_DRAFT_PAYLOAD)
                }
        }
    }

    private fun writeDraftToPrefs(appContext: Context, draft: AddSiteDraft) {
        val json = JSONObject().apply {
            put("name", draft.name)
            put("url", draft.url)
            put("selectedInterval", draft.selectedInterval)
            put("isCustomInterval", draft.isCustomInterval)
            put("customIntervalInput", draft.customIntervalInput)
            put("isCustomSchedule", draft.isCustomSchedule)
            put("scheduleDays", draft.scheduleDays)
            put("scheduleStartHour", draft.scheduleStartHour)
            put("scheduleEndHour", draft.scheduleEndHour)
            put(
                "selectedTriggerTypes",
                JSONArray().apply {
                    draft.selectedTriggerTypes.forEach { put(it.code) }
                }
            )
            put("colorTag", draft.colorTag)
            put("cssSelector", draft.cssSelector)
            put("ignoreSelector", draft.ignoreSelector)
            put("regexPattern", draft.regexPattern)
            put("keywords", draft.keywords)
            put("keywordDisappeared", draft.keywordDisappeared)
            put("numericThreshold", draft.numericThreshold)
            put("numericGreaterThan", draft.numericGreaterThan)
            put("category", draft.category)
            put("autoArchive", draft.autoArchive)
            put("isDesktopMode", draft.isDesktopMode)
            put("notifyOnErrors", draft.notifyOnErrors)
            put("isCustomHeadersEnabled", draft.isCustomHeadersEnabled)
            put("customHeaders", draft.customHeaders)
            put("isAdaptivePolling", draft.isAdaptivePolling)
            put("useJsRender", draft.useJsRender)
            put("isProxyEnabled", draft.isProxyEnabled)
            put("proxyType", draft.proxyType)
            put("proxyHost", draft.proxyHost)
            put("proxyPort", draft.proxyPort)
            put("proxyUsername", draft.proxyUsername)
            put("proxyPassword", draft.proxyPassword)
            put("jsRenderDelaySeconds", draft.jsRenderDelaySeconds)
            put("minChangeWords", draft.minChangeWords)
            put(
                "expandedSections",
                JSONArray().apply {
                    draft.expandedSections.forEach { put(it) }
                }
            )
        }

        val encrypted = try {
            SecretCipher.encrypt(json.toString())
        } catch (_: GeneralSecurityException) {
            // Skip persisting draft rather than storing unencrypted credentials on disk
            return
        }
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_DRAFT_PAYLOAD, encrypted)
            }
    }

    private fun readDraftFromPrefs(appContext: Context): AddSiteDraft? {
        val raw = appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DRAFT_PAYLOAD, null)
            .orEmpty()
        if (raw.isBlank()) return null

        val decrypted = SecretCipher.decryptOrNull(raw)
        if (decrypted.isNullOrBlank()) return null

        return try {
            val json = JSONObject(decrypted)
            val triggerTypesArray = json.optJSONArray("selectedTriggerTypes")
            val triggerSet = buildSet {
                if (triggerTypesArray != null) {
                    for (i in 0 until triggerTypesArray.length()) {
                        add(TriggerType.fromCode(triggerTypesArray.optInt(i)))
                    }
                }
            }
            val sectionsArray = json.optJSONArray("expandedSections")
            val sectionsSet = buildSet {
                if (sectionsArray != null) {
                    for (i in 0 until sectionsArray.length()) {
                        val key = sectionsArray.optString(i)
                        if (key.isNotBlank()) add(key)
                    }
                }
            }

            AddSiteDraft(
                name = json.optString("name", ""),
                url = json.optString("url", ""),
                selectedInterval = json.optLong("selectedInterval", 15L).coerceAtLeast(15L),
                isCustomInterval = json.optBoolean("isCustomInterval", false),
                customIntervalInput = json.optString("customIntervalInput", ""),
                isCustomSchedule = json.optBoolean("isCustomSchedule", false),
                scheduleDays = json.optInt("scheduleDays", 127),
                scheduleStartHour = json.optInt("scheduleStartHour", 9),
                scheduleEndHour = json.optInt("scheduleEndHour", 18),
                selectedTriggerTypes = triggerSet,
                colorTag = json.optInt("colorTag", 0),
                cssSelector = json.optString("cssSelector", ""),
                ignoreSelector = json.optString("ignoreSelector", ""),
                regexPattern = json.optString("regexPattern", ""),
                keywords = json.optString("keywords", ""),
                keywordDisappeared = json.optString("keywordDisappeared", ""),
                numericThreshold = json.optString("numericThreshold", ""),
                numericGreaterThan = json.optString("numericGreaterThan", ""),
                category = json.optString("category", ""),
                autoArchive = json.optBoolean("autoArchive", false),
                isDesktopMode = json.optBoolean("isDesktopMode", false),
                notifyOnErrors = json.optBoolean("notifyOnErrors", true),
                isCustomHeadersEnabled = json.optBoolean("isCustomHeadersEnabled", false),
                customHeaders = json.optString("customHeaders", ""),
                isAdaptivePolling = json.optBoolean("isAdaptivePolling", true),
                useJsRender = json.optBoolean("useJsRender", true),
                isProxyEnabled = json.optBoolean("isProxyEnabled", false),
                proxyType = json.optInt("proxyType", 1),
                proxyHost = json.optString("proxyHost", ""),
                proxyPort = json.optString("proxyPort", ""),
                proxyUsername = json.optString("proxyUsername", ""),
                proxyPassword = json.optString("proxyPassword", ""),
                jsRenderDelaySeconds = json.optInt("jsRenderDelaySeconds", 0),
                minChangeWords = json.optInt("minChangeWords", 0),
                expandedSections = sectionsSet
            ).takeIf { it.hasAnyContent() }
        } catch (_: Exception) {
            null
        }
    }
}