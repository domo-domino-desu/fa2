package me.domino.fa2.ui.app.navigation

import androidx.compose.runtime.compositionLocalOf
import ddd.ui.app.navigation.TabNavigationController

internal class FaTabNavigationController :
    TabNavigationController<TopLevelDestination, AppScreen>(TopLevelDestination.FEED)

internal val LocalFaTabNavigationController =
    compositionLocalOf<FaTabNavigationController> { error("FaTabNavigationController missing") }
