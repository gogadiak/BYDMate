package com.bydmate.app.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bydmate.app.fork.DriveModeSupport
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.dashboard.DashboardViewModel
import com.bydmate.app.ui.home.graphite.GraphiteHome
import com.bydmate.app.ui.home.graphite.GraphiteViewModel

/**
 * What the car shows now, for the top bar of every tab and for the home. One flow builds HomeData off Main: the
 * inputs are combined, sampled once a second, built and compared there, so a reader recomposes only when a value on
 * screen changed. The first value is built from the current snapshot: nothing opens blank.
 */
@Composable
internal fun rememberHomeData(viewModel: DashboardViewModel): State<HomeData> {
    val context = LocalContext.current
    LaunchedEffect(Unit) { DriveModeSupport.ensureProbed(context) }
    val flow = remember(viewModel) { homeDataFlow(viewModel.uiState, TrackingService.lastData, DriveModeSupport.supported, DayMileage.todayKm) }
    val initial = remember(viewModel) {
        HomeData.from(viewModel.uiState.value, TrackingService.lastData.value, DriveModeSupport.supported.value, DayMileage.todayKm.value)
    }
    return flow.collectAsStateWithLifecycle(initialValue = initial)
}

/** The home tab: the Graphite home, its period totals and the player. */
@Composable
internal fun ForkHome(data: State<HomeData>, viewModel: DashboardViewModel, home: GraphiteViewModel) {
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
    // A State, not a value: only the media card recomposes when the music changes.
    GraphiteHome(data, NowPlayingSource.state.collectAsStateWithLifecycle(), NowPlayingSource, home)
}
