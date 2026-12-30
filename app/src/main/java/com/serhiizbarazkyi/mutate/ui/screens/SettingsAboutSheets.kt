package com.serhiizbarazkyi.mutate.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.BuildConfig
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.ChangelogLoader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChangelogBottomSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val currentLocale = LocalLocale.current.platformLocale
    val changelogEntries = remember(context, currentLocale) {
        ChangelogLoader.loadChangelogs(context)
    }
    val appVersionName = remember {
        val raw = BuildConfig.VERSION_NAME
        if (raw.startsWith("v")) raw else "v$raw"
    }
    val sheetScrollState = rememberScrollState()
    val bottomFadeLength = rememberAboutSheetBottomFade(sheetScrollState)
    val navBarPadding = rememberStableNavBarBottomPadding()

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                MutateSheetHeader(
                    title = stringResource(R.string.about_version),
                    subtitle = appVersionName,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(bottom = navBarPadding)
                    .bottomFadingEdge(
                        bottomFadeLength = bottomFadeLength,
                        backgroundColor = MaterialTheme.colorScheme.background
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(sheetScrollState)
                        .padding(horizontal = 20.dp)
                ) {
                    if (changelogEntries.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap)
                        ) {
                            changelogEntries.forEachIndexed { index, entry ->
                                Surface(
                                    shape = mutateSegmentedCardShape(index, changelogEntries.size),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = entry.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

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
                                    onDismiss()
                                    try {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            AppConfig.GITHUB_RELEASES_URL.toUri()
                                        ).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        snackbarState?.showMessage(
                                            couldNotOpenLinkMsg,
                                            tone = MutateSnackbarTone.ERROR
                                        )
                                    }
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GitHub Releases",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.about_version_desc),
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

                    Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthorManifestBottomSheet(onDismiss: () -> Unit) {
    val sheetScrollState = rememberScrollState()
    val bottomFadeLength = rememberAboutSheetBottomFade(sheetScrollState)
    val navBarPadding = rememberStableNavBarBottomPadding()

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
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

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(bottom = navBarPadding)
                    .bottomFadingEdge(
                        bottomFadeLength = bottomFadeLength,
                        backgroundColor = MaterialTheme.colorScheme.background
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HowItWorksBottomSheet(onDismiss: () -> Unit) {
    val sheetScrollState = rememberScrollState()
    val bottomFadeLength = rememberAboutSheetBottomFade(sheetScrollState)
    val navBarPadding = rememberStableNavBarBottomPadding()

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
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

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(bottom = navBarPadding)
                    .bottomFadingEdge(
                        bottomFadeLength = bottomFadeLength,
                        backgroundColor = MaterialTheme.colorScheme.background
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactDevBottomSheet(
    isIgnoringBatteryOptimizations: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)

    val navBarPadding = rememberStableNavBarBottomPadding()

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBarPadding + 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                MutateSheetHeader(
                    title = stringResource(R.string.about_contact_dev),
                    subtitle = stringResource(R.string.about_contact_sheet_hint),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                                onDismiss()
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
                                onDismiss()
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

@Composable
private fun rememberAboutSheetBottomFade(scrollState: ScrollState): Dp {
    val showBottomFade by remember(scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 48.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "aboutSheetBottomFadeLength"
    )
    return bottomFadeLength
}