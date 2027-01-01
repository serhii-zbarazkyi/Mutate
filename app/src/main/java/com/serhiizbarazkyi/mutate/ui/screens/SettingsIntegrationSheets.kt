package com.serhiizbarazkyi.mutate.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateUtilityActionButton
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.isHttpOrHttpsUrl

@Composable
internal fun TelegramConfigBottomSheetContent(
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
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MutateTextField(
                            value = tokenInput,
                            onValueChange = onTokenChange,
                            label = stringResource(R.string.settings_telegram_token),
                            showLabelAbove = true,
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
                            showLabelAbove = true,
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
                }

                Spacer(modifier = Modifier.height(14.dp))

                MutateUtilityActionButton(
                    text = stringResource(R.string.settings_test_connection),
                    icon = Icons.Outlined.NetworkCheck,
                    isLoading = isTesting,
                    fillMaxWidth = true,
                    height = 48.dp,
                    modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal),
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
internal fun WebhookConfigBottomSheetContent(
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
    val isValidUrl = isHttpOrHttpsUrl(trimmedUrl)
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
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MutateTextField(
                            value = urlInput,
                        onValueChange = onUrlChange,
                        label = stringResource(R.string.label_webhook_field),
                        showLabelAbove = true,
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
                            color = MutateStatusColors.warning(),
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
                }

                Spacer(modifier = Modifier.height(14.dp))

                MutateUtilityActionButton(
                    text = stringResource(R.string.settings_test_connection),
                    icon = Icons.Outlined.NetworkCheck,
                    isLoading = isTesting,
                    fillMaxWidth = true,
                    height = 48.dp,
                    modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal),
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