package com.bydmate.app.ui.tech

import com.bydmate.app.R
import com.bydmate.app.data.dtc.DtcErasePhase
import com.bydmate.app.data.dtc.DtcEraseState
import com.bydmate.app.data.dtc.DtcEraseVerdict
import com.bydmate.app.data.dtc.DtcScanError
import com.bydmate.app.data.dtc.dtcEraseVerdict

/** How the last erase ended, one line: why it did not run or stopped, else the first block not simply erased; null while it runs. */
internal fun dtcEraseOutcome(erase: DtcEraseState): Int? = when {
    erase.phase == DtcErasePhase.ERASING -> null
    erase.error != null -> errorText(erase.error)
    erase.reason.isNotEmpty() -> stopText(erase.reason)
    else -> verdictText(erase.results.map(::dtcEraseVerdict).firstOrNull { it != DtcEraseVerdict.ERASED } ?: DtcEraseVerdict.ERASED)
}

private fun errorText(error: DtcScanError): Int = when (error) {
    DtcScanError.NOT_PARK -> R.string.tech_dtc_only_on_p_erase
    DtcScanError.ERASE_NEEDS_SCAN -> R.string.tech_dtc_erase_needs_scan
    DtcScanError.NO_DIAG_SERVICE -> R.string.tech_dtc_no_diag_service
    DtcScanError.READ_ONLY_FIRMWARE -> R.string.tech_dtc_read_only_firmware
    DtcScanError.UNAVAILABLE -> R.string.tech_dtc_unavailable
    // The status was lost after the start: a clear may have gone out.
    DtcScanError.STATUS_LOST -> R.string.tech_dtc_erase_unknown
    else -> R.string.tech_dtc_erase_failed
}

/** From the daemon's stop reason (`not_park gear=4`…). */
private fun stopText(reason: String): Int = when (reason.substringBefore(' ')) {
    "not_park" -> R.string.tech_dtc_stop_not_park
    "speed" -> R.string.tech_dtc_stop_speed
    "diag_busy", "passive_traffic", "foreign" -> R.string.tech_dtc_stop_busy
    "budget" -> R.string.tech_dtc_stop_budget
    else -> R.string.tech_dtc_stop_other
}

private fun verdictText(verdict: DtcEraseVerdict): Int = when (verdict) {
    DtcEraseVerdict.ERASED -> R.string.tech_dtc_v_erased
    DtcEraseVerdict.ERASED_BUT_BACK -> R.string.tech_dtc_v_back
    DtcEraseVerdict.LIKELY_ERASED -> R.string.tech_dtc_v_likely
    DtcEraseVerdict.UNKNOWN_CODES_PRESENT -> R.string.tech_dtc_v_unknown_codes
    DtcEraseVerdict.CONFIRMED_UNVERIFIED -> R.string.tech_dtc_v_confirmed_unverified
    DtcEraseVerdict.UNCONFIRMED_UNVERIFIED -> R.string.tech_dtc_v_unconfirmed_unverified
    DtcEraseVerdict.REFUSED -> R.string.tech_dtc_v_refused
    DtcEraseVerdict.NOT_RUN -> R.string.tech_dtc_v_not_run
}
