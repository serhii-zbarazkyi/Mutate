package com.serhiizbarazkyi.mutate.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import java.util.concurrent.atomic.AtomicReference
import com.serhiizbarazkyi.mutate.util.SecretCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalTime
import java.util.concurrent.ConcurrentHashMap

private val appContextForCorruption = AtomicReference<Context?>(null)

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mutate_user_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler {
        val ctx = appContextForCorruption.get()
        val mirror = ctx?.getSharedPreferences("mutate_security_mirror", Context.MODE_PRIVATE)
        if (mirror != null && mirror.getBoolean("mirror_initialized", false)) {
            preferencesOf(
                UserPreferencesRepository.PreferencesKeys.BIOMETRIC_LOCK to
                        mirror.getBoolean("mirror_biometric_lock", false),
                UserPreferencesRepository.PreferencesKeys.SCREEN_PROTECTION to
                        mirror.getBoolean("mirror_screen_protection", true),
                UserPreferencesRepository.PreferencesKeys.AUTO_BACKUP_PASSWORD_PROTECTED to
                        mirror.getBoolean("mirror_auto_backup_protected", false),
                UserPreferencesRepository.PreferencesKeys.EXPORT_PASSWORD_PROTECTED to
                        mirror.getBoolean("mirror_export_protected", false)
            )
        } else {
            emptyPreferences()
        }
    },
    produceMigrations = { context ->
        appContextForCorruption.compareAndSet(null, context.applicationContext)
        listOf(
            SharedPreferencesMigration(context, "mutate_prefs")
        )
    }
)

data class UserPreferences(
    val masterMonitoringEnabled: Boolean = true,
    val onlyWifiEnabled: Boolean = false,
    val batteryNotLowEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 7,
    val historyRetentionDays: Int = 30,
    val appThemeMode: Int = 0,
    val appSortMode: Int = 1, // 1 = Alphabetical
    val appBlocksMode: Int = 1, // 1 = Expanded
    val widgetBackgroundMode: Int = 0, // 0 = Standard, 1 = Translucent, 2 = Transparent
    val biometricLockEnabled: Boolean = false,
    val screenProtectionEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = false,
    val autoBackupIntervalDays: Int = 7,
    val autoBackupPasswordProtected: Boolean = false,
    val autoBackupPassword: String = "",
    val autoBackupPasswordDecryptionFailed: Boolean = false,
    val exportPasswordProtected: Boolean = false,
    val exportPassword: String = "",
    val exportPasswordDecryptionFailed: Boolean = false,
    val lastAutoBackupTimestamp: Long = 0L,
    val onboardingCompleted: Boolean = false,
    // External alerts
    val telegramEnabled: Boolean = false,
    val telegramBotToken: String = "",
    val telegramTokenDecryptionFailed: Boolean = false,
    val telegramChatId: String = "",
    val webhookEnabled: Boolean = false,
    val webhookUrl: String = "",
    val webhookUrlDecryptionFailed: Boolean = false,
    val deviceNotificationsEnabled: Boolean = true
) {
    /**
     * Determines whether quiet hours (sleep mode) are currently active,
     * correctly handling both same-day ranges (e.g. 13:00–15:00) and
     * overnight spans crossing midnight (e.g. 23:00–07:00).
     */
    fun isQuietHoursActive(currentHour: Int = LocalTime.now().hour): Boolean {
        if (!quietHoursEnabled || quietStartHour == quietEndHour) return false
        val isSameDay = quietStartHour < quietEndHour
        return (isSameDay && currentHour in quietStartHour until quietEndHour) ||
                (!isSameDay && currentHour !in quietEndHour until quietStartHour)
    }

    companion object {
        const val RETENTION_UNLIMITED = 0
        const val RETENTION_LAST_50_COPIES = -50
        const val RETENTION_LAST_50_LIMIT = 50
    }
}

class UserPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext
    init {
        appContextForCorruption.compareAndSet(null, appContext)
    }
    private val dataStore = appContext.dataStore
    private val securityMirrorPrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(SECURITY_MIRROR_PREFS, Context.MODE_PRIVATE)
    }

    @Volatile
    private var lastKnownPreferences: UserPreferences? = null

    private companion object {
        const val SECURITY_MIRROR_PREFS = "mutate_security_mirror"
        const val MIRROR_INITIALIZED = "mirror_initialized"
        const val MIRROR_BIOMETRIC_LOCK = "mirror_biometric_lock"
        const val MIRROR_SCREEN_PROTECTION = "mirror_screen_protection"
        const val MIRROR_AUTO_BACKUP_PROTECTED = "mirror_auto_backup_protected"
        const val MIRROR_EXPORT_PROTECTED = "mirror_export_protected"

        val secretCache = ConcurrentHashMap<String, Pair<String, String>>()

        fun decryptSecretCached(slot: String, rawCipherText: String): String? {
            if (rawCipherText.isEmpty()) {
                secretCache.remove(slot)
                return ""
            }
            val cached = secretCache[slot]
            if (cached != null && cached.first == rawCipherText) {
                return cached.second
            }
            val decrypted = SecretCipher.decryptOrNull(rawCipherText) ?: return null
            secretCache[slot] = rawCipherText to decrypted
            return decrypted
        }
    }

    object PreferencesKeys {
        val MASTER_ENABLED = booleanPreferencesKey("bg_monitoring_master_enabled")
        val ONLY_WIFI = booleanPreferencesKey("bg_only_wifi_enabled")
        val BATTERY_NOT_LOW = booleanPreferencesKey("bg_battery_not_low_enabled")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val RETENTION_DAYS = intPreferencesKey("history_retention_days")
        val APP_THEME_MODE = intPreferencesKey("app_theme_mode")
        val APP_SORT_MODE = intPreferencesKey("app_sort_mode")
        val DEFAULT_GROUPS_EXPANDED = booleanPreferencesKey("default_groups_expanded")
        val APP_BLOCKS_MODE = intPreferencesKey("app_blocks_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val SCREEN_PROTECTION = booleanPreferencesKey("screen_protection_enabled")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_INTERVAL_DAYS = intPreferencesKey("auto_backup_interval_days")
        val AUTO_BACKUP_PASSWORD_PROTECTED = booleanPreferencesKey("auto_backup_password_protected")
        val AUTO_BACKUP_PASSWORD = stringPreferencesKey("auto_backup_password")
        val EXPORT_PASSWORD_PROTECTED = booleanPreferencesKey("export_password_protected")
        val EXPORT_PASSWORD = stringPreferencesKey("export_password")
        val LAST_AUTO_BACKUP_TIME = longPreferencesKey("last_auto_backup_timestamp")
        val WIDGET_BACKGROUND_MODE = intPreferencesKey("pref_widget_background_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("pref_onboarding_completed")

        // Telegram & Webhook
        val TELEGRAM_ENABLED = booleanPreferencesKey("pref_telegram_enabled")
        val TELEGRAM_BOT_TOKEN = stringPreferencesKey("pref_telegram_bot_token")
        val TELEGRAM_CHAT_ID = stringPreferencesKey("pref_telegram_chat_id")
        val WEBHOOK_ENABLED = booleanPreferencesKey("pref_webhook_enabled")
        val WEBHOOK_URL = stringPreferencesKey("pref_webhook_url")
        val DEVICE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("pref_device_notifications_enabled")
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data
        .map { prefs ->
            val autoBackupProtected = prefs[PreferencesKeys.AUTO_BACKUP_PASSWORD_PROTECTED] ?: false
            val decryptedAutoBackupPassword = decryptSecretCached(
                "auto_backup_password",
                prefs[PreferencesKeys.AUTO_BACKUP_PASSWORD] ?: ""
            )

            val exportProtected = prefs[PreferencesKeys.EXPORT_PASSWORD_PROTECTED] ?: false
            val decryptedExportPassword = decryptSecretCached(
                "export_password",
                prefs[PreferencesKeys.EXPORT_PASSWORD] ?: ""
            )

            val rawTelegramToken = prefs[PreferencesKeys.TELEGRAM_BOT_TOKEN] ?: ""
            val decryptedTelegramToken = decryptSecretCached("telegram_bot_token", rawTelegramToken)
            val rawWebhookUrl = prefs[PreferencesKeys.WEBHOOK_URL] ?: ""
            val decryptedWebhookUrl = decryptSecretCached("webhook_url", rawWebhookUrl)

            val mapped = UserPreferences(
                masterMonitoringEnabled = prefs[PreferencesKeys.MASTER_ENABLED] ?: true,
                onlyWifiEnabled = prefs[PreferencesKeys.ONLY_WIFI] ?: false,
                batteryNotLowEnabled = prefs[PreferencesKeys.BATTERY_NOT_LOW] ?: true,
                quietHoursEnabled = prefs[PreferencesKeys.QUIET_ENABLED] ?: false,
                quietStartHour = prefs[PreferencesKeys.QUIET_START_HOUR] ?: 23,
                quietEndHour = prefs[PreferencesKeys.QUIET_END_HOUR] ?: 7,
                historyRetentionDays = prefs[PreferencesKeys.RETENTION_DAYS] ?: 30,
                appThemeMode = prefs[PreferencesKeys.APP_THEME_MODE] ?: 0,
                appSortMode = prefs[PreferencesKeys.APP_SORT_MODE] ?: 1,
                appBlocksMode = prefs[PreferencesKeys.APP_BLOCKS_MODE]
                    ?: if (prefs[PreferencesKeys.DEFAULT_GROUPS_EXPANDED] == false) 0 else 1,
                widgetBackgroundMode = prefs[PreferencesKeys.WIDGET_BACKGROUND_MODE] ?: 0,
                onboardingCompleted = prefs[PreferencesKeys.ONBOARDING_COMPLETED] ?: false,
                biometricLockEnabled = prefs[PreferencesKeys.BIOMETRIC_LOCK] ?: false,
                screenProtectionEnabled = prefs[PreferencesKeys.SCREEN_PROTECTION] ?: true,
                autoBackupEnabled = prefs[PreferencesKeys.AUTO_BACKUP] ?: false,
                autoBackupIntervalDays = prefs[PreferencesKeys.AUTO_BACKUP_INTERVAL_DAYS] ?: 7,
                autoBackupPasswordProtected = autoBackupProtected,
                autoBackupPassword = decryptedAutoBackupPassword.orEmpty(),
                autoBackupPasswordDecryptionFailed = autoBackupProtected &&
                        decryptedAutoBackupPassword.isNullOrBlank(),
                exportPasswordProtected = exportProtected,
                exportPassword = decryptedExportPassword.orEmpty(),
                exportPasswordDecryptionFailed = exportProtected &&
                        decryptedExportPassword.isNullOrBlank(),
                lastAutoBackupTimestamp = prefs[PreferencesKeys.LAST_AUTO_BACKUP_TIME] ?: 0L,
                telegramEnabled = prefs[PreferencesKeys.TELEGRAM_ENABLED] ?: false,
                telegramBotToken = decryptedTelegramToken.orEmpty(),
                telegramTokenDecryptionFailed = rawTelegramToken.isNotEmpty() && decryptedTelegramToken == null,
                telegramChatId = prefs[PreferencesKeys.TELEGRAM_CHAT_ID] ?: "",
                webhookEnabled = prefs[PreferencesKeys.WEBHOOK_ENABLED] ?: false,
                webhookUrl = decryptedWebhookUrl.orEmpty(),
                webhookUrlDecryptionFailed = rawWebhookUrl.isNotEmpty() && decryptedWebhookUrl == null,
                deviceNotificationsEnabled = prefs[PreferencesKeys.DEVICE_NOTIFICATIONS_ENABLED] ?: true,
            )
            syncSecurityMirror(mapped)
            lastKnownPreferences = mapped
            mapped
        }
        .catch { exception ->
            if (exception is IOException) {
                val cached = lastKnownPreferences
                if (cached != null) {
                    emit(cached)
                } else if (securityMirrorPrefs.getBoolean(MIRROR_INITIALIZED, false)) {
                    val mirroredAutoBackupProtected =
                        securityMirrorPrefs.getBoolean(MIRROR_AUTO_BACKUP_PROTECTED, false)
                    val mirroredExportProtected =
                        securityMirrorPrefs.getBoolean(MIRROR_EXPORT_PROTECTED, false)
                    emit(
                        UserPreferences(
                            biometricLockEnabled = securityMirrorPrefs.getBoolean(MIRROR_BIOMETRIC_LOCK, false),
                            screenProtectionEnabled = securityMirrorPrefs.getBoolean(MIRROR_SCREEN_PROTECTION, true),
                            autoBackupEnabled = false,
                            autoBackupPasswordProtected = mirroredAutoBackupProtected,
                            autoBackupPasswordDecryptionFailed = mirroredAutoBackupProtected,
                            exportPasswordProtected = mirroredExportProtected,
                            exportPasswordDecryptionFailed = mirroredExportProtected
                        )
                    )
                } else {
                    throw exception
                }
            } else {
                throw exception
            }
        }
        .distinctUntilChanged()

    private fun syncSecurityMirror(prefs: UserPreferences) {
        val alreadySynced = securityMirrorPrefs.getBoolean(MIRROR_INITIALIZED, false) &&
                securityMirrorPrefs.getBoolean(MIRROR_BIOMETRIC_LOCK, false) == prefs.biometricLockEnabled &&
                securityMirrorPrefs.getBoolean(MIRROR_SCREEN_PROTECTION, true) == prefs.screenProtectionEnabled &&
                securityMirrorPrefs.getBoolean(MIRROR_AUTO_BACKUP_PROTECTED, false) == prefs.autoBackupPasswordProtected &&
                securityMirrorPrefs.getBoolean(MIRROR_EXPORT_PROTECTED, false) == prefs.exportPasswordProtected
        if (alreadySynced) return

        securityMirrorPrefs.edit {
            putBoolean(MIRROR_INITIALIZED, true)
            putBoolean(MIRROR_BIOMETRIC_LOCK, prefs.biometricLockEnabled)
            putBoolean(MIRROR_SCREEN_PROTECTION, prefs.screenProtectionEnabled)
            putBoolean(MIRROR_AUTO_BACKUP_PROTECTED, prefs.autoBackupPasswordProtected)
            putBoolean(MIRROR_EXPORT_PROTECTED, prefs.exportPasswordProtected)
        }
    }

    suspend fun setMasterEnabled(enabled: Boolean) = updatePref(PreferencesKeys.MASTER_ENABLED, enabled)
    suspend fun setOnlyWifi(enabled: Boolean) = updatePref(PreferencesKeys.ONLY_WIFI, enabled)
    suspend fun setBatteryNotLow(enabled: Boolean) = updatePref(PreferencesKeys.BATTERY_NOT_LOW, enabled)
    suspend fun setQuietEnabled(enabled: Boolean) = updatePref(PreferencesKeys.QUIET_ENABLED, enabled)
    suspend fun setQuietStartHour(hour: Int) = updatePref(PreferencesKeys.QUIET_START_HOUR, hour)
    suspend fun setQuietEndHour(hour: Int) = updatePref(PreferencesKeys.QUIET_END_HOUR, hour)
    suspend fun setRetentionDays(days: Int) = updatePref(PreferencesKeys.RETENTION_DAYS, days)
    suspend fun setAppThemeMode(mode: Int) = updatePref(PreferencesKeys.APP_THEME_MODE, mode)
    suspend fun setAppSortMode(mode: Int) = updatePref(PreferencesKeys.APP_SORT_MODE, mode)
    suspend fun setBiometricLock(enabled: Boolean) {
        updatePref(PreferencesKeys.BIOMETRIC_LOCK, enabled)
        securityMirrorPrefs.edit {
            putBoolean(MIRROR_INITIALIZED, true)
            putBoolean(MIRROR_BIOMETRIC_LOCK, enabled)
        }
    }

    suspend fun setScreenProtection(enabled: Boolean) {
        updatePref(PreferencesKeys.SCREEN_PROTECTION, enabled)
        securityMirrorPrefs.edit {
            putBoolean(MIRROR_INITIALIZED, true)
            putBoolean(MIRROR_SCREEN_PROTECTION, enabled)
        }
    }

    suspend fun setAutoBackup(enabled: Boolean) = updatePref(PreferencesKeys.AUTO_BACKUP, enabled)
    suspend fun setAutoBackupIntervalDays(days: Int) = updatePref(PreferencesKeys.AUTO_BACKUP_INTERVAL_DAYS, days)

    suspend fun setAutoBackupSecurity(enabled: Boolean, password: String) {
        val encryptedPassword = if (enabled) SecretCipher.encrypt(password) else ""
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.AUTO_BACKUP_PASSWORD_PROTECTED] = enabled
            prefs[PreferencesKeys.AUTO_BACKUP_PASSWORD] = encryptedPassword
        }
        securityMirrorPrefs.edit {
            putBoolean(MIRROR_INITIALIZED, true)
            putBoolean(MIRROR_AUTO_BACKUP_PROTECTED, enabled)
        }
    }

    suspend fun setExportSecurity(enabled: Boolean, password: String) {
        val encryptedPassword = if (enabled) SecretCipher.encrypt(password) else ""
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.EXPORT_PASSWORD_PROTECTED] = enabled
            prefs[PreferencesKeys.EXPORT_PASSWORD] = encryptedPassword
        }
        securityMirrorPrefs.edit {
            putBoolean(MIRROR_INITIALIZED, true)
            putBoolean(MIRROR_EXPORT_PROTECTED, enabled)
        }
    }
    suspend fun setLastAutoBackupTimestamp(time: Long) = updatePref(PreferencesKeys.LAST_AUTO_BACKUP_TIME, time)

    suspend fun setTelegramEnabled(enabled: Boolean) = updatePref(PreferencesKeys.TELEGRAM_ENABLED, enabled)
    suspend fun setTelegramBotToken(token: String) = updatePref(PreferencesKeys.TELEGRAM_BOT_TOKEN, SecretCipher.encrypt(token.trim()))
    suspend fun setTelegramChatId(chatId: String) = updatePref(PreferencesKeys.TELEGRAM_CHAT_ID, chatId.trim())
    suspend fun setWebhookEnabled(enabled: Boolean) = updatePref(PreferencesKeys.WEBHOOK_ENABLED, enabled)
    suspend fun setWebhookUrl(url: String) = updatePref(PreferencesKeys.WEBHOOK_URL, SecretCipher.encrypt(url.trim()))
    suspend fun setDeviceNotificationsEnabled(enabled: Boolean) = updatePref(PreferencesKeys.DEVICE_NOTIFICATIONS_ENABLED, enabled)
    suspend fun setAppBlocksMode(mode: Int) = updatePref(PreferencesKeys.APP_BLOCKS_MODE, mode)
    suspend fun setWidgetBackgroundMode(mode: Int) = updatePref(PreferencesKeys.WIDGET_BACKGROUND_MODE, mode)
    suspend fun setOnboardingCompleted(completed: Boolean) = updatePref(PreferencesKeys.ONBOARDING_COMPLETED, completed)

    private suspend fun <T> updatePref(key: Preferences.Key<T>, value: T) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }
}