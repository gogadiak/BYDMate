package com.bydmate.app.split

import android.content.Context
import android.util.Log
import com.bydmate.app.R
import com.bydmate.app.data.vehicle.HelperBootstrap
import com.bydmate.app.ui.overlay.OverlayNotificationManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException

/** Hilt entry point for callers outside the graph (the steering-key service, the language switch). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SplitToggleEntryPoint {
    fun splitSessionManager(): SplitSessionManager
    fun splitOverlayController(): SplitOverlayController
    fun helperBootstrap(): HelperBootstrap
}

/** The split switched by a person (the split steering key), and the split overlay's language. */
internal object SplitUserToggle {

    /** Seam for unit tests, which have no Hilt-initialized application context. */
    internal var overlayRelocaleAction: (Context) -> Unit = { ctx ->
        EntryPointAccessors.fromApplication(ctx, SplitToggleEntryPoint::class.java)
            .splitOverlayController().relocale()
    }

    /** The app language changed: the split overlay redraws its captions. */
    fun relocale(appCtx: Context) = overlayRelocaleAction(appCtx)

    /**
     * Toggle: a live session (a zombie included, exit() tears it down) exits; otherwise the last
     * pair starts, no saved pair opens the first-pair picker, and a failure is reported through
     * [onError]. [adbBlocked] is consulted only on a launch failure: every window op goes through
     * the helper daemon, which cannot be (re)spawned without the on-device ADB channel (#133).
     */
    internal suspend fun runSplitTap(
        manager: SplitSessionManager,
        onNoPair: () -> Unit,
        onError: suspend (Int) -> Unit,
        adbBlocked: suspend () -> Boolean = { false },
    ) {
        if (manager.state.value is SplitSessionState.Active) {
            manager.exit()
            return
        }
        when (manager.startLastPair()) {
            null -> onNoPair()
            SplitStartResult.OK -> Unit
            SplitStartResult.FREEFORM_UNAVAILABLE -> onError(
                if (manager.freeformUnsupported()) R.string.split_freeform_unsupported_hint
                else R.string.split_freeform_reboot_hint
            )
            SplitStartResult.LAUNCH_FAILED -> onError(
                if (adbBlocked()) R.string.split_launch_failed_adb else R.string.split_launch_failed
            )
            SplitStartResult.DISABLED -> onError(R.string.split_feature_disabled)
        }
    }
}

/**
 * The split steering key: [SplitUserToggle.runSplitTap] toggle; errors go to the overlay, in the
 * language of [context] (the caller passes a context localized to the app language).
 */
@Suppress("TooGenericExceptionCaught") // callers' scopes have no exception handler
internal suspend fun toggleSplitByUser(context: Context) {
    try {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, SplitToggleEntryPoint::class.java)
        SplitUserToggle.runSplitTap(
            manager = ep.splitSessionManager(),
            onNoPair = { ep.splitOverlayController().showFirstPairPicker() },
            onError = { res -> OverlayNotificationManager.show(context.applicationContext, context.getString(res), "") },
            adbBlocked = {
                // Only a daemon that is dead RIGHT NOW makes the recorded reason relevant.
                val bootstrap = ep.helperBootstrap()
                !bootstrap.isHealthy() && bootstrap.lastSpawnFailure()?.reason ==
                    HelperBootstrap.SpawnFailReason.ADB_UNREACHABLE
            },
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("SplitUserToggle", "split toggle failed: ${e.message}")
    }
}
