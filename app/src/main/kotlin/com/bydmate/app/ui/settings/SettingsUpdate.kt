package com.bydmate.app.ui.settings

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bydmate.app.BuildConfig
import com.bydmate.app.R
import com.bydmate.app.data.remote.DiParsData
import com.bydmate.app.data.update.AppRelease
import com.bydmate.app.data.update.UpdateRepository
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.skin.Card
import com.bydmate.app.ui.skin.RoundedCornerShape
import com.bydmate.app.ui.theme.CardSurfaceElevated
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Where the update stands; the row's one button does the next step. */
internal sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Found(val release: AppRelease) : UpdateState
    data class Loading(val release: AppRelease, val percent: Int) : UpdateState

    /** Downloaded; [moving]: the last press was refused because the car was not in P. */
    data class Ready(val release: AppRelease, val apk: File, val moving: Boolean = false) : UpdateState
    data class Failed(val reason: String) : UpdateState
}

/** Known to be out of P or rolling. A car that does not answer does not hold back the update that may fix it. */
internal fun onTheMove(d: DiParsData?): Boolean = d != null && ((d.gear ?: GEAR_P) != GEAR_P || (d.speed ?: 0) > 0)

private const val GEAR_P = 1

@HiltViewModel
class UpdateViewModel @Inject constructor(private val repo: UpdateRepository) : ViewModel() {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    internal val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Check, then download and open the installer; a second press while one of them runs does nothing. */
    fun press() {
        when (val s = _state.value) {
            UpdateState.Checking, is UpdateState.Loading -> Unit
            is UpdateState.Found -> step { download(s.release) }
            is UpdateState.Ready -> install(s)
            else -> step { check() }
        }
    }

    @Suppress("TooGenericExceptionCaught") // network, JSON and disk: any failure is said in the row
    private fun step(work: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Update", "step failed", e)
                _state.value = UpdateState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private suspend fun check() {
        _state.value = UpdateState.Checking
        val latest = repo.latest()
        _state.value = if (latest.newerThan(BuildConfig.VERSION_NAME)) UpdateState.Found(latest) else UpdateState.UpToDate
    }

    private suspend fun download(release: AppRelease) {
        _state.value = UpdateState.Loading(release, 0)
        val apk = repo.download(release) { _state.value = UpdateState.Loading(release, it) }
        install(UpdateState.Ready(release, apk))
    }

    private fun install(ready: UpdateState.Ready) {
        val moving = onTheMove(TrackingService.lastData.value)
        _state.value = ready.copy(moving = moving)
        if (!moving) repo.install(ready.apk)
    }
}

/** «Обновление»: the first card of «Service & data». */
@Composable
internal fun UpdateSection(viewModel: UpdateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SectionHeader(text = stringResource(R.string.settings_update_header))
    UpdateCard(state, BuildConfig.VERSION_NAME, viewModel::press)
}

@Composable
internal fun UpdateCard(state: UpdateState, installed: String, onPress: () -> Unit) {
    val next = state is UpdateState.Found || state is UpdateState.Ready
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurfaceElevated),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            SettingActionRow(
                title = "BYD Friend $installed",
                description = describe(state),
                buttonLabel = stringResource(
                    when (state) {
                        is UpdateState.Found, is UpdateState.Loading -> R.string.settings_update_get
                        is UpdateState.Ready -> R.string.settings_update_install
                        else -> R.string.settings_update_check
                    },
                ),
                onClick = onPress,
                style = if (next) SettingButtonStyle.Primary else SettingButtonStyle.Secondary,
                enabled = state !is UpdateState.Checking && state !is UpdateState.Loading,
            )
        }
    }
}

@Composable
private fun describe(state: UpdateState): String = when (state) {
    UpdateState.Idle -> stringResource(R.string.settings_update_idle)
    UpdateState.Checking -> stringResource(R.string.settings_update_checking)
    UpdateState.UpToDate -> stringResource(R.string.settings_update_latest)
    is UpdateState.Found -> stringResource(R.string.settings_update_found, state.release.version, state.release.size / BYTES_IN_MB)
    is UpdateState.Loading -> stringResource(R.string.settings_update_loading, state.release.version, state.percent)
    is UpdateState.Ready ->
        stringResource(if (state.moving) R.string.settings_update_park else R.string.settings_update_ready, state.release.version)
    is UpdateState.Failed -> stringResource(R.string.settings_update_failed, state.reason)
}

private const val BYTES_IN_MB = 1_000_000L
