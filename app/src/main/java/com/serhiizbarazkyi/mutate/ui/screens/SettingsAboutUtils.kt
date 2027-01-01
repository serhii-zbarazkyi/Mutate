package com.serhiizbarazkyi.mutate.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import java.util.Locale

internal object AppConfig {
    const val SUPPORT_EMAIL = "mutate.app.support@gmail.com"
    const val TELEGRAM_BOT_URL = "https://t.me/mutate_app_support_bot"
    const val TELEGRAM_BOT_HANDLE = "@mutate_app_support_bot"
    const val PRIVACY_POLICY_URL = "https://github.com/serhii-zbarazkyi/Mutate/blob/main/PRIVACY.md"
    const val GITHUB_RELEASES_URL = "https://github.com/serhii-zbarazkyi/Mutate/releases"
}

internal enum class EmailFeedbackType {
    BUG_REPORT,
    GENERAL_FEEDBACK
}

internal fun sendFeedbackEmail(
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

@Composable
internal fun AboutInfoCard(
    icon: ImageVector,
    title: String,
    description: String,
    shape: Shape = MutateShapes.large
) {
    Surface(
        shape = shape,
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