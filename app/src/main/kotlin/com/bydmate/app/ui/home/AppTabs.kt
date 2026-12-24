package com.bydmate.app.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.bydmate.app.R

/** The pages, in the order of the top bar. */
enum class Screen(val route: String, val labelRes: Int, val icon: ImageVector) {
    Dashboard("dashboard", R.string.nav_tab_dashboard, Icons.Outlined.Home),
    Automation("automation", R.string.nav_tab_automation, Icons.Outlined.Bolt),
    Settings("settings", R.string.nav_tab_settings, Icons.Outlined.Settings)
}

/** Which tab is open and how to switch. */
class AppTabsModel(val selectedRoute: String?, val onSelect: (String) -> Unit)

/** The tab switch, drawn in the top bar. */
val LocalAppTabs = staticCompositionLocalOf { AppTabsModel(null) {} }
