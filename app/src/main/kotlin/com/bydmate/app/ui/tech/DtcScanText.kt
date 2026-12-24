package com.bydmate.app.ui.tech

import android.content.Context
import com.bydmate.app.R
import com.bydmate.app.data.dtc.DtcBlock
import com.bydmate.app.data.dtc.DtcBlockName
import com.bydmate.app.data.dtc.DtcKind
import com.bydmate.app.data.dtc.DtcScanError

/** Full block name for the dialog and the Telegram text. */
internal fun dtcBlockFull(context: Context, name: DtcBlockName): String = when (name.block) {
    DtcBlock.ADAS -> context.getString(R.string.tech_dtc_full_adas)
    DtcBlock.BRAKES -> context.getString(R.string.tech_dtc_full_brakes)
    DtcBlock.STEERING -> context.getString(R.string.tech_dtc_full_steering)
    DtcBlock.AIRBAG -> context.getString(R.string.tech_dtc_full_airbag)
    DtcBlock.RADAR -> context.getString(R.string.tech_dtc_full_radar)
    DtcBlock.BMS -> context.getString(R.string.tech_dtc_full_bms)
    DtcBlock.CHARGER -> context.getString(R.string.tech_dtc_full_charger)
    DtcBlock.URE -> context.getString(R.string.tech_dtc_full_ure)
    DtcBlock.BODY -> context.getString(R.string.tech_dtc_full_body, name.addr)
    DtcBlock.UNKNOWN -> context.getString(R.string.tech_dtc_full_unknown, name.addr)
}

internal fun dtcKindText(kind: DtcKind): Int = when (kind) {
    DtcKind.NOW -> R.string.tech_dtc_kind_now
    DtcKind.OLD -> R.string.tech_dtc_kind_old
    DtcKind.PENDING -> R.string.tech_dtc_kind_pending
}

/** «ответили 14 блоков»: the addresses that never answer on a model are not counted, so no total. */
internal fun answeredText(context: Context, answered: Int): String =
    context.resources.getQuantityString(R.plurals.tech_dtc_answered, answered, answered)

/** Descriptions follow the app language: the manual's Chinese for Chinese, English for the rest. */
internal fun dtcZh(context: Context): Boolean = context.resources.configuration.locales[0].language == "zh"

/** One short line for an attempt that ended without a result; null when there is nothing to say. */
internal fun dtcErrorText(error: DtcScanError?): Int? = when (error) {
    null -> null
    DtcScanError.NOT_PARK -> R.string.tech_dtc_only_on_p
    DtcScanError.UNAVAILABLE -> R.string.tech_dtc_unavailable
    DtcScanError.NO_DIAG_SERVICE -> R.string.tech_dtc_no_diag_service
    DtcScanError.READ_ONLY_FIRMWARE -> R.string.tech_dtc_read_only_firmware
    else -> R.string.tech_dtc_failed
}

/** Under the window's title: when the modules were asked and how many answered. */
internal fun subtitle(context: Context, s: DiagnosticsState): String = when {
    s.scanning -> context.getString(R.string.diag_scanning_sub)
    s.checkedAt != null && s.summary != null ->
        context.getString(R.string.diag_checked, dtcWhen(context, s.checkedAt), answeredText(context, s.summary.answered))
    else -> context.getString(R.string.diag_never)
}

internal fun addrsText(addrs: List<Int>): String = addrs.joinToString(", ") { "0x%X".format(it) }
