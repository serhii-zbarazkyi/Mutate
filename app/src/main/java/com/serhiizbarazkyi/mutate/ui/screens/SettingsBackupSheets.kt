package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateSwitchRow
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutoBackupSettingsBottomSheet(
    userPreferences: UserPreferences,
    onUpdateAutoBackupEnabled: (Boolean) -> Unit,
    onUpdateAutoBackupInterval: (Int) -> Unit,
    onUpdateAutoBackupSecurity: (enabled: Boolean, password: String) -> Unit,
    executeSecureAction: (() -> Unit) -> Unit,
    togglePasswordVisibility: (Boolean, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val backupOptions = listOf(
        1 to stringResource(R.string.backup_interval_1_day),
        3 to stringResource(R.string.backup_interval_3_days),
        7 to stringResource(R.string.backup_interval_7_days),
        30 to stringResource(R.string.backup_interval_30_days)
    )

    var selectedInterval by rememberSaveable(userPreferences.autoBackupIntervalDays) {
        mutableIntStateOf(userPreferences.autoBackupIntervalDays)
    }
    var isPasswordProtected by rememberSaveable(userPreferences.autoBackupPasswordProtected) {
        mutableStateOf(userPreferences.autoBackupPasswordProtected)
    }
    var autoBackupPassword by rememberSaveable(userPreferences.autoBackupPassword) {
        mutableStateOf(userPreferences.autoBackupPassword)
    }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    fun saveAndDismiss() {
        val intervalChanged = selectedInterval != userPreferences.autoBackupIntervalDays
        if (isPasswordProtected && userPreferences.autoBackupPasswordDecryptionFailed && autoBackupPassword.isBlank()) {
            if (intervalChanged) {
                onUpdateAutoBackupInterval(selectedInterval)
            }
            onDismiss()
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
        onDismiss()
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
                    title = stringResource(R.string.settings_auto_backup_dialog_title),
                    subtitle = stringResource(R.string.settings_auto_backup_dialog_hint)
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
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(MutateDimens.sectionSpacing)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap)
                        ) {
                            backupOptions.forEachIndexed { index, [days, label] ->
                                val isSelected = selectedInterval == days
                                val cardShape = mutateSegmentedCardShape(index, backupOptions.size)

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
                                    shapes = ToggleButtonShapes(
                                        shape = cardShape,
                                        pressedShape = cardShape,
                                        checkedShape = cardShape
                                    ),
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    contentPadding = PaddingValues(horizontal = MutateDimens.cardPaddingHorizontal, vertical = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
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
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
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

                        Surface(
                            shape = MutateShapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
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
                                        color = MutateStatusColors.warning(),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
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
                                    Box(modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 4.dp)) {
                                        MutateTextField(
                                            value = autoBackupPassword,
                                            onValueChange = { autoBackupPassword = it },
                                            label = stringResource(R.string.backup_password_placeholder),
                                            showLabelAbove = true,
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
                                                            contentDescription = stringResource(
                                                                if (passwordVisible) R.string.action_hide_password else R.string.action_show_password
                                                            ),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportConfigBottomSheet(
    userPreferences: UserPreferences,
    onUpdateExportSecurity: (enabled: Boolean, password: String) -> Unit,
    onExportToDocuments: (password: String?) -> Unit,
    executeSecureAction: (() -> Unit) -> Unit,
    togglePasswordVisibility: (Boolean, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var isPasswordProtected by rememberSaveable(userPreferences.exportPasswordProtected) {
        mutableStateOf(userPreferences.exportPasswordProtected)
    }
    var exportPassword by rememberSaveable(userPreferences.exportPassword) {
        mutableStateOf(userPreferences.exportPassword)
    }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var exportPasswordError by rememberSaveable { mutableStateOf(false) }

    fun saveAndDismiss() {
        if (isPasswordProtected && userPreferences.exportPasswordDecryptionFailed && exportPassword.isBlank()) {
            onDismiss()
            return
        }
        val effectiveProtected = isPasswordProtected && exportPassword.trim().isNotBlank()
        val effectivePassword = if (effectiveProtected) exportPassword.trim() else ""
        val securityChanged = effectiveProtected != userPreferences.exportPasswordProtected ||
                effectivePassword != userPreferences.exportPassword

        if (securityChanged) {
            onUpdateExportSecurity(effectiveProtected, effectivePassword)
        }
        onDismiss()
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

                    Surface(
                        shape = MutateShapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp)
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
                                    color = MutateStatusColors.warning(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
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
                                Box(modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 4.dp)) {
                                    MutateTextField(
                                        value = exportPassword,
                                        onValueChange = {
                                            exportPassword = it
                                            if (exportPasswordError) exportPasswordError = false
                                        },
                                        label = stringResource(R.string.backup_password_placeholder),
                                        showLabelAbove = true,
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
                                                        contentDescription = stringResource(
                                                            if (passwordVisible) R.string.action_hide_password else R.string.action_show_password
                                                        ),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal)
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