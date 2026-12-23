package com.serhiizbarazkyi.mutate.ui

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Before
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteFormDraft
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.data.AddSiteDraftStore
import com.serhiizbarazkyi.mutate.ui.screens.SiteFormContent
import com.serhiizbarazkyi.mutate.ui.screens.WebPageListContent
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        composeRule.activityRule.scenario.onActivity { activity ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                activity.setShowWhenLocked(true)
                activity.setTurnScreenOn(true)
            } else {
                @Suppress("DEPRECATION")
                activity.window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    @After
    fun tearDown() {
        AddSiteDraftStore.clearDraft(context)
    }

    @Test
    fun webPageListContent_emptyStateDisplaysCtaAndTriggersNavigation() {
        var navigatedToAdd = false
        val emptyTitle = context.getString(R.string.no_sites)
        val addCta = context.getString(R.string.action_add_site_cta)

        composeRule.setContent {
            MutateTheme {
                WebPageListContent(
                    statusBarPadding = 0.dp,
                    bottomIslandPadding = 24.dp,
                    isSearching = false,
                    searchQuery = "",
                    selectedPageIds = emptySet(),
                    onToggleSelectPage = {},
                    onClearSelection = {},
                    onSearchQueryChange = {},
                    webPageList = emptyList(),
                    processedPages = emptyList(),
                    groupedPages = emptyMap(),
                    refreshingPages = emptyMap(),
                    onEditGroupRequested = {},
                    onRefreshPage = {},
                    onMarkAsRead = {},
                    onOpenDiff = {},
                    onOpenMenu = {},
                    onNavigateToAddSite = { navigatedToAdd = true }
                )
            }
        }

        composeRule.onNodeWithText(emptyTitle).assertIsDisplayed()
        composeRule.onNodeWithText(addCta).performClick()
        assertTrue(navigatedToAdd)
    }

    @Test
    fun webPageListContent_displaysSiteRowAndOpensDiffOnClick() {
        val samplePage = WebPage(
            id = 42L,
            name = "Demo Tracker",
            url = "https://example.com/deals",
            lastChecked = 0L
        )
        var openedPageId: Long? = null

        composeRule.setContent {
            MutateTheme {
                WebPageListContent(
                    statusBarPadding = 0.dp,
                    bottomIslandPadding = 24.dp,
                    isSearching = false,
                    searchQuery = "",
                    selectedPageIds = emptySet(),
                    onToggleSelectPage = {},
                    onClearSelection = {},
                    onSearchQueryChange = {},
                    webPageList = listOf(samplePage),
                    processedPages = listOf(samplePage),
                    groupedPages = mapOf("General" to listOf(samplePage)),
                    sitesExpandedGroups = setOf("General"),
                    refreshingPages = emptyMap(),
                    onEditGroupRequested = {},
                    onRefreshPage = {},
                    onMarkAsRead = {},
                    onOpenDiff = { openedPageId = it.id },
                    onOpenMenu = {}
                )
            }
        }

        composeRule.onNodeWithText("Demo Tracker").assertIsDisplayed().performClick()
        assertEquals(42L, openedPageId)
    }

    @Test
    fun siteFormContent_validatesUrlAndSubmitsValidDraft() {
        AddSiteDraftStore.clearDraft(context)
        var submittedDraft: SiteFormDraft? = null
        val saveLabel = context.getString(R.string.action_save)
        val invalidUrlError = context.getString(R.string.error_invalid_url_format)

        composeRule.setContent {
            val hostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val snackbarState = remember(hostState, scope) {
                MutateSnackbarState(hostState = hostState, scope = scope)
            }
            MutateTheme {
                CompositionLocalProvider(LocalMutateSnackbarState provides snackbarState) {
                    SiteFormContent(
                        targetPage = null,
                        titleText = context.getString(R.string.title_new_site),
                        confirmButtonText = saveLabel,
                        discardDialogTitle = context.getString(R.string.dialog_cancel_add_title),
                        discardDialogMessage = context.getString(R.string.dialog_cancel_add_msg),
                        statusBarPadding = 0.dp,
                        bottomPadding = 24.dp,
                        existingCategories = emptyList(),
                        expandedSections = setOf("site"),
                        onToggleSection = {},
                        onToggleAllSections = { _, _ -> },
                        onConfirm = { submittedDraft = it },
                        onCancel = {},
                        onRequestVisualPicker = { _, _ -> }
                    )
                }
            }
        }

        val textFields = composeRule.onAllNodes(hasSetTextAction())
        textFields[1].performTextInput("not a valid url")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(saveLabel).performScrollTo().performClick()

        composeRule.onNodeWithText(invalidUrlError).assertIsDisplayed()
        assertNull(submittedDraft)

        textFields[1].performTextReplacement("https://example.com/item")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(saveLabel).performScrollTo().performClick()

        composeRule.waitForIdle()
        assertEquals("https://example.com/item", submittedDraft?.url)
    }

    @Test
    fun siteFormContent_emptyUrlShowsRequiredErrorAndDoesNotSubmit() {
        AddSiteDraftStore.clearDraft(context)
        var submittedDraft: SiteFormDraft? = null
        val saveLabel = context.getString(R.string.action_save)
        val emptyUrlError = context.getString(R.string.error_enter_valid_url)

        composeRule.setContent {
            val hostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val snackbarState = remember(hostState, scope) {
                MutateSnackbarState(hostState = hostState, scope = scope)
            }
            MutateTheme {
                CompositionLocalProvider(LocalMutateSnackbarState provides snackbarState) {
                    SiteFormContent(
                        targetPage = null,
                        titleText = context.getString(R.string.title_new_site),
                        confirmButtonText = saveLabel,
                        discardDialogTitle = context.getString(R.string.dialog_cancel_add_title),
                        discardDialogMessage = context.getString(R.string.dialog_cancel_add_msg),
                        statusBarPadding = 0.dp,
                        bottomPadding = 24.dp,
                        existingCategories = emptyList(),
                        expandedSections = setOf("site"),
                        onToggleSection = {},
                        onToggleAllSections = { _, _ -> },
                        onConfirm = { submittedDraft = it },
                        onCancel = {},
                        onRequestVisualPicker = { _, _ -> }
                    )
                }
            }
        }

        // Fill only site name so the Save/Cancel action bar becomes visible while URL stays blank
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("My Site")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(saveLabel).performScrollTo().performClick()

        composeRule.onNodeWithText(emptyUrlError).assertIsDisplayed()
        assertNull(submittedDraft)
    }

    @Test
    fun siteFormContent_cancelWithUnsavedChangesShowsDiscardDialog() {
        AddSiteDraftStore.clearDraft(context)
        var cancelCalled = false
        val cancelLabel = context.getString(R.string.action_cancel)
        val stayLabel = context.getString(R.string.action_stay)
        val discardTitle = context.getString(R.string.dialog_cancel_add_title)

        composeRule.setContent {
            val hostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val snackbarState = remember(hostState, scope) {
                MutateSnackbarState(hostState = hostState, scope = scope)
            }
            MutateTheme {
                CompositionLocalProvider(LocalMutateSnackbarState provides snackbarState) {
                    SiteFormContent(
                        targetPage = null,
                        titleText = context.getString(R.string.title_new_site),
                        confirmButtonText = context.getString(R.string.action_save),
                        discardDialogTitle = discardTitle,
                        discardDialogMessage = context.getString(R.string.dialog_cancel_add_msg),
                        statusBarPadding = 0.dp,
                        bottomPadding = 24.dp,
                        existingCategories = emptyList(),
                        expandedSections = setOf("site"),
                        onToggleSection = {},
                        onToggleAllSections = { _, _ -> },
                        onConfirm = {},
                        onCancel = { cancelCalled = true },
                        onRequestVisualPicker = { _, _ -> }
                    )
                }
            }
        }

        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Draft Site")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(cancelLabel).performScrollTo().performClick()

        composeRule.onNodeWithText(discardTitle).assertIsDisplayed()
        assertFalse(cancelCalled)

        composeRule.onNodeWithText(stayLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(discardTitle).assertDoesNotExist()
        assertFalse(cancelCalled)

        composeRule.onNodeWithText(cancelLabel).performScrollTo().performClick()
        composeRule.onNode(
            hasText(cancelLabel) and hasAnyAncestor(isDialog())
        ).performClick()

        composeRule.waitForIdle()
        assertTrue(cancelCalled)
    }

    @Test
    fun siteFormContent_proxySheetValidatesHostAndPort() {
        AddSiteDraftStore.clearDraft(context)
        var submittedDraft: SiteFormDraft? = null
        val proxyLabel = context.getString(R.string.label_proxy_server)
        val proxyHint = context.getString(R.string.section_proxy_hint)
        val testConnectionLabel = context.getString(R.string.settings_test_connection)
        val proxyHostError = context.getString(R.string.error_proxy_host_required)
        val proxyPortError = context.getString(R.string.error_proxy_port_invalid)

        composeRule.setContent {
            val hostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val snackbarState = remember(hostState, scope) {
                MutateSnackbarState(hostState = hostState, scope = scope)
            }
            MutateTheme {
                CompositionLocalProvider(LocalMutateSnackbarState provides snackbarState) {
                    SiteFormContent(
                        targetPage = null,
                        titleText = context.getString(R.string.title_new_site),
                        confirmButtonText = context.getString(R.string.action_save),
                        discardDialogTitle = context.getString(R.string.dialog_cancel_add_title),
                        discardDialogMessage = context.getString(R.string.dialog_cancel_add_msg),
                        statusBarPadding = 0.dp,
                        bottomPadding = 24.dp,
                        existingCategories = emptyList(),
                        expandedSections = setOf("site", "advanced"),
                        onToggleSection = {},
                        onToggleAllSections = { _, _ -> },
                        onConfirm = { submittedDraft = it },
                        onCancel = {},
                        onRequestVisualPicker = { _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithText(proxyLabel).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(proxyHint).assertIsDisplayed()

        composeRule.onNodeWithText(testConnectionLabel).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(proxyHostError).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(proxyPortError).performScrollTo().assertIsDisplayed()
        assertNull(submittedDraft)
    }
}