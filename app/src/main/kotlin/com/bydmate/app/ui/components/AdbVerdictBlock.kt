package com.bydmate.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.data.autoservice.AdbVerdict
import com.bydmate.app.ui.design.GrBlock
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrNote
import com.bydmate.app.ui.design.LocalGr

/** Short verdict line; empty for [AdbVerdict.OK]. */
@Composable
internal fun adbVerdictText(v: AdbVerdict): String = when (v) {
    AdbVerdict.NOT_ENABLED -> stringResource(R.string.adb_verdict_not_enabled)
    AdbVerdict.OFF_AFTER_REBOOT -> stringResource(R.string.adb_verdict_off_after_reboot)
    AdbVerdict.NO_ACCESS -> stringResource(R.string.adb_verdict_no_access)
    AdbVerdict.HELPER_DOWN -> stringResource(R.string.adb_verdict_helper_down)
    AdbVerdict.OK -> ""
}

/** What is wrong with ADB and what to do; on Android 10 ([restoreSupported] false) it must not promise the restore. */
@Composable
internal fun AdbVerdictBlock(verdict: AdbVerdict, restoreSupported: Boolean) {
    val p = LocalGr.current
    GrBlock(color = if (verdict == AdbVerdict.NOT_ENABLED) p.heat else p.fuel) {
        GrBody(adbVerdictText(verdict))
        GrNote(stringResource(adbVerdictBody(verdict, restoreSupported)))
        if (verdict == AdbVerdict.NOT_ENABLED) AdbEnableSteps()
    }
}

internal fun adbVerdictBody(verdict: AdbVerdict, restoreSupported: Boolean): Int = when (verdict) {
    AdbVerdict.NOT_ENABLED -> R.string.adb_dialog_not_enabled_body
    AdbVerdict.OFF_AFTER_REBOOT ->
        if (restoreSupported) R.string.adb_dialog_off_after_reboot_body else R.string.adb_dialog_off_after_reboot_body_unsupported
    AdbVerdict.NO_ACCESS -> R.string.adb_dialog_no_access_body
    AdbVerdict.HELPER_DOWN, AdbVerdict.OK -> R.string.adb_dialog_helper_down_body
}

/** The «how to enable ADB» steps, shared with the welcome wizard. */
@Composable
internal fun AdbEnableSteps() = listOf(R.string.adb_enable_step_1, R.string.adb_enable_step_2).forEach { GrBody(stringResource(it)) }
