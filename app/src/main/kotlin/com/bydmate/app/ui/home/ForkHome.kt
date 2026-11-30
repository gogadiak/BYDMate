package com.bydmate.app.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.dashboard.DashboardViewModel
import com.bydmate.app.ui.home.graphite.GraphiteHome
import com.bydmate.app.ui.navigation.Screen
import com.bydmate.app.ui.skin.SkinNeutralTheme

/** True on the Dashboard tab while a home that draws the tabs itself is on (AppNavigation hook). */
fun hidesBottomBar(route: String?): Boolean =
    route == Screen.Dashboard.route && drawsOwnTabs(HomeStyleState.current)

/**
 * The retro stands draw the tabs into their own deck. The standard home and the Graphite home keep
 * the app's bottom bar, so the bar stays put on every tab (owner, 2026-11-20).
 */
internal fun drawsOwnTabs(style: HomeStyle): Boolean = style != HomeStyle.STANDARD && style != HomeStyle.GRAPHITE

/**
 * The Dashboard tab: the author's screen, or one of the fork's retro home screens.
 * The hooks in the author's code are this call and [hidesBottomBar], both in AppNavigation.
 * [onOpenTab] switches tabs exactly as the bottom bar does.
 */
@Suppress("UNUSED_PARAMETER", "UnusedParameter") // kept: AppNavigation calls it with the tab switcher
@Composable
fun ForkHome(onOpenTab: (String) -> Unit, standard: @Composable () -> Unit) {
    when (val style = HomeStyleState.current) {
        HomeStyle.STANDARD -> standard()
        // Pro (Graphite) keeps the app's bottom bar; [onOpenTab] stays for the hook's signature.
        else -> RetroHome(style)
    }
}

@Composable
private fun RetroHome(
    style: HomeStyle,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    // One flow builds HomeData off Main: the inputs are combined, sampled once a second, built and
    // compared there; the home recomposes only when a value on screen changed. The first value is
    // built from the current snapshot, so the home never opens blank.
    val dataFlow = remember(viewModel) {
        homeDataFlow(
            viewModel.uiState, TrackingService.lastData,
            com.bydmate.app.fork.DriveModeSupport.supported, DayMileage.todayKm,
        )
    }
    val initial = remember(viewModel) {
        HomeData.from(
            viewModel.uiState.value, TrackingService.lastData.value,
            com.bydmate.app.fork.DriveModeSupport.supported.value, DayMileage.todayKm.value,
        )
    }
    val data by dataFlow.collectAsStateWithLifecycle(initialValue = initial)
    // Same as the author's screen: period totals and the insight reload on every resume.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.refresh() }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The media poll runs only while the app is STARTED (not behind the navigator); resumes at once on return.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> NowPlayingSource.start(context, scope)
                Lifecycle.Event.ON_STOP -> NowPlayingSource.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            NowPlayingSource.stopPolling()
        }
    }
    // A State, not a value: only the readers below recompose when the music changes.
    val music = NowPlayingSource.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { com.bydmate.app.fork.DriveModeSupport.ensureProbed(context) }
    when (style) {
        HomeStyle.GRAPHITE -> SkinNeutralTheme { GraphiteHome(data, music, NowPlayingSource) }
        HomeStyle.STANDARD -> Unit
    }
}

