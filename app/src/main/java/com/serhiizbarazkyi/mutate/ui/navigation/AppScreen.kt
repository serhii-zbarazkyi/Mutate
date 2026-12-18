package com.serhiizbarazkyi.mutate.ui.navigation

sealed interface AppScreen {
    data object SiteList : AppScreen
    data object Search : AppScreen
    data object AddSite : AppScreen
    data object Settings : AppScreen
}