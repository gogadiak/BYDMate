package com.bydmate.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.bydmate.app.ui.skin.RoundedCornerShape // fork: skin
import com.bydmate.app.ui.skin.Button // fork: skin
import androidx.compose.material3.ButtonDefaults
import com.bydmate.app.ui.skin.Card // fork: skin
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import com.bydmate.app.ui.skin.Text // fork: skin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalContext
import com.bydmate.app.data.repository.SettingsRepository
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import com.bydmate.app.ui.automation.AutomationScreen
import com.bydmate.app.ui.settings.SettingsScreen
import com.bydmate.app.ui.theme.*
import com.bydmate.app.ui.welcome.WelcomeScreen

enum class Screen(val route: String, val labelRes: Int, val icon: ImageVector) {
    Dashboard("dashboard", R.string.nav_tab_dashboard, Icons.Outlined.Home),
    Automation("automation", R.string.nav_tab_automation, Icons.Outlined.Bolt),
    Settings("settings", R.string.nav_tab_settings, Icons.Outlined.Settings)
}

/** Which tab is open and how to switch; each screen draws the switch in its own top bar. */
class AppTabsModel(val selectedRoute: String?, val onSelect: (String) -> Unit)

/**
 * The tab switch, drawn by each screen in its own top bar: the home left of its Ready lamp,
 * Automation and Settings at the right of their header. There is no bottom bar.
 */
val LocalAppTabs = staticCompositionLocalOf { AppTabsModel(null) {} }

@Composable
fun AppNavigation(
    settingsRepository: SettingsRepository,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        startDestination = if (settingsRepository.isSetupCompleted()) "dashboard" else "welcome"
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
        Trace.event(TraceArea.USER, "tab", "to" to route)
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalAppTabs provides tabs) {
        Box(modifier = Modifier.fillMaxSize().background(NavyDark)) {
            NavHost(
                navController = navController,
                startDestination = startDestination!!,
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars),
            ) {
                composable("welcome") {
                    WelcomeScreen(
                        onComplete = {
                            navController.navigate("dashboard") {
                                popUpTo("welcome") { inclusive = true }
                            }
                        }
                    )
                }
                composable(Screen.Dashboard.route) { com.bydmate.app.ui.home.ForkHome() }
                composable(Screen.Automation.route) { AutomationScreen() }
                composable(Screen.Settings.route) { SettingsScreen() }
            }
        }
    }
}

/** Home · Automation · Settings as one pill; the open tab is lit. Automation and Settings draw it. */
@Composable
fun AppTabs() {
    val model = LocalAppTabs.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(CardSurface)
            .border(1.dp, CardBorder, RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Screen.entries.forEach { screen ->
            val on = screen.route == model.selectedRoute
            val color = if (on) AccentGreen else TextMuted
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) NavIndicator else Color.Transparent)
                    .clickable { if (!on) model.onSelect(screen.route) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = screen.icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(screen.labelRes),
                    color = color,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PostInstallReminderDialog(version: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ScaledDialogContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .clickable { /* absorb */ }
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(stringResource(R.string.nav_autostart_dialog_title, version), color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.nav_autostart_dialog_body),
                            color = TextSecondary, fontSize = 14.sp
                        )
                        Button(
                            onClick = {
                                com.bydmate.app.util.AutostartScreen.open(context)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                        ) {
                            Text(stringResource(R.string.nav_autostart_dialog_button), color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
