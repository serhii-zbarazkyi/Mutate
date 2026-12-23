package com.serhiizbarazkyi.mutate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.ui.navigation.AppScreen
import com.serhiizbarazkyi.mutate.ui.screens.OnboardingScreen
import com.serhiizbarazkyi.mutate.ui.screens.WebPageTrackerScreen
import com.serhiizbarazkyi.mutate.ui.theme.MutateTheme
import com.serhiizbarazkyi.mutate.util.BiometricAuthHelper
import com.serhiizbarazkyi.mutate.util.getDomain
import com.serhiizbarazkyi.mutate.widget.MutateGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class MainActivity : FragmentActivity() {
    private val preferencesRepository by lazy { UserPreferencesRepository(applicationContext) }
    private val webPageViewModel: WebPageViewModel by lazy {
        ViewModelProvider(this)[WebPageViewModel::class.java]
    }

    private var targetPageIdFromIntent by mutableStateOf<Long?>(null)
    private var sharedUrlFromIntent by mutableStateOf<String?>(null)
    private var sharedTitleFromIntent by mutableStateOf<String?>(null)
    private var openHomeFromIntent by mutableStateOf(false)

    private var loadedInitialPrefs by mutableStateOf<UserPreferences?>(null)
    private var isAuthCheckComplete by mutableStateOf(false)
    private var isPrefsLoaded by mutableStateOf(false)
    private var isAppUnlocked by mutableStateOf(globalAppUnlocked)
    private var showManualUnlockUi by mutableStateOf(false)
    private var isBiometricUnavailable by mutableStateOf(false)
    private var isScreenTurnedOff = false
    private var isPromptActive = false
    private var currentIsDarkTheme: Boolean = false
    private var startupScheduleJob: Job? = null
    private var lockSplashFallbackJob: Job? = null

    companion object {
        private const val AUTO_LOCK_TIMEOUT_MS = 120 * 1000L
        private val URL_REGEX = Regex("""https?://[^\s<>"']+""")
        // Global state tied to the application process, immune to Activity recreation
        @Volatile
        var globalAppUnlocked = false
        @Volatile
        var globalLastBackgroundTimestamp = 0L
        @Volatile
        var ignoreNextAutoLock = false
    }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                if (loadedInitialPrefs?.biometricLockEnabled == true) {
                    isScreenTurnedOff = true
                    globalAppUnlocked = false
                    isAppUnlocked = false
                    showManualUnlockUi = false
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.serhiizbarazkyi.mutate.util.LanguageHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val app = application as? MutateApplication
        val preloadedPrefs = app?.preloadedPreferences
        if (preloadedPrefs != null) {
            loadedInitialPrefs = preloadedPrefs
            isPrefsLoaded = true
            if (!preloadedPrefs.biometricLockEnabled || globalAppUnlocked) {
                isAppUnlocked = true
                globalAppUnlocked = true
                showManualUnlockUi = false
                isAuthCheckComplete = true
            } else {
                isAppUnlocked = false
            }
        }

        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            !isAuthCheckComplete || !isPrefsLoaded
        }
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            if (!isAppUnlocked) {
                lockSplashFallbackJob?.cancel()
                lockSplashFallbackJob = null
                splashScreenViewProvider.remove()
                applySystemBarIconContrast(currentIsDarkTheme)
                if (!isFinishing && !isDestroyed && !isAppUnlocked && !showManualUnlockUi) {
                    loadedInitialPrefs?.let { promptBiometricUnlock(it, canAuthenticateChecked = true) }
                }
            } else {
                splashScreenViewProvider.view.animate()
                    .alpha(0f)
                    .setDuration(160L)
                    .withEndAction {
                        splashScreenViewProvider.remove()
                        applySystemBarIconContrast(currentIsDarkTheme)
                    }
                    .start()
            }
        }

        val initialThemeMode = preloadedPrefs?.appThemeMode ?: 0
        val systemDarkOnCreate =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialIsDark = when (initialThemeMode) {
            1 -> false
            2, 3 -> true
            else -> systemDarkOnCreate
        }
        currentIsDarkTheme = initialIsDark
        applyEdgeToEdge(initialIsDark)
        super.onCreate(savedInstanceState)
        // Re-apply after super.onCreate so SplashScreen / XML theme cannot reset bar icon contrast
        applyEdgeToEdge(initialIsDark)

        // Apply FLAG_SECURE before setContent creates the window surface to avoid SurfaceFlinger flash
        if (preloadedPrefs?.let { it.biometricLockEnabled && it.screenProtectionEnabled } == true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        // Ensure ViewModel begins observing Room & DataStore immediately on Activity creation.
        webPageViewModel

        if (preloadedPrefs == null) {
            lifecycleScope.launch(Dispatchers.IO) {
                val prefs = app?.awaitPreloadedPreferences()
                    ?: preferencesRepository.userPreferencesFlow.first()
                withContext(Dispatchers.Main) {
                    if (prefs.biometricLockEnabled && prefs.screenProtectionEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                    loadedInitialPrefs = prefs
                    isPrefsLoaded = true
                    if (!prefs.biometricLockEnabled || globalAppUnlocked) {
                        isAppUnlocked = true
                        globalAppUnlocked = true
                        showManualUnlockUi = false
                        isAuthCheckComplete = true
                    }
                }
            }
        }

        if (savedInstanceState == null) {
            PageMonitorWorker.markUiColdStart()
            handleIncomingIntent(intent)
        }

        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // Reactively synchronize window FLAG_SECURE with user's biometric lock & screen protection preferences.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                preferencesRepository.userPreferencesFlow
                    .map { it.biometricLockEnabled && it.screenProtectionEnabled }
                    .distinctUntilChanged()
                    .collect { isSecureEnabled ->
                        val currentlySecure =
                            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
                        if (isSecureEnabled && !currentlySecure) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else if (!isSecureEnabled && currentlySecure) {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
            }
        }

        setContent {
            val userPrefsState by preferencesRepository.userPreferencesFlow.collectAsState(
                initial = loadedInitialPrefs
            )

            LaunchedEffect(userPrefsState) {
                if (userPrefsState != null) {
                    loadedInitialPrefs = userPrefsState
                    isPrefsLoaded = true
                }
            }

            val themeMode = userPrefsState?.appThemeMode ?: 0
            val systemIsDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                1 -> false
                2, 3 -> true
                else -> systemIsDark
            }

            val rootView = LocalView.current
            SideEffect {
                currentIsDarkTheme = isDarkTheme
                if (!rootView.isInEditMode) {
                    applySystemBarIconContrast(isDarkTheme)
                }
            }

            LaunchedEffect(isDarkTheme) {
                applyEdgeToEdge(isDarkTheme)
            }

            MutateTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val userPrefs = userPrefsState ?: loadedInitialPrefs ?: return@Surface
                    // Lock screen only ever shows if biometric protection is actively enabled in preferences
                    val isLocked = userPrefs.biometricLockEnabled && !isAppUnlocked
                    val focusManager = LocalFocusManager.current
                    val keyboardController = LocalSoftwareKeyboardController.current

                    LaunchedEffect(isLocked, userPrefs.onboardingCompleted) {
                        if (isLocked) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        } else if (userPrefs.onboardingCompleted) {
                            NotificationHelper.ensureChannelsCreated(this@MainActivity)
                        }
                    }

                    val unlockedStateHolder = rememberSaveableStateHolder()

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!isLocked) {
                            unlockedStateHolder.SaveableStateProvider("unlocked_main_content") {
                                if (!userPrefs.onboardingCompleted) {
                                    OnboardingScreen(
                                        onComplete = {
                                            loadedInitialPrefs = (loadedInitialPrefs ?: userPrefs).copy(onboardingCompleted = true)
                                            lifecycleScope.launch {
                                                preferencesRepository.setOnboardingCompleted(true)
                                            }
                                        }
                                    )
                                } else {
                                    WebPageTrackerScreen(
                                        viewModel = webPageViewModel,
                                        isContentUnlocked = true,
                                        initialTargetPageId = targetPageIdFromIntent,
                                        initialSharedUrl = sharedUrlFromIntent,
                                        initialSharedTitle = sharedTitleFromIntent,
                                        initialOpenHome = openHomeFromIntent,
                                        initialScreen = AppScreen.SiteList,
                                        initialUserPreferences = userPrefs,
                                        onConsumedIntentNavigation = {
                                            targetPageIdFromIntent = null
                                            sharedUrlFromIntent = null
                                            sharedTitleFromIntent = null
                                            openHomeFromIntent = false
                                            intent?.let { currentIntent ->
                                                if (currentIntent.action == Intent.ACTION_SEND) {
                                                    currentIntent.action = Intent.ACTION_MAIN
                                                }
                                                currentIntent.removeExtra(Intent.EXTRA_TEXT)
                                                currentIntent.removeExtra(Intent.EXTRA_SUBJECT)
                                                currentIntent.removeExtra(NotificationHelper.EXTRA_PAGE_ID)
                                                currentIntent.removeExtra(MutateGlanceWidget.EXTRA_WIDGET_OPEN_SITES)
                                                currentIntent.data = null
                                                currentIntent.clipData = null
                                            }
                                        },
                                        onThemeChanged = { newMode ->
                                            lifecycleScope.launch {
                                                preferencesRepository.setAppThemeMode(newMode)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isLocked,
                            enter = EnterTransition.None,
                            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                        ) {
                            LockOverlayScreen(
                                showManualUnlockUi = showManualUnlockUi,
                                isBiometricUnavailable = isBiometricUnavailable,
                                onUnlockClick = { promptBiometricUnlock(userPrefs) },
                                onOpenSecuritySettings = {
                                    runCatching {
                                        startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        startupScheduleJob?.cancel()
        startupScheduleJob = lifecycleScope.launch(Dispatchers.IO) {
            // Let the first frames, biometrics, and favicons settle before touching WorkManager
            delay(4.seconds)
            PageMonitorWorker.schedulePeriodicMonitoring(applicationContext)
            PageMonitorWorker.scheduleCatchUpIfDue(applicationContext)
        }
    }

    override fun onStop() {
        super.onStop()
        startupScheduleJob?.cancel()
        startupScheduleJob = null
        lockSplashFallbackJob?.cancel()
        lockSplashFallbackJob = null
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: Exception) {}
    }

    override fun onPause() {
        super.onPause()
        if (!isPromptActive && !isChangingConfigurations) {
            globalLastBackgroundTimestamp = System.currentTimeMillis()
        }
    }

    override fun onResume() {
        super.onResume()

        val skipTimeoutForInternalPicker = ignoreNextAutoLock
        ignoreNextAutoLock = false

        val now = System.currentTimeMillis()
        val timeInBg = now - globalLastBackgroundTimestamp
        val isTimedOut = !skipTimeoutForInternalPicker &&
                globalLastBackgroundTimestamp > 0L &&
                timeInBg > AUTO_LOCK_TIMEOUT_MS

        if ((isTimedOut || isScreenTurnedOff) && loadedInitialPrefs?.biometricLockEnabled != false) {
            globalAppUnlocked = false
            isAppUnlocked = false
            showManualUnlockUi = false
        }
        isScreenTurnedOff = false
        globalLastBackgroundTimestamp = 0L

        if (isPromptActive) {
            return
        }

        if (isAuthCheckComplete && globalAppUnlocked) {
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = if (!isAuthCheckComplete && loadedInitialPrefs != null) {
                loadedInitialPrefs!!
            } else {
                preferencesRepository.userPreferencesFlow.first()
            }
            val needsLock = prefs.biometricLockEnabled
            val canAuth = !needsLock || BiometricAuthHelper.canAuthenticate(this@MainActivity)

            withContext(Dispatchers.Main) {
                loadedInitialPrefs = prefs
                isPrefsLoaded = true
                val wasAuthPending = !isAuthCheckComplete
                if (needsLock && !globalAppUnlocked) {
                    isAppUnlocked = false
                    isAuthCheckComplete = true
                    isBiometricUnavailable = !canAuth
                    if (!canAuth) {
                        showManualUnlockUi = true
                    } else if (wasAuthPending) {
                        // Safety fallback in case the OEM SplashScreen exit listener is skipped.
                        lockSplashFallbackJob?.cancel()
                        lockSplashFallbackJob = lifecycleScope.launch {
                            delay(220.milliseconds)
                            if (!isFinishing && !isDestroyed && !isAppUnlocked && !showManualUnlockUi) {
                                promptBiometricUnlock(prefs, canAuthenticateChecked = true)
                            }
                        }
                    } else {
                        promptBiometricUnlock(prefs, canAuthenticateChecked = true)
                    }
                } else {
                    isAppUnlocked = true
                    globalAppUnlocked = true
                    isBiometricUnavailable = false
                    showManualUnlockUi = false
                    isAuthCheckComplete = true
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarIconContrast(currentIsDarkTheme)
        }
    }

    private fun applyEdgeToEdge(isDarkTheme: Boolean) {
        currentIsDarkTheme = isDarkTheme
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
        applySystemBarIconContrast(isDarkTheme)
    }

    private fun applySystemBarIconContrast(isDarkTheme: Boolean) {
        val decorView = window?.decorView ?: return
        val controller = WindowCompat.getInsetsController(window, decorView)
        controller.isAppearanceLightStatusBars = !isDarkTheme
        controller.isAppearanceLightNavigationBars = !isDarkTheme
    }

    private fun promptBiometricUnlock(
        preloadedPrefs: UserPreferences? = null,
        canAuthenticateChecked: Boolean = false
    ) {
        if (isPromptActive || globalAppUnlocked) return

        val cachedPrefs = preloadedPrefs ?: loadedInitialPrefs
        if (cachedPrefs != null && canAuthenticateChecked) {
            if (!cachedPrefs.biometricLockEnabled) {
                isAppUnlocked = true
                globalAppUnlocked = true
                isScreenTurnedOff = false
                isBiometricUnavailable = false
                showManualUnlockUi = false
            } else {
                launchBiometricPrompt()
            }
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = cachedPrefs ?: preferencesRepository.userPreferencesFlow.first()
            val lockEnabled = prefs.biometricLockEnabled
            val canAuth = !lockEnabled || BiometricAuthHelper.canAuthenticate(this@MainActivity)
            withContext(Dispatchers.Main) {
                loadedInitialPrefs = prefs
                isPrefsLoaded = true
                if (!lockEnabled) {
                    isAppUnlocked = true
                    globalAppUnlocked = true
                    isScreenTurnedOff = false
                    isBiometricUnavailable = false
                    showManualUnlockUi = false
                } else if (!canAuth) {
                    isAppUnlocked = false
                    isBiometricUnavailable = true
                    showManualUnlockUi = true
                } else {
                    isBiometricUnavailable = false
                    launchBiometricPrompt()
                }
            }
        }
    }

    private fun launchBiometricPrompt() {
        if (isPromptActive || globalAppUnlocked) return
        isPromptActive = true
        showManualUnlockUi = false
        BiometricAuthHelper.authenticate(
            activity = this,
            title = getString(R.string.lock_sign_in),
            subtitle = "",
            onSuccess = {
                isAppUnlocked = true
                globalAppUnlocked = true
                globalLastBackgroundTimestamp = 0L
                isScreenTurnedOff = false
                isPromptActive = false
                showManualUnlockUi = false
            },
            onError = {
                isPromptActive = false
                showManualUnlockUi = true
            }
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        MutateGlanceWidget.ensureWallpaperListener(applicationContext)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return

        if (intent.action == Intent.ACTION_SEND) {
            val extraText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                ?: intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.clipData?.getItemAt(0)?.text?.toString()
                ?: intent.dataString

            val extraSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                ?: intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()

            if (!extraText.isNullOrBlank()) {
                val rawMatch = URL_REGEX.find(extraText)?.value
                    ?: if (extraText.trimStart().startsWith("http", ignoreCase = true)) extraText.trim() else null
                val matchedUrl = rawMatch?.trimEnd('.', ',', ';', ':', '!', '?')

                if (matchedUrl != null) {
                    sharedUrlFromIntent = matchedUrl
                    val textWithoutUrl = extraText.replace(matchedUrl, "").trim()
                    sharedTitleFromIntent = when {
                        !extraSubject.isNullOrBlank() -> extraSubject.trim()
                        textWithoutUrl.isNotBlank() -> textWithoutUrl.lines().firstOrNull()?.trim() ?: textWithoutUrl
                        else -> getDomain(matchedUrl)
                    }
                    return
                }
            }
        }

        val pageId = if (intent.hasExtra(NotificationHelper.EXTRA_PAGE_ID)) {
            intent.getLongExtra(NotificationHelper.EXTRA_PAGE_ID, -1L).takeIf { it != -1L }
        } else null

        if (pageId != null) {
            targetPageIdFromIntent = pageId
            return
        }

        if (intent.getBooleanExtra(MutateGlanceWidget.EXTRA_WIDGET_OPEN_SITES, false)) {
            openHomeFromIntent = true
        }
    }
}

@Composable
private fun LockOverlayScreen(
    showManualUnlockUi: Boolean,
    isBiometricUnavailable: Boolean,
    onUnlockClick: () -> Unit,
    onOpenSecuritySettings: () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Absorb stray taps and drags on a sibling layer behind the UI.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        }
                    }
            )

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                val isUltraCompactHeight = maxHeight < 340.dp
                val logoSize = if (maxHeight < 480.dp) 68.dp else 94.dp

                if (isUltraCompactHeight) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MutateLockBrandMark(
                            modifier = Modifier.size(56.dp)
                        )
                        AnimatedVisibility(
                            visible = showManualUnlockUi,
                            enter = fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                                    scaleIn(
                                        initialScale = 0.92f,
                                        animationSpec = motionScheme.defaultSpatialSpec()
                                    ),
                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                    scaleOut(
                                        targetScale = 0.92f,
                                        animationSpec = motionScheme.fastEffectsSpec()
                                    )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(20.dp))
                                UnlockPillButton(onClick = onUnlockClick)
                            }
                        }
                    }
                } else {
                    MutateLockBrandMark(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(logoSize)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = (maxHeight / 2) + (logoSize / 2) + 28.dp
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedVisibility(
                            visible = showManualUnlockUi,
                            enter = fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                                    scaleIn(
                                        initialScale = 0.92f,
                                        animationSpec = motionScheme.defaultSpatialSpec()
                                    ),
                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                    scaleOut(
                                        targetScale = 0.92f,
                                        animationSpec = motionScheme.fastEffectsSpec()
                                    )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (isBiometricUnavailable) {
                                    Text(
                                        text = stringResource(R.string.lock_biometric_unavailable),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                    OutlinedButton(
                                        onClick = onOpenSecuritySettings,
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lock_open_security_settings),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                UnlockPillButton(onClick = onUnlockClick)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockPillButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        modifier = Modifier.height(44.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Fingerprint,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.action_unlock),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MutateLockBrandMark(modifier: Modifier = Modifier) {
    val blue = Color(0xFF1A73E8)
    val red = Color(0xFFE53935)
    val yellow = Color(0xFFFBC02D)

    Canvas(modifier = modifier) {
        // Exact geometric proportions of splash_icon.xml without outer splash padding
        val strokeWidth = size.width * (26f / 94f)
        val spacing = size.width * (34f / 94f)
        val cx = size.width / 2f
        val topY = strokeWidth / 2f
        val bottomY = size.height - strokeWidth / 2f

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