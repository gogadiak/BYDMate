package com.bydmate.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bydmate.app.R
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import com.bydmate.app.ui.automation.AutomationScreen
import com.bydmate.app.ui.dashboard.DashboardViewModel
import com.bydmate.app.ui.design.GR_BUTTON_H
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrButton
import com.bydmate.app.ui.design.GrWindow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.QUESTION_W
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.AppTabsModel
import com.bydmate.app.ui.home.ForkHome
import com.bydmate.app.ui.home.LocalAppTabs
import com.bydmate.app.ui.home.Screen
import com.bydmate.app.ui.home.graphite.GraphiteFrame
import com.bydmate.app.ui.home.graphite.GraphiteViewModel
import com.bydmate.app.ui.home.graphite.LiveTopBar
import com.bydmate.app.ui.home.rememberHomeData
import com.bydmate.app.ui.settings.SettingsScreen
import com.bydmate.app.ui.welcome.WelcomeScreen
import com.bydmate.app.util.AutostartScreen

@Composable
fun AppNavigation(
    settingsRepository: SettingsRepository,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        startDestination = if (settingsRepository.isSetupCompleted()) Screen.Dashboard.route else WELCOME
    }

    if (startDestination == null) return // Loading

    val autoCheckContext = LocalContext.current
    val currentAppVersion = remember {
        runCatching {
            autoCheckContext.packageManager.getPackageInfo(autoCheckContext.packageName, 0).versionName ?: "?"
        }.getOrDefault("?")
    }

    // Post-install reminder: первый запуск новой версии → напомнить про Disable background Apps.
    var showPostInstallReminder by remember {
        mutableStateOf(LastSeenVersion.get(autoCheckContext) != currentAppVersion)
    }
    if (showPostInstallReminder) {
        PostInstallReminderDialog(
            version = currentAppVersion,
            onDismiss = {
                LastSeenVersion.set(autoCheckContext, currentAppVersion)
                showPostInstallReminder = false
            }
        )
    }

    val selectedRoute = Screen.entries.firstOrNull { screen ->
        currentDestination?.hierarchy?.any { it.route == screen.route } == true
    }?.route
    val tabs = AppTabsModel(selectedRoute) { route ->
        if (route == selectedRoute) return@AppTabsModel
        Trace.event(TraceArea.USER, "tab", "to" to route)
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val dashboard: DashboardViewModel = hiltViewModel()
    val home: GraphiteViewModel = hiltViewModel()
    val data = rememberHomeData(dashboard)
    CompositionLocalProvider(LocalAppTabs provides tabs) {
        Box(Modifier.fillMaxSize().background(LocalGr.current.bg).windowInsetsPadding(WindowInsets.systemBars)) {
            GraphiteFrame(bar = { if ((currentDestination?.route ?: startDestination) != WELCOME) LiveTopBar(data, home) }) {
                NavHost(navController, startDestination!!, Modifier.fillMaxSize()) {
                    composable(WELCOME) {
                        WelcomeScreen(onComplete = { navController.navigate(Screen.Dashboard.route) { popUpTo(WELCOME) { inclusive = true } } })
                    }
                    composable(Screen.Dashboard.route) { ForkHome(data, dashboard, home) }
                    composable(Screen.Automation.route) { AutomationScreen() }
                    composable(Screen.Settings.route) { SettingsScreen() }
                }
            }
        }
    }
}

private const val WELCOME = "welcome"

@Composable
private fun PostInstallReminderDialog(version: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    GrWindow(R.drawable.gr_ic_power, stringResource(R.string.nav_autostart_dialog_title, version), onDismiss, QUESTION_W) {
        GrBody(stringResource(R.string.nav_autostart_dialog_body))
        GrButton(
            Icons.Outlined.PowerSettingsNew, stringResource(R.string.nav_autostart_dialog_button),
            {
                AutostartScreen.open(context)
                onDismiss()
            },
            Modifier.padding(top = px(24)).fillMaxWidth().height(px(GR_BUTTON_H)), on = true,
        )
    }
}
