package com.serhiizbarazkyi.mutate.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.serhiizbarazkyi.mutate.BuildConfig
import com.serhiizbarazkyi.mutate.NotificationHelper
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateCardSection
import com.serhiizbarazkyi.mutate.ui.theme.MutateConfirmDialog
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpandAllButton
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateMonitoringStatusIcon
import com.serhiizbarazkyi.mutate.ui.theme.MutatePickerBottomSheetContent
import com.serhiizbarazkyi.mutate.ui.theme.MutateScreenHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateScrollableBody
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetPinnedBody
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusBarProtection
import com.serhiizbarazkyi.mutate.ui.theme.MutateSwitchRow
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateTopActionIsland
import com.serhiizbarazkyi.mutate.ui.theme.MutateTwoLinePickerRow
import com.serhiizbarazkyi.mutate.ui.theme.MutateTwoLineSwitchRow
import com.serhiizbarazkyi.mutate.ui.theme.MutateUtilityActionButton
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberScrollAutoHideState
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.ui.theme.shouldShowMonitoringStatusIcon
import com.serhiizbarazkyi.mutate.util.BatteryOptimizationHelper
import com.serhiizbarazkyi.mutate.util.BiometricAuthHelper
import com.serhiizbarazkyi.mutate.util.ExternalAlertDispatcher
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    scrollState: ScrollState = rememberScrollState(),
    statusBarPadding: Dp,
    bottomIslandPadding: Dp,
    userPreferences: UserPreferences,
    expandedSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onToggleAllSections: (allKeys: Set<String>, expand: Boolean) -> Unit,
    isTabVisible: Boolean = true,
    isSleepModeActiveNow: Boolean = false,
    onUpdateMasterEnabled: (Boolean) -> Unit,
    onUpdateOnlyWifi: (Boolean) -> Unit,
    onUpdateBatteryNotLow: (Boolean) -> Unit,
    onUpdateQuietEnabled: (Boolean) -> Unit,
    onUpdateQuietHours: (start: Int, end: Int) -> Unit,
    onUpdateRetentionDays: (Int) -> Unit,
    onUpdateTheme: (Int) -> Unit,
    onUpdateSortMode: (Int) -> Unit,
    onUpdateAppBlocksMode: (Int) -> Unit,
    onUpdateWidgetBackgroundMode: (Int) -> Unit,
    onUpdateBiometricLock: (Boolean) -> Unit,
    onUpdateScreenProtection: (Boolean) -> Unit,
    onUpdateAutoBackupEnabled: (Boolean) -> Unit,
    onUpdateAutoBackupInterval: (Int) -> Unit,
    onUpdateDeviceNotificationsEnabled: (Boolean) -> Unit,
    onUpdateTelegramEnabled: (Boolean) -> Unit,
    onUpdateTelegramBotToken: (String) -> Unit,
    onUpdateTelegramChatId: (String) -> Unit,
    onUpdateWebhookEnabled: (Boolean) -> Unit,
    onUpdateWebhookUrl: (String) -> Unit,
    onExportToDocuments: (password: String?) -> Unit,
    onUpdateAutoBackupSecurity: (enabled: Boolean, password: String) -> Unit,
    onUpdateExportSecurity: (enabled: Boolean, password: String) -> Unit,
    onImportRequested: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val lockConfirmIdentityTitle = stringResource(R.string.lock_confirm_identity)
    val batteryOpenManualMsg = stringResource(R.string.settings_battery_open_manual)
    val biometricSetupMsg = stringResource(R.string.settings_biometric_setup)
    val biometricEnabledMsg = stringResource(R.string.settings_biometric_enabled_toast)
    val biometricDisabledMsg = stringResource(R.string.settings_biometric_disabled_toast)
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)
    val telegramTestOkMsg = stringResource(R.string.settings_telegram_test_ok)
    val webhookOkMsg = stringResource(R.string.settings_webhook_ok)
    val biometricConfirmTitle = stringResource(R.string.settings_biometric)

    var isIgnoringBatteryOptimizations by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }

    val allSectionKeys = remember {
        setOf(
            "service",
            "notifications",
            "interface",
            "power",
            "security",
            "storage",
            "about"
        )
    }

    val hasAnyExpanded = expandedSections.isNotEmpty()

    fun toggleSection(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onToggleSection(key)
    }

    var showExportConfigSheet by rememberSaveable { mutableStateOf(false) }
    var showSleepRangeDialog by rememberSaveable { mutableStateOf(false) }
    var showTelegramBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showWebhookBottomSheet by rememberSaveable { mutableStateOf(false) }

    // Bottom sheets for two-line selection parameters
    var showThemeBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showLanguageBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showSortBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showBlocksModeBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showWidgetBgBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showRetentionBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showBackupIntervalBottomSheet by rememberSaveable { mutableStateOf(false) }

    var isSendingTestTelegram by remember { mutableStateOf(false) }
    var isSendingTestWebhook by remember { mutableStateOf(false) }

    var showHowItWorksSheet by rememberSaveable { mutableStateOf(false) }
    var showAuthorManifestSheet by rememberSaveable { mutableStateOf(false) }
    var showContactBottomSheet by rememberSaveable { mutableStateOf(false) }
    var pendingBatteryDialogEnabling by rememberSaveable { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(isTabVisible) {
        if (!isTabVisible) {
            showExportConfigSheet = false
            showSleepRangeDialog = false
            showTelegramBottomSheet = false
            showWebhookBottomSheet = false
            showThemeBottomSheet = false
            showLanguageBottomSheet = false
            showSortBottomSheet = false
            showBlocksModeBottomSheet = false
            showWidgetBgBottomSheet = false
            showRetentionBottomSheet = false
            showBackupIntervalBottomSheet = false
            showHowItWorksSheet = false
            showAuthorManifestSheet = false
            showContactBottomSheet = false
            pendingBatteryDialogEnabling = null
        }
    }

    var isSystemPermissionGranted by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    val currentDeviceNotificationsEnabled by rememberUpdatedState(userPreferences.deviceNotificationsEnabled)

    LifecycleResumeEffect(Unit) {
        val areEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!isSystemPermissionGranted && areEnabled) {
            // User enabled notifications in System Settings -> automatically turn switch ON
            onUpdateDeviceNotificationsEnabled(true)
        } else if (!areEnabled && currentDeviceNotificationsEnabled) {
            // User disabled notifications in System Settings -> sync switch to OFF
            onUpdateDeviceNotificationsEnabled(false)
        }
        isSystemPermissionGranted = areEnabled

        // Reactively synchronize battery optimization state when returning from system settings
        isIgnoringBatteryOptimizations = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)

        onPauseOrDispose {}
    }

    val executeSecureAction: (() -> Unit) -> Unit = { action ->
        if (userPreferences.biometricLockEnabled) {
            action()
        } else if (BiometricAuthHelper.canAuthenticate(context)) {
            val activity = context as? FragmentActivity
            if (activity != null) {
                BiometricAuthHelper.authenticate(
                    activity = activity,
                    title = lockConfirmIdentityTitle,
                    subtitle = "",
                    onSuccess = { action() },
                    onError = {}
                )
            } else {
                action()
            }
        } else {
            action()
        }
    }

    val togglePasswordVisibility: (Boolean, (Boolean) -> Unit) -> Unit = { isVisible, setVisible ->
        if (isVisible) {
            setVisible(false)
        } else {
            executeSecureAction { setVisible(true) }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isSystemPermissionGranted = isGranted
        if (isGranted) {
            onUpdateDeviceNotificationsEnabled(true)
        } else {
            onUpdateDeviceNotificationsEnabled(false)
            NotificationHelper.openChannelSettings(context)
        }
    }

    val titleText = stringResource(R.string.title_settings)
    val backgroundColor = MaterialTheme.colorScheme.background

    val density = LocalDensity.current
    val showStatusIcon = shouldShowMonitoringStatusIcon(
        masterMonitoringEnabled = userPreferences.masterMonitoringEnabled,
        isSleepModeActiveNow = isSleepModeActiveNow,
        onlyWifiEnabled = userPreferences.onlyWifiEnabled
    )
    val isTopActionsHidden = rememberScrollAutoHideState(
        scrollState = scrollState,
        enabled = true,
        resetKey = isTabVisible
    )
    var topActionsWidthPx by remember { mutableIntStateOf(0) }
    val topActionsReservedWidth = with(density) { topActionsWidthPx.toDp() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        MutateScrollableBody(
            scrollState = scrollState,
            contentTopPadding = statusBarPadding + 4.dp,
            bottomIslandPadding = bottomIslandPadding,
            applyImePadding = true
        ) {
            MutateScreenHeader(
                title = titleText,
                actionsReservedWidth = topActionsReservedWidth
            )

            // ==========================================
            // 1. SERVICE
            // ==========================================
            val isMasterEnabled = userPreferences.masterMonitoringEnabled

            MutateCardSection(
                title = stringResource(R.string.section_service),
                icon = Icons.Outlined.Schedule,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "service" in expandedSections,
                onToggleExpand = { toggleSection("service") }
            ) {
                MutateSwitchRow(
                    label = stringResource(R.string.settings_bg_monitoring),
                    checked = isMasterEnabled,
                    description = stringResource(R.string.settings_bg_monitoring_desc),
                    onCheckedChange = { isChecked -> onUpdateMasterEnabled(isChecked) }
                )

                val startStr = String.format(Locale.ROOT, "%02d:00", userPreferences.quietStartHour)
                val endStr = String.format(Locale.ROOT, "%02d:00", userPreferences.quietEndHour)

                MutateTwoLineSwitchRow(
                    title = stringResource(R.string.settings_sleep_mode),
                    subtitle = stringResource(
                        R.string.settings_sleep_mode_range,
                        startStr,
                        endStr
                    ),
                    description = stringResource(R.string.settings_sleep_mode_desc),
                    subtitleColor = MaterialTheme.colorScheme.primary,
                    checked = userPreferences.quietHoursEnabled,
                    enabled = isMasterEnabled,
                    onCheckedChange = { isChecked ->
                        if (isMasterEnabled) {
                            onUpdateQuietEnabled(isChecked)
                        }
                    },
                    onTextClick = { showSleepRangeDialog = true }
                )

                MutateSwitchRow(
                    label = stringResource(R.string.settings_wifi_only),
                    checked = userPreferences.onlyWifiEnabled,
                    enabled = isMasterEnabled,
                    description = stringResource(R.string.settings_wifi_only_desc),
                    onCheckedChange = { isChecked ->
                        if (isMasterEnabled) {
                            onUpdateOnlyWifi(isChecked)
                        }
                    }
                )
            }

            // ==========================================
            // 2. NOTIFICATIONS
            // ==========================================
            MutateCardSection(
                title = stringResource(R.string.section_notifications_title),
                icon = Icons.Outlined.Notifications,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "notifications" in expandedSections,
                onToggleExpand = { toggleSection("notifications") }
            ) {
                MutateTwoLineSwitchRow(
                    title = stringResource(R.string.settings_device_notifications_title),
                    subtitle = stringResource(R.string.settings_sounds_system_val),
                    description = stringResource(R.string.settings_device_notifications_desc),
                    subtitleColor = MaterialTheme.colorScheme.primary,
                    checked = userPreferences.deviceNotificationsEnabled && isSystemPermissionGranted,
                    onCheckedChange = { isChecked ->
                        if (isChecked) {
                            val areEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                            if (areEnabled) {
                                onUpdateDeviceNotificationsEnabled(true)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val activity = context as? Activity
                                val canShowDialog = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
                                val notYetRequested = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                if (canShowDialog && notYetRequested) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    NotificationHelper.openChannelSettings(context)
                                }
                            } else {
                                NotificationHelper.openChannelSettings(context)
                            }
                        } else {
                            onUpdateDeviceNotificationsEnabled(false)
                        }
                    },
                    onTextClick = { NotificationHelper.openChannelSettings(context) }
                )

                val notSelectedText = stringResource(R.string.filter_not_selected)

                val hasTelegramConfig = userPreferences.telegramBotToken.contains(":") && userPreferences.telegramChatId.isNotBlank()
                val telegramDisplayText = when {
                    userPreferences.telegramTokenDecryptionFailed -> stringResource(R.string.error_decryption_failed)
                    hasTelegramConfig -> stringResource(R.string.settings_integration_val)
                    else -> notSelectedText
                }

                val hasWebhookConfig = isValidWebhookHttpUrl(userPreferences.webhookUrl)
                val webhookDisplayText = when {
                    userPreferences.webhookUrlDecryptionFailed -> stringResource(R.string.error_decryption_failed)
                    hasWebhookConfig -> stringResource(R.string.settings_integration_val)
                    else -> notSelectedText
                }

                MutateTwoLineSwitchRow(
                    title = stringResource(R.string.settings_telegram_title),
                    subtitle = telegramDisplayText,
                    description = stringResource(R.string.settings_telegram_desc),
                    subtitleColor = if (userPreferences.telegramTokenDecryptionFailed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    checked = userPreferences.telegramEnabled && hasTelegramConfig,
                    onCheckedChange = { isChecked ->
                        if (isChecked) {
                            onUpdateTelegramEnabled(true)
                            if (!hasTelegramConfig) {
                                showTelegramBottomSheet = true
                            }
                        } else {
                            onUpdateTelegramEnabled(false)
                        }
                    },
                    onTextClick = { showTelegramBottomSheet = true }
                )

                MutateTwoLineSwitchRow(
                    title = stringResource(R.string.settings_webhook_title),
                    subtitle = webhookDisplayText,
                    description = stringResource(R.string.settings_webhook_desc),
                    subtitleColor = if (userPreferences.webhookUrlDecryptionFailed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    checked = userPreferences.webhookEnabled && hasWebhookConfig,
                    onCheckedChange = { isChecked ->
                        if (isChecked) {
                            onUpdateWebhookEnabled(true)
                            if (!hasWebhookConfig) {
                                showWebhookBottomSheet = true
                            }
                        } else {
                            onUpdateWebhookEnabled(false)
                        }
                    },
                    onTextClick = { showWebhookBottomSheet = true }
                )
            }

            // ==========================================
            // 3. INTERFACE
            // ==========================================
            MutateCardSection(
                title = stringResource(R.string.section_interface),
                icon = Icons.Outlined.Palette,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "interface" in expandedSections,
                onToggleExpand = { toggleSection("interface") }
            ) {
                val currentThemeDisplayText = when (userPreferences.appThemeMode) {
                    1 -> stringResource(R.string.theme_light)
                    2 -> stringResource(R.string.theme_dark)
                    3 -> stringResource(R.string.theme_oled)
                    else -> stringResource(R.string.theme_system)
                }

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_theme),
                    valueText = currentThemeDisplayText,
                    description = stringResource(R.string.settings_theme_desc),
                    onClick = { showThemeBottomSheet = true }
                )

                val currentLang = com.serhiizbarazkyi.mutate.util.LanguageHelper.getCurrentLanguageTag(context)

                val currentLangDisplayText = when {
                    currentLang.startsWith("id", ignoreCase = true) -> stringResource(R.string.lang_indonesian)
                    currentLang.startsWith("de", ignoreCase = true) -> stringResource(R.string.lang_german)
                    currentLang.startsWith("en", ignoreCase = true) -> stringResource(R.string.lang_english)
                    currentLang.startsWith("es", ignoreCase = true) -> stringResource(R.string.lang_spanish)
                    currentLang.startsWith("fr", ignoreCase = true) -> stringResource(R.string.lang_french)
                    currentLang.startsWith("it", ignoreCase = true) -> stringResource(R.string.lang_italian)
                    currentLang.startsWith("ja", ignoreCase = true) -> stringResource(R.string.lang_japanese)
                    currentLang.startsWith("ko", ignoreCase = true) -> stringResource(R.string.lang_korean)
                    currentLang.startsWith("pl", ignoreCase = true) -> stringResource(R.string.lang_polish)
                    currentLang.startsWith("pt", ignoreCase = true) -> stringResource(R.string.lang_portuguese_br)
                    currentLang.startsWith("tr", ignoreCase = true) -> stringResource(R.string.lang_turkish)
                    currentLang.startsWith("vi", ignoreCase = true) -> stringResource(R.string.lang_vietnamese)
                    currentLang.equals("zh-TW", ignoreCase = true) || currentLang.contains("Hant", ignoreCase = true) || currentLang.contains("TW", ignoreCase = true) || currentLang.contains("HK", ignoreCase = true) -> stringResource(R.string.lang_chinese_traditional)
                    currentLang.startsWith("zh", ignoreCase = true) -> stringResource(R.string.lang_chinese_simplified)
                    currentLang.startsWith("uk", ignoreCase = true) -> stringResource(R.string.lang_ukrainian)
                    else -> stringResource(R.string.theme_system)
                }

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_language),
                    valueText = currentLangDisplayText,
                    description = stringResource(R.string.settings_language_desc),
                    onClick = { showLanguageBottomSheet = true }
                )

                val currentSortDisplayText = when (userPreferences.appSortMode) {
                    1 -> stringResource(R.string.sort_alpha)
                    2 -> stringResource(R.string.sort_by_time)
                    else -> stringResource(R.string.sort_standard)
                }

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_sort),
                    valueText = currentSortDisplayText,
                    description = stringResource(R.string.settings_sort_desc),
                    onClick = { showSortBottomSheet = true }
                )

                val currentBlocksModeText = when (userPreferences.appBlocksMode) {
                    1 -> stringResource(R.string.blocks_state_expanded)
                    2 -> stringResource(R.string.blocks_state_expanded_with_help)
                    else -> stringResource(R.string.blocks_state_collapsed)
                }

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_blocks),
                    valueText = currentBlocksModeText,
                    description = stringResource(R.string.settings_blocks_desc),
                    onClick = { showBlocksModeBottomSheet = true }
                )

                val currentWidgetBgText = when (userPreferences.widgetBackgroundMode) {
                    1 -> stringResource(R.string.widget_bg_translucent)
                    2 -> stringResource(R.string.widget_bg_transparent)
                    else -> stringResource(R.string.widget_bg_standard)
                }

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_widget_background),
                    valueText = currentWidgetBgText,
                    description = stringResource(R.string.settings_widget_bg_desc),
                    onClick = { showWidgetBgBottomSheet = true }
                )
            }

            // ==========================================
            // 4. BATTERY
            // ==========================================
            MutateCardSection(
                title = stringResource(R.string.section_power),
                icon = Icons.Outlined.BatteryChargingFull,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "power" in expandedSections,
                onToggleExpand = { toggleSection("power") }
            ) {
                MutateSwitchRow(
                    label = stringResource(R.string.settings_battery_low),
                    checked = userPreferences.batteryNotLowEnabled,
                    description = stringResource(R.string.settings_battery_low_desc),
                    onCheckedChange = { isChecked -> onUpdateBatteryNotLow(isChecked) }
                )

                MutateSwitchRow(
                    label = stringResource(id = R.string.settings_battery_unrestricted),
                    checked = isIgnoringBatteryOptimizations,
                    description = stringResource(R.string.settings_battery_unrestricted_desc),
                    onCheckedChange = { isChecked ->
                        if (isChecked) {
                            if (BatteryOptimizationHelper.canLaunchDirectBatteryDialog(context)) {
                                BatteryOptimizationHelper.launchDirectBatteryDialog(context) {
                                    pendingBatteryDialogEnabling = true
                                }
                            } else {
                                pendingBatteryDialogEnabling = true
                            }
                        } else {
                            pendingBatteryDialogEnabling = false
                        }
                    }
                )
            }

            // ==========================================
            // 5. SECURITY
            // ==========================================
            val isBiometricEnabled = userPreferences.biometricLockEnabled

            MutateCardSection(
                title = stringResource(R.string.section_security_title),
                icon = Icons.Outlined.Security,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "security" in expandedSections,
                onToggleExpand = { toggleSection("security") }
            ) {
                MutateSwitchRow(
                    label = stringResource(R.string.settings_biometric),
                    checked = isBiometricEnabled,
                    description = stringResource(R.string.settings_biometric_desc),
                    onCheckedChange = { isChecked ->
                        if (isChecked) {
                            if (!BiometricAuthHelper.canAuthenticate(context)) {
                                snackbarState?.showMessage(
                                    biometricSetupMsg,
                                    tone = MutateSnackbarTone.WARNING,
                                    duration = SnackbarDuration.Long
                                )
                            } else {
                                val activity = context as? FragmentActivity
                                if (activity != null) {
                                    BiometricAuthHelper.authenticate(
                                        activity = activity,
                                        title = biometricConfirmTitle,
                                        subtitle = "",
                                        onSuccess = {
                                            onUpdateBiometricLock(true)
                                            snackbarState?.showMessage(biometricEnabledMsg, tone = MutateSnackbarTone.SUCCESS)
                                        },
                                        onError = { onUpdateBiometricLock(false) }
                                    )
                                }
                            }
                        } else {
                            onUpdateBiometricLock(false)
                            snackbarState?.showMessage(biometricDisabledMsg, tone = MutateSnackbarTone.WARNING)
                        }
                    }
                )

                MutateSwitchRow(
                    label = stringResource(R.string.settings_screen_protection),
                    checked = userPreferences.screenProtectionEnabled,
                    enabled = isBiometricEnabled,
                    description = stringResource(R.string.settings_screen_protection_desc),
                    onCheckedChange = { isChecked ->
                        if (isBiometricEnabled) {
                            onUpdateScreenProtection(isChecked)
                        }
                    }
                )
            }

            // ==========================================
            // 6. STORAGE
            // ==========================================
            MutateCardSection(
                title = stringResource(R.string.section_storage),
                icon = Icons.Outlined.Folder,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "storage" in expandedSections,
                onToggleExpand = { toggleSection("storage") }
            ) {
                val currentRetentionDisplayText = when (userPreferences.historyRetentionDays) {
                    UserPreferences.RETENTION_UNLIMITED -> stringResource(R.string.retention_unlimited)
                    365 -> stringResource(R.string.retention_365_days)
                    180 -> stringResource(R.string.retention_180_days)
                    90 -> stringResource(R.string.retention_90_days)
                    7 -> stringResource(R.string.retention_7_days)
                    UserPreferences.RETENTION_LAST_50_COPIES -> stringResource(R.string.settings_retention_last_50_val)
                    else -> stringResource(R.string.retention_30_days)
                }

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_history_retention),
                    valueText = currentRetentionDisplayText,
                    description = stringResource(R.string.settings_history_retention_desc),
                    onClick = { showRetentionBottomSheet = true }
                )

                val isAutoBackupOn = userPreferences.autoBackupEnabled

                val currentBackupIntervalText = when (userPreferences.autoBackupIntervalDays) {
                    1 -> stringResource(R.string.backup_interval_1_day)
                    3 -> stringResource(R.string.backup_interval_3_days)
                    30 -> stringResource(R.string.backup_interval_30_days)
                    else -> stringResource(R.string.backup_interval_7_days)
                }

                MutateTwoLineSwitchRow(
                    title = stringResource(R.string.settings_auto_backup),
                    subtitle = currentBackupIntervalText,
                    description = stringResource(R.string.settings_auto_backup_desc),
                    subtitleColor = MaterialTheme.colorScheme.primary,
                    checked = isAutoBackupOn,
                    onCheckedChange = { isChecked ->
                        onUpdateAutoBackupEnabled(isChecked)
                    },
                    onTextClick = {
                        showBackupIntervalBottomSheet = true
                    }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_export_action),
                    valueText = stringResource(R.string.action_save),
                    description = stringResource(R.string.settings_export_action_sub),
                    onClick = { showExportConfigSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.settings_import_action),
                    valueText = stringResource(R.string.action_restore),
                    description = stringResource(R.string.settings_import_action_sub),
                    onClick = { onImportRequested() }
                )
            }

            // ==========================================
            // 7. ABOUT & FEEDBACK
            // ==========================================
            val appVersionName = remember {
                val raw = BuildConfig.VERSION_NAME
                if (raw.startsWith("v")) raw else "v$raw"
            }

            MutateCardSection(
                title = stringResource(R.string.section_about),
                icon = Icons.Outlined.Apps,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "about" in expandedSections,
                onToggleExpand = { toggleSection("about") }
            ) {
                MutateTwoLinePickerRow(
                    title = stringResource(R.string.about_version),
                    valueText = appVersionName,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.about_version_desc),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, AppConfig.GITHUB_RELEASES_URL.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                        }
                    }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.about_author_manifest_title),
                    valueText = stringResource(R.string.about_author_manifest_action),
                    description = stringResource(R.string.about_author_manifest_sub),
                    onClick = { showAuthorManifestSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.about_how_it_works),
                    valueText = stringResource(R.string.about_action_overview),
                    description = stringResource(R.string.about_how_it_works_desc),
                    onClick = { showHowItWorksSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.about_send_report),
                    valueText = stringResource(R.string.about_action_report),
                    description = stringResource(R.string.about_send_report_desc),
                    onClick = {
                        sendFeedbackEmail(
                            context = context,
                            isBatteryIgnoring = isIgnoringBatteryOptimizations,
                            type = EmailFeedbackType.BUG_REPORT,
                            onError = { snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR) }
                        )
                    }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.about_contact_dev),
                    valueText = stringResource(R.string.about_action_contact),
                    description = stringResource(R.string.about_contact_dev_desc),
                    onClick = { showContactBottomSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.about_privacy_policy),
                    valueText = stringResource(R.string.about_action_view),
                    description = stringResource(R.string.about_privacy_policy_desc),
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, AppConfig.PRIVACY_POLICY_URL.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                        }
                    }
                )
            }
        }

        MutateStatusBarProtection(
            statusBarPadding = statusBarPadding,
            backgroundColor = backgroundColor,
            scrollState = scrollState,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        MutateTopActionIsland(
            scrollState = scrollState,
            statusBarPadding = statusBarPadding,
            isHidden = isTopActionsHidden,
            showDivider = showStatusIcon,
            isSingleAction = !showStatusIcon,
            onMeasuredWidthPx = { topActionsWidthPx = it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(15f),
            statusContent = if (showStatusIcon) {
                {
                    MutateMonitoringStatusIcon(
                        masterMonitoringEnabled = userPreferences.masterMonitoringEnabled,
                        isSleepModeActiveNow = isSleepModeActiveNow,
                        quietHoursEndHour = userPreferences.quietEndHour,
                        onlyWifiEnabled = userPreferences.onlyWifiEnabled
                    )
                }
            } else null,
            actionContent = {
                MutateExpandAllButton(
                    isExpanded = hasAnyExpanded,
                    onClick = {
                        onToggleAllSections(allSectionKeys, !hasAnyExpanded)
                    }
                )
            }
        )
    }

    // Modal BottomSheet for Theme
    if (showThemeBottomSheet) {
        val themeOptions = listOf(
            0 to stringResource(R.string.theme_system),
            1 to stringResource(R.string.theme_light),
            2 to stringResource(R.string.theme_dark),
            3 to stringResource(R.string.theme_oled)
        )

        MutateModalBottomSheet(onDismissRequest = { showThemeBottomSheet = false }) {
            MutatePickerBottomSheetContent(
                title = stringResource(R.string.settings_theme),
                hint = stringResource(R.string.settings_theme_picker_hint),
                options = themeOptions,
                selected = userPreferences.appThemeMode,
                onSelect = {
                    onUpdateTheme(it)
                    showThemeBottomSheet = false
                }
            )
        }
    }

    // Modal BottomSheet for Language
    if (showLanguageBottomSheet) {
        val currentLang = com.serhiizbarazkyi.mutate.util.LanguageHelper.getCurrentLanguageTag(context)
        val languageOptions = listOf(
            "" to stringResource(R.string.theme_system),
            "id" to stringResource(R.string.lang_indonesian),
            "de" to stringResource(R.string.lang_german),
            "en" to stringResource(R.string.lang_english),
            "es" to stringResource(R.string.lang_spanish),
            "fr" to stringResource(R.string.lang_french),
            "it" to stringResource(R.string.lang_italian),
            "pl" to stringResource(R.string.lang_polish),
            "pt-BR" to stringResource(R.string.lang_portuguese_br),
            "vi" to stringResource(R.string.lang_vietnamese),
            "tr" to stringResource(R.string.lang_turkish),
            "ko" to stringResource(R.string.lang_korean),
            "zh-TW" to stringResource(R.string.lang_chinese_traditional),
            "zh-CN" to stringResource(R.string.lang_chinese_simplified),
            "ja" to stringResource(R.string.lang_japanese),
            "uk" to stringResource(R.string.lang_ukrainian)
        )

        MutateModalBottomSheet(onDismissRequest = { showLanguageBottomSheet = false }) {
            MutatePickerBottomSheetContent(
                title = stringResource(R.string.settings_language),
                hint = stringResource(R.string.settings_lang_picker_hint),
                options = languageOptions,
                selected = currentLang,
                onSelect = { tag ->
                    com.serhiizbarazkyi.mutate.util.LanguageHelper.setLanguage(context, tag)
                    showLanguageBottomSheet = false
                },
                fillMaxHeight = true
            )
        }
    }

    // Modal BottomSheet for Sorting
    if (showSortBottomSheet) {
        val sortOptions = listOf(
            0 to stringResource(R.string.sort_standard),
            1 to stringResource(R.string.sort_alpha),
            2 to stringResource(R.string.sort_by_time)
        )

        MutateModalBottomSheet(onDismissRequest = { showSortBottomSheet = false }) {
            MutatePickerBottomSheetContent(
                title = stringResource(R.string.settings_sort),
                hint = stringResource(R.string.settings_sort_picker_hint),
                options = sortOptions,
                selected = userPreferences.appSortMode,
                onSelect = {
                    onUpdateSortMode(it)
                    showSortBottomSheet = false
                }
            )
        }
    }

    // Modal BottomSheet for Blocks State
    if (showBlocksModeBottomSheet) {
        val blocksModeOptions = listOf(
            0 to stringResource(R.string.blocks_state_collapsed),
            1 to stringResource(R.string.blocks_state_expanded),
            2 to stringResource(R.string.blocks_state_expanded_with_help)
        )

        MutateModalBottomSheet(onDismissRequest = { showBlocksModeBottomSheet = false }) {
            MutatePickerBottomSheetContent(
                title = stringResource(R.string.settings_blocks),
                hint = stringResource(R.string.settings_blocks_picker_hint),
                options = blocksModeOptions,
                selected = userPreferences.appBlocksMode,
                onSelect = {
                    onUpdateAppBlocksMode(it)
                    showBlocksModeBottomSheet = false
                }
            )
        }
    }

    // Modal BottomSheet for Widget Background
    if (showWidgetBgBottomSheet) {
        val widgetBgOptions = listOf(
            0 to stringResource(R.string.widget_bg_standard),
            1 to stringResource(R.string.widget_bg_translucent),
            2 to stringResource(R.string.widget_bg_transparent)
        )

        MutateModalBottomSheet(onDismissRequest = { showWidgetBgBottomSheet = false }) {
            MutatePickerBottomSheetContent(
                title = stringResource(R.string.settings_widget_background),
                hint = stringResource(R.string.settings_widget_bg_picker_hint),
                options = widgetBgOptions,
                selected = userPreferences.widgetBackgroundMode,
                onSelect = { mode ->
                    onUpdateWidgetBackgroundMode(mode)
                    showWidgetBgBottomSheet = false
                }
            )
        }
    }

    // Modal BottomSheet for History Retention
    if (showRetentionBottomSheet) {
        val retentionOptions = listOf(
            7 to stringResource(R.string.retention_7_days),
            30 to stringResource(R.string.retention_30_days),
            90 to stringResource(R.string.retention_90_days),
            180 to stringResource(R.string.retention_180_days),
            365 to stringResource(R.string.retention_365_days),
            UserPreferences.RETENTION_LAST_50_COPIES to stringResource(R.string.settings_retention_last_50_val),
            UserPreferences.RETENTION_UNLIMITED to stringResource(R.string.retention_unlimited)
        )

        MutateModalBottomSheet(onDismissRequest = { showRetentionBottomSheet = false }) {
            MutatePickerBottomSheetContent(
                title = stringResource(R.string.settings_history_retention),
                hint = stringResource(R.string.settings_retention_picker_hint),
                options = retentionOptions,
                selected = userPreferences.historyRetentionDays,
                onSelect = { days ->
                    onUpdateRetentionDays(days)
                    showRetentionBottomSheet = false
                }
            )
        }
    }

    if (showBackupIntervalBottomSheet) {
        val backupOptions = listOf(
            1 to stringResource(R.string.backup_interval_1_day),
            3 to stringResource(R.string.backup_interval_3_days),
            7 to stringResource(R.string.backup_interval_7_days),
            30 to stringResource(R.string.backup_interval_30_days)
        )

        var selectedInterval by rememberSaveable(userPreferences.autoBackupIntervalDays) { mutableIntStateOf(userPreferences.autoBackupIntervalDays) }
        var isPasswordProtected by rememberSaveable(userPreferences.autoBackupPasswordProtected) { mutableStateOf(userPreferences.autoBackupPasswordProtected) }
        var autoBackupPassword by rememberSaveable(userPreferences.autoBackupPassword) { mutableStateOf(userPreferences.autoBackupPassword) }
        var passwordVisible by rememberSaveable { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }

        fun saveAndDismiss() {
            val intervalChanged = selectedInterval != userPreferences.autoBackupIntervalDays
            if (isPasswordProtected && userPreferences.autoBackupPasswordDecryptionFailed && autoBackupPassword.isBlank()) {
                if (intervalChanged) {
                    onUpdateAutoBackupInterval(selectedInterval)
                }
                showBackupIntervalBottomSheet = false
                return
            }
            val hasValidPassword = isPasswordProtected && autoBackupPassword.trim().isNotBlank()
            val effectiveProtected = isPasswordProtected && hasValidPassword
            val effectivePassword = if (effectiveProtected) autoBackupPassword.trim() else ""
            val securityChanged = effectiveProtected != userPreferences.autoBackupPasswordProtected ||
                    effectivePassword != userPreferences.autoBackupPassword
            val passwordConfigured = effectiveProtected && (
                    !userPreferences.autoBackupPasswordProtected ||
                            effectivePassword != userPreferences.autoBackupPassword
                    )

            if (intervalChanged) {
                onUpdateAutoBackupInterval(selectedInterval)
            }
            if (securityChanged) {
                onUpdateAutoBackupSecurity(effectiveProtected, effectivePassword)
            }
            if (passwordConfigured) {
                onUpdateAutoBackupEnabled(true)
            }
            showBackupIntervalBottomSheet = false
        }

        LaunchedEffect(isPasswordProtected) {
            if (isPasswordProtected && autoBackupPassword.isBlank()) {
                delay(150.milliseconds)
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {}
            }
        }

        val navBarPadding = rememberStableNavBarBottomPadding()

        MutateModalBottomSheet(onDismissRequest = { saveAndDismiss() }) {
            val scrollState = rememberScrollState()
            val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
            val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)

            LaunchedEffect(isPasswordProtected, imeBottom) {
                if (isPasswordProtected && imeBottom > 0.dp) {
                    delay(120.milliseconds)
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                // 1. Pinned Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.settings_auto_backup_dialog_title),
                        subtitle = stringResource(R.string.settings_auto_backup_dialog_hint)
                    )
                }

                // 2. Scrollable Body
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(bottom = MutateSheetDefaults.bottomPadding)
                    ) {

                Spacer(modifier = Modifier.height(10.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                backupOptions.forEach { [days, label] ->
                                    val isSelected = selectedInterval == days

                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val changed = days != selectedInterval
                                            selectedInterval = days
                                            onUpdateAutoBackupInterval(days)
                                            if (changed) {
                                                onUpdateAutoBackupEnabled(true)
                                            }
                                        },
                                        shapes = ToggleButtonDefaults.shapesFor(52.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = Color.Transparent,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .semantics { role = Role.RadioButton }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontSize = 16.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )

                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }


                    Spacer(modifier = Modifier.height(14.dp))

                            MutateSwitchRow(
                                label = stringResource(R.string.backup_protect_password),
                                checked = isPasswordProtected,
                                onCheckedChange = { newValue ->
                                    executeSecureAction { isPasswordProtected = newValue }
                                }
                            )

                            AnimatedVisibility(
                                visible = !isPasswordProtected,
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                                ) + fadeIn(
                                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                                ),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(
                                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_unencrypted_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors.warning(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = isPasswordProtected,
                        enter = expandVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                        ) + fadeIn(
                            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                        ),
                        exit = shrinkVertically(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                        )
                    ) {
                        Box(modifier = Modifier.padding(top = 8.dp)) {
                            MutateTextField(
                                value = autoBackupPassword,
                                onValueChange = { autoBackupPassword = it },
                                label = stringResource(R.string.backup_password_placeholder),
                                enabled = isPasswordProtected,
                                isPasswordMasked = !passwordVisible,
                                trailingIcon = {
                                    if (autoBackupPassword.isNotEmpty() && isPasswordProtected) {
                                        IconButton(
                                            onClick = {
                                                togglePasswordVisibility(passwordVisible) { passwordVisible = it }
                                            },
                                            shapes = IconButtonDefaults.shapes()
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    // Dual Drum Bottom Sheet for Sleep Mode
    if (showSleepRangeDialog) {
        com.serhiizbarazkyi.mutate.ui.theme.MutateSleepTimeRangeBottomSheet(
            initialStartHour = userPreferences.quietStartHour,
            initialEndHour = userPreferences.quietEndHour,
            onDismiss = { showSleepRangeDialog = false },
            onApply = { startHour, endHour ->
                val changed = startHour != userPreferences.quietStartHour ||
                        endHour != userPreferences.quietEndHour
                onUpdateQuietHours(startHour, endHour)
                if (changed && startHour != endHour && userPreferences.masterMonitoringEnabled) {
                    onUpdateQuietEnabled(true)
                }
            }
        )
    }

    // Telegram Configuration BottomSheet
    if (showTelegramBottomSheet) {
        var tokenInput by rememberSaveable { mutableStateOf(userPreferences.telegramBotToken) }
        var chatIdInput by rememberSaveable { mutableStateOf(userPreferences.telegramChatId) }

        fun saveAndDismiss() {
            val finalToken = tokenInput.trim()
            val finalChatId = chatIdInput.trim()
            if (userPreferences.telegramTokenDecryptionFailed && finalToken.isBlank()) {
                showTelegramBottomSheet = false
                return
            }
            val tokenChanged = finalToken != userPreferences.telegramBotToken
            val chatIdChanged = finalChatId != userPreferences.telegramChatId
            val changed = tokenChanged || chatIdChanged
            if (tokenChanged) {
                onUpdateTelegramBotToken(finalToken)
            }
            if (chatIdChanged) {
                onUpdateTelegramChatId(finalChatId)
            }

            if (!finalToken.contains(":") || finalChatId.isBlank()) {
                if (userPreferences.telegramEnabled) {
                    onUpdateTelegramEnabled(false)
                }
            } else if (changed) {
                onUpdateTelegramEnabled(true)
            }
            showTelegramBottomSheet = false
        }

        MutateModalBottomSheet(onDismissRequest = { saveAndDismiss() }) {
            TelegramConfigBottomSheetContent(
                tokenInput = tokenInput,
                onTokenChange = { tokenInput = it },
                chatIdInput = chatIdInput,
                onChatIdChange = { chatIdInput = it },
                isTesting = isSendingTestTelegram,
                onTest = {
                    if (tokenInput.isNotBlank() && chatIdInput.isNotBlank() && !isSendingTestTelegram) {
                        isSendingTestTelegram = true
                        coroutineScope.launch(Dispatchers.IO) {
                            val testMsg = resources.getString(R.string.settings_telegram_test_msg)
                            val res = ExternalAlertDispatcher.sendTelegramMessage(
                                botToken = tokenInput,
                                chatId = chatIdInput,
                                messageHtml = testMsg,
                                context = context
                            )
                            withContext(Dispatchers.Main) {
                                isSendingTestTelegram = false
                                if (res.isSuccess) {
                                    snackbarState?.showMessage(
                                        telegramTestOkMsg,
                                        tone = MutateSnackbarTone.SUCCESS,
                                        duration = SnackbarDuration.Long
                                    )
                                } else {
                                    snackbarState?.showMessage(
                                        resources.getString(R.string.settings_telegram_error, res.exceptionOrNull()?.message.orEmpty()),
                                        tone = MutateSnackbarTone.ERROR,
                                        duration = SnackbarDuration.Long
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    // Webhook Configuration BottomSheet
    if (showWebhookBottomSheet) {
        var urlInput by rememberSaveable { mutableStateOf(userPreferences.webhookUrl) }

        fun saveAndDismiss() {
            val finalUrl = urlInput.trim()
            if (userPreferences.webhookUrlDecryptionFailed && finalUrl.isBlank()) {
                showWebhookBottomSheet = false
                return
            }
            val changed = finalUrl != userPreferences.webhookUrl
            if (changed) {
                onUpdateWebhookUrl(finalUrl)
            }

            if (!isValidWebhookHttpUrl(finalUrl)) {
                if (userPreferences.webhookEnabled) {
                    onUpdateWebhookEnabled(false)
                }
            } else if (changed) {
                onUpdateWebhookEnabled(true)
            }
            showWebhookBottomSheet = false
        }

        MutateModalBottomSheet(onDismissRequest = { saveAndDismiss() }) {
            WebhookConfigBottomSheetContent(
                urlInput = urlInput,
                onUrlChange = { urlInput = it },
                isTesting = isSendingTestWebhook,
                onTest = {
                    if (urlInput.isNotBlank() && !isSendingTestWebhook) {
                        isSendingTestWebhook = true
                        coroutineScope.launch(Dispatchers.IO) {
                            val res = ExternalAlertDispatcher.sendWebhook(
                                webhookUrl = urlInput,
                                siteName = resources.getString(R.string.settings_webhook_test_site),
                                siteUrl = "https://example.com",
                                changeSummary = resources.getString(R.string.settings_webhook_test_summary),
                                context = context
                            )
                            withContext(Dispatchers.Main) {
                                isSendingTestWebhook = false
                                if (res.isSuccess) {
                                    snackbarState?.showMessage(
                                        webhookOkMsg,
                                        tone = MutateSnackbarTone.SUCCESS,
                                        duration = SnackbarDuration.Long
                                    )
                                } else {
                                    snackbarState?.showMessage(
                                        resources.getString(R.string.settings_webhook_error, res.exceptionOrNull()?.message.orEmpty()),
                                        tone = MutateSnackbarTone.ERROR,
                                        duration = SnackbarDuration.Long
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    // Modal BottomSheet for 1-Tap Export directly into Documents/Mutate with persistent password storage
    if (showExportConfigSheet) {
        var isPasswordProtected by rememberSaveable(userPreferences.exportPasswordProtected) { mutableStateOf(userPreferences.exportPasswordProtected) }
        var exportPassword by rememberSaveable(userPreferences.exportPassword) { mutableStateOf(userPreferences.exportPassword) }
        var passwordVisible by rememberSaveable { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        var exportPasswordError by rememberSaveable { mutableStateOf(false) }

        fun saveAndDismiss() {
            if (isPasswordProtected && userPreferences.exportPasswordDecryptionFailed && exportPassword.isBlank()) {
                showExportConfigSheet = false
                return
            }
            val effectiveProtected = isPasswordProtected && exportPassword.trim().isNotBlank()
            val effectivePassword = if (effectiveProtected) exportPassword.trim() else ""
            val securityChanged = effectiveProtected != userPreferences.exportPasswordProtected ||
                    effectivePassword != userPreferences.exportPassword

            if (securityChanged) {
                onUpdateExportSecurity(effectiveProtected, effectivePassword)
            }
            showExportConfigSheet = false
        }

        LaunchedEffect(isPasswordProtected) {
            if (isPasswordProtected && exportPassword.isBlank()) {
                delay(150.milliseconds)
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {}
            }
        }

        val navBarPadding = rememberStableNavBarBottomPadding()

        MutateModalBottomSheet(onDismissRequest = { saveAndDismiss() }) {
            val scrollState = rememberScrollState()
            val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
            val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)

            LaunchedEffect(isPasswordProtected, imeBottom) {
                if (isPasswordProtected && imeBottom > 0.dp) {
                    delay(120.milliseconds)
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.backup_export_dialog_title),
                        subtitle = stringResource(R.string.backup_export_dialog_hint)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(bottom = MutateSheetDefaults.bottomPadding)
                    ) {

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            MutateSwitchRow(
                                label = stringResource(R.string.backup_protect_password),
                                checked = isPasswordProtected,
                                onCheckedChange = { newValue ->
                                    executeSecureAction { isPasswordProtected = newValue }
                                }
                            )

                            AnimatedVisibility(
                                visible = !isPasswordProtected,
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                                ) + fadeIn(
                                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                                ),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(
                                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.backup_unencrypted_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors.warning(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = isPasswordProtected,
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                                ) + fadeIn(
                                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                                ),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(
                                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                                )
                            ) {
                                Box(modifier = Modifier.padding(top = 8.dp)) {
                                    MutateTextField(
                                        value = exportPassword,
                                        onValueChange = {
                                            exportPassword = it
                                            if (exportPasswordError) exportPasswordError = false
                                        },
                                        label = stringResource(R.string.backup_password_placeholder),
                                        isError = exportPasswordError,
                                        supportingText = if (exportPasswordError) {
                                            stringResource(R.string.backup_error_empty_password)
                                        } else null,
                                        enabled = isPasswordProtected,
                                        isPasswordMasked = !passwordVisible,
                                        trailingIcon = {
                                            if (exportPassword.isNotEmpty() && isPasswordProtected) {
                                                IconButton(
                                                    onClick = {
                                                        togglePasswordVisibility(passwordVisible) { passwordVisible = it }
                                                    },
                                                    shapes = IconButtonDefaults.shapes()
                                                ) {
                                                    Icon(
                                                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                val trimmedPassword = if (isPasswordProtected) exportPassword.trim() else ""
                                if (isPasswordProtected && trimmedPassword.isBlank()) {
                                    exportPasswordError = true
                                    return@Button
                                }
                                val securityChanged = isPasswordProtected != userPreferences.exportPasswordProtected ||
                                        trimmedPassword != userPreferences.exportPassword
                                if (securityChanged) {
                                    onUpdateExportSecurity(isPasswordProtected, trimmedPassword)
                                }
                                val pass = if (isPasswordProtected) trimmedPassword else null
                                onExportToDocuments(pass)
                                showExportConfigSheet = false
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .height(48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_export_database),
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet: Author's Note & Manifesto
    if (showAuthorManifestSheet) {
        val sheetScrollState = rememberScrollState()
        val navBarPadding = rememberStableNavBarBottomPadding()

        MutateModalBottomSheet(onDismissRequest = { showAuthorManifestSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                // 1. Pinned header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.about_author_manifest_sheet_title),
                        subtitle = stringResource(R.string.about_author_manifest_sheet_subtitle),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    )
                }

                // 2. Scrollable letter body with soft bottom fading edge
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = navBarPadding)
                        .bottomFadingEdge(
                            bottomFadeLength = 48.dp,
                            backgroundColor = MaterialTheme.colorScheme.background
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(sheetScrollState)
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = MutateShapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.about_author_manifest_text),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Bottom Sheet: How it works & Guide
    if (showHowItWorksSheet) {
        val sheetScrollState = rememberScrollState()
        val navBarPadding = rememberStableNavBarBottomPadding()

        MutateModalBottomSheet(onDismissRequest = { showHowItWorksSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                // 1. Pinned header (staying firmly in place)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.about_how_it_works),
                        subtitle = stringResource(R.string.about_how_it_works_sheet_hint),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    )
                }

                // 2. Scrollable body with smooth bottom fading edge
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = navBarPadding)
                        .bottomFadingEdge(
                            bottomFadeLength = 48.dp,
                            backgroundColor = MaterialTheme.colorScheme.background
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(sheetScrollState)
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AboutInfoCard(
                            icon = Icons.Outlined.Security,
                            title = stringResource(R.string.guide_privacy_title),
                            description = stringResource(R.string.guide_privacy_desc)
                        )
                        AboutInfoCard(
                            icon = Icons.Outlined.AutoMode,
                            title = stringResource(R.string.guide_adaptive_title),
                            description = stringResource(R.string.guide_adaptive_desc)
                        )
                        AboutInfoCard(
                            icon = Icons.Outlined.TouchApp,
                            title = stringResource(R.string.guide_selector_title),
                            description = stringResource(R.string.guide_selector_desc)
                        )
                        AboutInfoCard(
                            icon = Icons.Outlined.Block,
                            title = stringResource(R.string.guide_ignore_title),
                            description = stringResource(R.string.guide_ignore_desc)
                        )
                        AboutInfoCard(
                            icon = Icons.Outlined.Code,
                            title = stringResource(R.string.guide_js_title),
                            description = stringResource(R.string.guide_js_desc)
                        )
                        AboutInfoCard(
                            icon = Icons.Outlined.NotificationsActive,
                            title = stringResource(R.string.guide_triggers_title),
                            description = stringResource(R.string.guide_triggers_desc)
                        )
                        AboutInfoCard(
                            icon = Icons.Outlined.Dns,
                            title = stringResource(R.string.guide_cache_title),
                            description = stringResource(R.string.guide_cache_desc)
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Bottom Sheet: Contact developer
    if (showContactBottomSheet) {
        MutateModalBottomSheet(onDismissRequest = { showContactBottomSheet = false }) {
            MutateSheetPinnedBody(
                title = stringResource(R.string.about_contact_dev),
                subtitle = stringResource(R.string.about_contact_sheet_hint)
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Telegram
                    Surface(
                        shape = MutateShapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MutateShapes.large)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = MaterialTheme.colorScheme.primary),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showContactBottomSheet = false
                                    try {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            AppConfig.TELEGRAM_BOT_URL.toUri()
                                        ).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                    }
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Telegram",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = AppConfig.TELEGRAM_BOT_HANDLE,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Email
                    Surface(
                        shape = MutateShapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MutateShapes.large)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = MaterialTheme.colorScheme.primary),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showContactBottomSheet = false
                                    sendFeedbackEmail(
                                        context = context,
                                        isBatteryIgnoring = isIgnoringBatteryOptimizations,
                                        type = EmailFeedbackType.GENERAL_FEEDBACK,
                                        onError = { snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR) }
                                    )
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MailOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Email",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = AppConfig.SUPPORT_EMAIL,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

            }
        }
    }

    pendingBatteryDialogEnabling?.let { enabling ->
        MutateConfirmDialog(
            title = stringResource(R.string.settings_battery_unrestricted),
            message = stringResource(
                if (enabling) R.string.settings_battery_unrestricted_hint
                else R.string.settings_battery_restore_hint
            ),
            confirmButtonText = stringResource(R.string.action_open_site),
            dismissButtonText = stringResource(R.string.action_cancel),
            icon = Icons.Outlined.BatteryChargingFull,
            onConfirm = {
                pendingBatteryDialogEnabling = null
                BatteryOptimizationHelper.openBatteryUsageSettings(
                    context = context,
                    onAllFailed = {
                        snackbarState?.showMessage(batteryOpenManualMsg, tone = MutateSnackbarTone.ERROR)
                    }
                )
            },
            onDismiss = { pendingBatteryDialogEnabling = null }
        )
    }
}

@Composable
private fun TelegramConfigBottomSheetContent(
    tokenInput: String,
    onTokenChange: (String) -> Unit,
    chatIdInput: String,
    onChatIdChange: (String) -> Unit,
    isTesting: Boolean,
    onTest: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    var showValidationErrors by rememberSaveable { mutableStateOf(false) }
    val isTokenError = showValidationErrors && tokenInput.isBlank()
    val isChatIdError = showValidationErrors && chatIdInput.isBlank()

    val navBarPadding = rememberStableNavBarBottomPadding()
    val scrollState = rememberScrollState()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            MutateSheetHeader(
                title = stringResource(R.string.settings_telegram_title),
                subtitle = stringResource(R.string.settings_telegram_dialog_hint)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .padding(bottom = effectiveBottomPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(bottom = MutateSheetDefaults.bottomPadding)
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MutateTextField(
                            value = tokenInput,
                            onValueChange = onTokenChange,
                            label = stringResource(R.string.settings_telegram_token),
                            isError = isTokenError,
                            supportingText = if (isTokenError) stringResource(R.string.settings_telegram_empty) else null,
                            trailingIcon = if (tokenInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTokenChange("")
                                        },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_clear),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(
                                text = stringResource(R.string.settings_telegram_hint_botfather),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(MutateShapes.extraSmall)
                                    .clickable {
                                        try {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                "https://t.me/BotFather".toUri()
                                            ).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                        }
                                    }
                                    .padding(vertical = 2.dp, horizontal = 4.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MutateTextField(
                            value = chatIdInput,
                            onValueChange = onChatIdChange,
                            label = stringResource(R.string.settings_telegram_chat_id),
                            isError = isChatIdError,
                            supportingText = if (isChatIdError) stringResource(R.string.settings_telegram_empty) else null,
                            trailingIcon = if (chatIdInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onChatIdChange("")
                                        },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_clear),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(
                                text = stringResource(R.string.settings_telegram_hint_userinfobot),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(MutateShapes.extraSmall)
                                    .clickable {
                                        try {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                "https://t.me/userinfobot".toUri()
                                            ).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                        }
                                    }
                                    .padding(vertical = 2.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                MutateUtilityActionButton(
                    text = stringResource(R.string.settings_test_connection),
                    icon = Icons.Outlined.NetworkCheck,
                    isLoading = isTesting,
                    fillMaxWidth = true,
                    height = 48.dp,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    onClick = {
                        if (tokenInput.isBlank() || chatIdInput.isBlank()) {
                            showValidationErrors = true
                        } else {
                            showValidationErrors = false
                            onTest()
                        }
                    }
                )

            }
        }
    }
}

@Composable
private fun WebhookConfigBottomSheetContent(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    isTesting: Boolean,
    onTest: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    var showValidationError by rememberSaveable { mutableStateOf(false) }
    val localNetworkDeniedMsg = stringResource(R.string.error_local_network_permission)
    val localNetworkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onTest()
        } else {
            snackbarState?.showMessage(
                message = localNetworkDeniedMsg,
                tone = MutateSnackbarTone.ERROR,
                duration = SnackbarDuration.Long
            )
        }
    }
    val trimmedUrl = urlInput.trim()
    val isValidUrl = isValidWebhookHttpUrl(trimmedUrl)
    val isBlankError = showValidationError && trimmedUrl.isBlank()
    val isInvalidUrlError = showValidationError && trimmedUrl.isNotBlank() && !isValidUrl
    val isInsecureHttp = trimmedUrl.startsWith("http://", ignoreCase = true)

    val navBarPadding = rememberStableNavBarBottomPadding()
    val scrollState = rememberScrollState()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            MutateSheetHeader(
                title = stringResource(R.string.settings_webhook_title),
                subtitle = stringResource(R.string.settings_webhook_dialog_hint)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .padding(bottom = effectiveBottomPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(bottom = MutateSheetDefaults.bottomPadding)
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MutateTextField(
                        value = urlInput,
                        onValueChange = onUrlChange,
                        label = stringResource(R.string.label_webhook_url_placeholder),
                        isError = isBlankError || isInvalidUrlError,
                        supportingText = when {
                            isBlankError -> stringResource(R.string.settings_webhook_empty)
                            isInvalidUrlError -> stringResource(R.string.error_invalid_url_format)
                            else -> null
                        },
                        trailingIcon = if (urlInput.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUrlChange("")
                                    },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AnimatedVisibility(
                        visible = isInsecureHttp,
                        enter = expandVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                        ) + fadeIn(
                            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                        ),
                        exit = shrinkVertically(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.settings_webhook_http_warning),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors.warning(),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = stringResource(R.string.settings_webhook_hint_discord),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(MutateShapes.extraSmall)
                                .clickable {
                                    try {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            "https://support.discord.com/hc/en-us/articles/228383668-Intro-to-Webhooks".toUri()
                                        ).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                    }
                                }
                                .padding(vertical = 2.dp, horizontal = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                MutateUtilityActionButton(
                    text = stringResource(R.string.settings_test_connection),
                    icon = Icons.Outlined.NetworkCheck,
                    isLoading = isTesting,
                    fillMaxWidth = true,
                    height = 48.dp,
                    modifier = Modifier.padding(horizontal = 24.dp),
                    onClick = {
                        if (trimmedUrl.isBlank() || !isValidUrl) {
                            showValidationError = true
                        } else {
                            showValidationError = false
                            if (Build.VERSION.SDK_INT >= 37 &&
                                LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, trimmedUrl)
                            ) {
                                localNetworkLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                            } else {
                                onTest()
                            }
                        }
                    }
                )

            }
        }
    }
}

private object AppConfig {
    const val SUPPORT_EMAIL = "mutate.app.support@gmail.com"
    const val TELEGRAM_BOT_URL = "https://t.me/mutate_app_support_bot"
    const val TELEGRAM_BOT_HANDLE = "@mutate_app_support_bot"
    const val PRIVACY_POLICY_URL = "https://github.com/serhii-zbarazkyi/Mutate/blob/main/PRIVACY.md"
    const val GITHUB_RELEASES_URL = "https://github.com/serhii-zbarazkyi/Mutate/releases"
}

private enum class EmailFeedbackType {
    BUG_REPORT,
    GENERAL_FEEDBACK
}

private fun sendFeedbackEmail(
    context: Context,
    isBatteryIgnoring: Boolean,
    type: EmailFeedbackType,
    onError: () -> Unit
) {
    val packageInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()

    val versionName = packageInfo?.versionName ?: "1.0"
    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo?.longVersionCode ?: 1L
    } else {
        @Suppress("DEPRECATION")
        packageInfo?.versionCode?.toLong() ?: 1L
    }

    val batteryStatus = if (isBatteryIgnoring) {
        context.getString(R.string.about_email_battery_unrestricted)
    } else {
        context.getString(R.string.about_email_battery_optimized)
    }

    val [subject, bodyPrompt, sectionTitle] = when (type) {
        EmailFeedbackType.BUG_REPORT -> Triple(
            context.getString(R.string.about_report_email_subject, versionName, Build.MODEL),
            context.getString(R.string.about_email_prompt_bug_report),
            context.getString(R.string.about_email_section_diagnostics)
        )
        EmailFeedbackType.GENERAL_FEEDBACK -> Triple(
            context.getString(R.string.about_feedback_email_subject, versionName, Build.MODEL),
            context.getString(R.string.about_email_prompt_feedback),
            context.getString(R.string.about_email_section_app_info)
        )
    }

    val emailBody = buildString {
        append(bodyPrompt)
        appendLine("───────────────────────")
        appendLine(sectionTitle)
        appendLine("• App: Mutate v$versionName ($versionCode)")
        appendLine("• Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
        appendLine("• Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        appendLine("• Battery: $batteryStatus")
        appendLine("• Locale: ${Locale.getDefault().toLanguageTag()}")
        append("───────────────────────")
    }

    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:".toUri()
        putExtra(Intent.EXTRA_EMAIL, arrayOf(AppConfig.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, emailBody)
    }

    try {
        val chooserTitle = when (type) {
            EmailFeedbackType.BUG_REPORT -> context.getString(R.string.about_send_report)
            EmailFeedbackType.GENERAL_FEEDBACK -> context.getString(R.string.about_contact_dev)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    } catch (_: Exception) {
        onError()
    }
}

private fun isValidWebhookHttpUrl(rawUrl: String): Boolean {
    val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
    return parsed.scheme == "http" || parsed.scheme == "https"
}

@Composable
private fun AboutInfoCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

