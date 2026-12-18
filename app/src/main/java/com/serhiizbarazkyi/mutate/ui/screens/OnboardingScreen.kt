package com.serhiizbarazkyi.mutate.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.serhiizbarazkyi.mutate.NotificationHelper
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.ui.theme.MutateConfirmDialog
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.verticalFadingEdges
import com.serhiizbarazkyi.mutate.util.BatteryOptimizationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })

    val isSystemLangSupported = remember { com.serhiizbarazkyi.mutate.util.LanguageHelper.isSystemLanguageSupported() }
    var hasAutoPromptedLanguage by rememberSaveable { mutableStateOf(false) }
    var showLanguageBottomSheet by rememberSaveable { mutableStateOf(false) }

    // Polite automatic prompt ONLY if device system language is not yet supported
    LaunchedEffect(Unit) {
        if (!isSystemLangSupported && !hasAutoPromptedLanguage) {
            hasAutoPromptedLanguage = true
            showLanguageBottomSheet = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isCompactHeight = maxHeight < 520.dp
        val isWideCompact = isCompactHeight && maxWidth >= 560.dp

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header: Compact in landscape, 48.dp in portrait/tablet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactHeight) 40.dp else 48.dp)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Page indicator capsules
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        val isSelected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 8.dp,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "indicatorWidth"
                        )
                        val color by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "indicatorColor"
                        )

                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                // Top header actions: Language switch & Skip button
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showLanguageBottomSheet = true
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = stringResource(R.string.settings_language),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val isSkipVisible = pagerState.currentPage < 2
                    AnimatedVisibility(
                        visible = isSkipVisible,
                        enter = expandHorizontally(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            expandFrom = Alignment.Start
                        ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = shrinkHorizontally(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            shrinkTowards = Alignment.Start
                        ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                    ) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onComplete()
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                .height(36.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Pager with soft top/bottom fade to prevent sharp clipping when scrolled
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalFadingEdges(
                        topFadeLength = if (isCompactHeight) 14.dp else 0.dp,
                        bottomFadeLength = if (isCompactHeight) 18.dp else 12.dp,
                        backgroundColor = MaterialTheme.colorScheme.background
                    )
            ) {
                HorizontalPager(
                    state = pagerState,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    when (pageIndex) {
                        0 -> OnboardingStepOne(isCompactHeight = isCompactHeight, isWideCompact = isWideCompact)
                        1 -> OnboardingStepTwo(isCompactHeight = isCompactHeight, isWideCompact = isWideCompact)
                        2 -> OnboardingStepThree(isCompactHeight = isCompactHeight, isWideCompact = isWideCompact)
                    }
                }
            }

            // Bottom action button: compact padding in landscape, 48.dp in portrait/tablet
            val isLastPage = pagerState.currentPage == 2
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 8.dp else 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        if (isLastPage) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onComplete()
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .height(if (isCompactHeight) 44.dp else 48.dp)
                ) {
                    Text(
                        text = stringResource(if (isLastPage) R.string.onboarding_start else R.string.onboarding_next),
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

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

            com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet(
                onDismissRequest = { showLanguageBottomSheet = false }
            ) {
                com.serhiizbarazkyi.mutate.ui.theme.MutatePickerBottomSheetContent(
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
    }
}

@Composable
private fun OnboardingStepOne(
    isCompactHeight: Boolean,
    isWideCompact: Boolean
) {
    val circleSize = if (isCompactHeight) 42.dp else 56.dp
    val markSize = if (isCompactHeight) 20.dp else 26.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isWideCompact) 680.dp else 560.dp)
                .fillMaxWidth()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = if (isCompactHeight) 8.dp else 24.dp,
                    bottom = if (isCompactHeight) 18.dp else 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(circleSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    OnboardingBrandMark(modifier = Modifier.size(markSize))
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_step1_title),
                    fontSize = if (isCompactHeight) 18.sp else 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.onboarding_step1_subtitle),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isCompactHeight) {
                Spacer(modifier = Modifier.height(2.dp))
            }

            if (isWideCompact) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OnboardingFeatureCard(
                            icon = Icons.Outlined.Code,
                            title = stringResource(R.string.onboarding_feature_open_title),
                            description = stringResource(R.string.onboarding_feature_open_desc),
                            modifier = Modifier.weight(1f)
                        )
                        OnboardingFeatureCard(
                            icon = Icons.Outlined.Tune,
                            title = stringResource(R.string.onboarding_feature_pro_title),
                            description = stringResource(R.string.onboarding_feature_pro_desc),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.Security,
                        title = stringResource(R.string.onboarding_feature_privacy_title),
                        description = stringResource(R.string.onboarding_feature_privacy_desc)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.Code,
                        title = stringResource(R.string.onboarding_feature_open_title),
                        description = stringResource(R.string.onboarding_feature_open_desc)
                    )
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.Tune,
                        title = stringResource(R.string.onboarding_feature_pro_title),
                        description = stringResource(R.string.onboarding_feature_pro_desc)
                    )
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.Security,
                        title = stringResource(R.string.onboarding_feature_privacy_title),
                        description = stringResource(R.string.onboarding_feature_privacy_desc)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepTwo(
    isCompactHeight: Boolean,
    isWideCompact: Boolean
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var isNotificationGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    var isBatteryIgnoring by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }
    var showBatterySettingsDialog by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        isNotificationGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        isBatteryIgnoring = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
        onPauseOrDispose {}
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val activity = context as? Activity
            if (activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            ) {
                NotificationHelper.openChannelSettings(context)
            }
        }
    }

    val circleSize = if (isCompactHeight) 42.dp else 56.dp
    val iconSize = if (isCompactHeight) 22.dp else 28.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isWideCompact) 680.dp else 560.dp)
                .fillMaxWidth()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = if (isCompactHeight) 8.dp else 24.dp,
                    bottom = if (isCompactHeight) 18.dp else 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(circleSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_step2_title),
                    fontSize = if (isCompactHeight) 18.sp else 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.onboarding_step2_subtitle),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isCompactHeight) {
                Spacer(modifier = Modifier.height(2.dp))
            }

            val notifCard: @Composable (Modifier) -> Unit = { cardModifier ->
                OnboardingActionCard(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.onboarding_perm_notif_title),
                    description = stringResource(R.string.onboarding_perm_notif_desc),
                    isDone = isNotificationGranted,
                    modifier = cardModifier,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }

            val batteryCard: @Composable (Modifier) -> Unit = { cardModifier ->
                OnboardingActionCard(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = stringResource(R.string.onboarding_perm_battery_title),
                    description = stringResource(R.string.onboarding_perm_battery_desc),
                    isDone = isBatteryIgnoring,
                    modifier = cardModifier,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (BatteryOptimizationHelper.canLaunchDirectBatteryDialog(context)) {
                            BatteryOptimizationHelper.launchDirectBatteryDialog(context) {
                                showBatterySettingsDialog = true
                            }
                        } else {
                            showBatterySettingsDialog = true
                        }
                    }
                )
            }

            if (isWideCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    notifCard(Modifier.weight(1f))
                    batteryCard(Modifier.weight(1f))
                }
            } else {
                notifCard(Modifier)
                batteryCard(Modifier)
            }
        }
    }

    if (showBatterySettingsDialog) {
        MutateConfirmDialog(
            title = stringResource(R.string.onboarding_perm_battery_title),
            message = stringResource(
                if (isBatteryIgnoring) R.string.settings_battery_restore_hint
                else R.string.settings_battery_unrestricted_hint
            ),
            confirmButtonText = stringResource(R.string.action_open_site),
            dismissButtonText = stringResource(R.string.action_cancel),
            icon = Icons.Outlined.BatteryChargingFull,
            onConfirm = {
                showBatterySettingsDialog = false
                BatteryOptimizationHelper.openBatteryUsageSettings(context)
            },
            onDismiss = { showBatterySettingsDialog = false }
        )
    }
}

@Composable
private fun OnboardingStepThree(
    isCompactHeight: Boolean,
    isWideCompact: Boolean
) {
    val circleSize = if (isCompactHeight) 42.dp else 56.dp
    val iconSize = if (isCompactHeight) 22.dp else 28.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isWideCompact) 680.dp else 560.dp)
                .fillMaxWidth()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = if (isCompactHeight) 8.dp else 24.dp,
                    bottom = if (isCompactHeight) 18.dp else 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MutateStatusColors.active().copy(alpha = 0.14f),
                modifier = Modifier.size(circleSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MutateStatusColors.active(),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_step3_title),
                    fontSize = if (isCompactHeight) 18.sp else 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.onboarding_step3_subtitle),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isCompactHeight) {
                Spacer(modifier = Modifier.height(2.dp))
            }

            if (isWideCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.Share,
                        title = stringResource(R.string.onboarding_tip_add_title),
                        description = stringResource(R.string.onboarding_tip_add_desc),
                        modifier = Modifier.weight(1f)
                    )
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.TouchApp,
                        title = stringResource(R.string.onboarding_tip_precision_title),
                        description = stringResource(R.string.onboarding_tip_precision_desc),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.Share,
                        title = stringResource(R.string.onboarding_tip_add_title),
                        description = stringResource(R.string.onboarding_tip_add_desc)
                    )
                    OnboardingFeatureCard(
                        icon = Icons.Outlined.TouchApp,
                        title = stringResource(R.string.onboarding_tip_precision_title),
                        description = stringResource(R.string.onboarding_tip_precision_desc)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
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

@Composable
private fun OnboardingActionCard(
    icon: ImageVector,
    title: String,
    description: String,
    isDone: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activeColor = MutateStatusColors.active()
    val motionScheme = MaterialTheme.motionScheme
    val pillContainerColor by animateColorAsState(
        targetValue = if (isDone) activeColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primary,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "permissionPillColor"
    )

    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .clip(MutateShapes.large)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onClick,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pillContainerColor,
                        contentColor = if (isDone) activeColor else MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    contentPadding = PaddingValues(
                        horizontal = if (isDone) 14.dp else 18.dp,
                        vertical = 0.dp
                    ),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                        .height(36.dp)
                ) {
                    AnimatedContent(
                        targetState = isDone,
                        transitionSpec = {
                            fadeIn(motionScheme.fastEffectsSpec()).togetherWith(
                                fadeOut(motionScheme.fastEffectsSpec())
                            )
                        },
                        contentAlignment = Alignment.Center,
                        label = "permissionActionState"
                    ) { granted ->
                        if (granted) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = activeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.onboarding_status_allowed),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = activeColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.onboarding_action_allow),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingBrandMark(modifier: Modifier = Modifier) {
    val blue = Color(0xFF1A73E8)
    val red = Color(0xFFE53935)
    val yellow = Color(0xFFFBC02D)

    Canvas(modifier = modifier) {
        val strokeWidth = size.width * 0.22f
        val spacing = size.width * 0.34f
        val cx = size.width / 2f
        val topY = strokeWidth / 2f + size.height * 0.08f
        val bottomY = size.height - strokeWidth / 2f - size.height * 0.08f

        val colors = listOf(blue, red, yellow)
        val xPositions = listOf(cx - spacing, cx, cx + spacing)

        for (i in 0..2) {
            drawLine(
                color = colors[i],
                start = Offset(xPositions[i], topY),
                end = Offset(xPositions[i], bottomY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}