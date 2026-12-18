package com.serhiizbarazkyi.mutate

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.serhiizbarazkyi.mutate.ui.components.VisualSelectorPickerDialog
import com.serhiizbarazkyi.mutate.ui.theme.MutateTheme
import com.serhiizbarazkyi.mutate.util.LanguageHelper
import com.serhiizbarazkyi.mutate.util.VisualPickerRequest
import com.serhiizbarazkyi.mutate.util.VisualPickerRequestStore

class VisualSelectorActivity : ComponentActivity() {

    private var biometricEnabled: Boolean = false
    private var backgroundedTimestamp: Long = 0L
    private var requestToken: String? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val themeMode = intent.getIntExtra(EXTRA_THEME_MODE, 0)
        val systemIsDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val isDarkTheme = when (themeMode) {
            1 -> false
            2, 3 -> true
            else -> systemIsDark
        }

        // Apply Activity XML theme before super.onCreate so WebView sees the exact isLightTheme attribute
        setTheme(if (isDarkTheme) R.style.Theme_Mutate_WebView_Dark else R.style.Theme_Mutate_WebView_Light)

        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDarkTheme
            isAppearanceLightNavigationBars = !isDarkTheme
        }

        biometricEnabled = intent.getBooleanExtra(EXTRA_BIOMETRIC_ENABLED, false)
        val screenProtectionEnabled = intent.getBooleanExtra(EXTRA_SCREEN_PROTECTION_ENABLED, true)
        if (biometricEnabled && screenProtectionEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        requestToken = intent.getStringExtra(EXTRA_REQUEST_TOKEN)
        val request = VisualPickerRequestStore.get(requestToken)

        if (request == null || request.url.isBlank()) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        setContent {
            MutateTheme(themeMode = themeMode) {
                VisualSelectorPickerDialog(
                    request = request,
                    onDismiss = {
                        MainActivity.ignoreNextAutoLock = true
                        setResult(RESULT_CANCELED)
                        finish()
                    },
                    onSelectorSelected = { selector ->
                        MainActivity.ignoreNextAutoLock = true
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(EXTRA_SELECTED_SELECTOR, selector)
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            VisualPickerRequestStore.remove(requestToken)
        }
        super.onDestroy()
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing && !isChangingConfigurations) {
            backgroundedTimestamp = System.currentTimeMillis()
            MainActivity.globalLastBackgroundTimestamp = backgroundedTimestamp
            MainActivity.ignoreNextAutoLock = false
        }
    }

    override fun onResume() {
        super.onResume()
        if (biometricEnabled) {
            val elapsed = if (backgroundedTimestamp > 0L) {
                System.currentTimeMillis() - backgroundedTimestamp
            } else {
                0L
            }
            if (!MainActivity.globalAppUnlocked || elapsed > AUTO_LOCK_TIMEOUT_MS) {
                MainActivity.ignoreNextAutoLock = false
                MainActivity.globalAppUnlocked = false
                setResult(RESULT_CANCELED)
                finish()
                return
            }
        }
        backgroundedTimestamp = 0L
    }

    companion object {
        private const val AUTO_LOCK_TIMEOUT_MS = 120 * 1000L
        private const val EXTRA_REQUEST_TOKEN = "extra_picker_request_token"
        private const val EXTRA_THEME_MODE = "extra_picker_theme_mode"
        private const val EXTRA_BIOMETRIC_ENABLED = "extra_picker_biometric_enabled"
        private const val EXTRA_SCREEN_PROTECTION_ENABLED = "extra_picker_screen_protection"
        const val EXTRA_SELECTED_SELECTOR = "extra_picker_selected_selector"

        fun createIntent(
            context: Context,
            request: VisualPickerRequest,
            themeMode: Int,
            biometricEnabled: Boolean,
            screenProtectionEnabled: Boolean
        ): Intent {
            val token = VisualPickerRequestStore.put(request)
            return Intent(context, VisualSelectorActivity::class.java).apply {
                putExtra(EXTRA_REQUEST_TOKEN, token)
                putExtra(EXTRA_THEME_MODE, themeMode)
                putExtra(EXTRA_BIOMETRIC_ENABLED, biometricEnabled)
                putExtra(EXTRA_SCREEN_PROTECTION_ENABLED, screenProtectionEnabled)
            }
        }
    }
}