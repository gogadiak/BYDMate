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
import com.bydmate.app.ui.skin.SkinNeutralTheme

/** The home tab: the Graphite home, fed by the dashboard view model's period totals. */
@Composable
fun ForkHome() = GraphiteHomeTab()

@Composable
private fun GraphiteHomeTab(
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
    // Period totals reload on every resume.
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
    SkinNeutralTheme { GraphiteHome(data, music, NowPlayingSource) }
}

