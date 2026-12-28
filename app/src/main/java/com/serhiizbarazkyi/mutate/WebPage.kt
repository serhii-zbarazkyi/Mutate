package com.serhiizbarazkyi.mutate

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.serhiizbarazkyi.mutate.util.SecretCipher

@Entity(tableName = "web_pages")
data class WebPage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val name: String,
    val lastChecked: Long,
    val hasChanges: Boolean = false,
    val checkIntervalMin: Long = 15,
    val cssSelector: String = "",
    val ignoreSelector: String = "",
    val regexPattern: String = "",
    val keywords: String = "",
    val triggerType: TriggerType = TriggerType.ANY_CHANGE,
    val category: String = "General",
    val notifyOnErrors: Boolean = true,
    val isActive: Boolean = true,
    val lastEtag: String = "",
    val lastModifiedHeader: String = "",
    val lastStatusCode: Int = 200,
    val lastResponseTimeMs: Long = 0L,
    val lastContentLengthBytes: Long = 0L,
    val colorTag: Int = 0,
    val autoArchive: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isPinned: Boolean = false,
    // Per-site custom schedule fields
    val isCustomSchedule: Boolean = false,
    val scheduleDays: Int = 127,
    val scheduleStartHour: Int = 9,
    val scheduleEndHour: Int = 18,
    // Per-site proxy configuration
    val proxyType: Int = 0, // 0 = Direct, 1 = HTTP, 2 = SOCKS5
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val customHeaders: String = "",
    val isAdaptivePolling: Boolean = true,
    val useJsRender: Boolean = true,
    val triggerTypes: String = "",
    val numericThreshold: String = "",
    val keywordDisappeared: String = "",
    val numericGreaterThan: String = "",
    val jsRenderDelaySeconds: Int = 0,
    val minChangeWords: Int = 0,
    val createdAt: Long = 0L,
    val lastChangedAt: Long = 0L,
    val errorSince: Long = 0L,
    val hasUnreadError: Boolean = false,
    val totalChecks: Long = 0L,
    val successChecks: Long = 0L,
    val notModifiedCount: Long = 0L,
    val totalResponseTimeMs: Long = 0L
) {
    fun getActiveTriggerTypes(): Set<TriggerType> {
        if (triggerTypes.isBlank()) return setOf(triggerType)
        val result = LinkedHashSet<TriggerType>()
        var start = 0
        val len = triggerTypes.length
        while (start <= len) {
            val comma = triggerTypes.indexOf(',', start)
            val end = if (comma == -1) len else comma
            val code = triggerTypes.substring(start, end).trim().toIntOrNull()
            if (code != null) {
                result.add(TriggerType.fromCode(code))
            }
            if (comma == -1) break
            start = comma + 1
        }
        return result.ifEmpty { setOf(triggerType) }
    }

    fun isPriceTracking(): Boolean = getActiveTriggerTypes().any {
        it == TriggerType.PRICE_DROP ||
                it == TriggerType.PRICE_INCREASE ||
                it == TriggerType.PRICE_ANY_CHANGE
    }
}

private fun encryptSecretIfNeeded(value: String): String {
    if (value.isEmpty() || SecretCipher.isEncrypted(value)) return value
    return SecretCipher.encrypt(value)
}

fun WebPage.withEncryptedSecrets(): WebPage {
    if (proxyUsername.isEmpty() && proxyPassword.isEmpty() && customHeaders.isEmpty()) return this
    return copy(
        proxyUsername = encryptSecretIfNeeded(proxyUsername),
        proxyPassword = encryptSecretIfNeeded(proxyPassword),
        customHeaders = encryptSecretIfNeeded(customHeaders)
    )
}

data class WebPageDecryptResult(
    val page: WebPage,
    val hasDecryptionFailure: Boolean
)

fun WebPage.decryptSecretsDetailed(): WebPageDecryptResult {
    if (proxyUsername.isEmpty() && proxyPassword.isEmpty() && customHeaders.isEmpty()) {
        return WebPageDecryptResult(page = this, hasDecryptionFailure = false)
    }
    val userResult = SecretCipher.decryptDetailed(proxyUsername)
    val passResult = SecretCipher.decryptDetailed(proxyPassword)
    val headersResult = SecretCipher.decryptDetailed(customHeaders)
    val failed = userResult is SecretCipher.DecryptResult.Failed ||
            passResult is SecretCipher.DecryptResult.Failed ||
            headersResult is SecretCipher.DecryptResult.Failed

    val decryptedPage = copy(
        proxyUsername = (userResult as? SecretCipher.DecryptResult.Success)?.value.orEmpty(),
        proxyPassword = (passResult as? SecretCipher.DecryptResult.Success)?.value.orEmpty(),
        customHeaders = (headersResult as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
    )
    return WebPageDecryptResult(page = decryptedPage, hasDecryptionFailure = failed)
}

fun WebPage.withDecryptedSecrets(): WebPage = decryptSecretsDetailed().page