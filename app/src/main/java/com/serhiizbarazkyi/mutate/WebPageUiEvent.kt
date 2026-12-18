package com.serhiizbarazkyi.mutate

import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone

/**
 * Interactive action attached to a one-shot [WebPageUiEvent].
 */
sealed interface WebPageUiAction {
    data class UndoToggleActive(val pageId: Long, val previousActive: Boolean) : WebPageUiAction
}

/**
 * One-shot UI events from [WebPageViewModel].
 *
 * The ViewModel knows nothing about Android UI (Toast/Snackbar/Context) —
 * it only reports *what happened*; the Compose layer that collects
 * [WebPageViewModel.uiEvents] decides how to show it.
 *
 * [Info] / [Error] are split on purpose: errors stay longer and display error styling.
 */
sealed class WebPageUiEvent(
    open val message: String,
    open val title: String? = null,
    open val tone: MutateSnackbarTone = MutateSnackbarTone.NEUTRAL,
    open val action: WebPageUiAction? = null
) {
    data class Info(
        override val message: String,
        override val title: String? = null,
        override val tone: MutateSnackbarTone = MutateSnackbarTone.NEUTRAL,
        override val action: WebPageUiAction? = null
    ) : WebPageUiEvent(message, title, tone, action)

    data class Error(
        override val message: String,
        override val title: String? = null,
        override val tone: MutateSnackbarTone = MutateSnackbarTone.ERROR,
        override val action: WebPageUiAction? = null
    ) : WebPageUiEvent(message, title, tone, action)
}