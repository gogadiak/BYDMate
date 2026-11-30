package com.bydmate.app.data.dtc

/** The code the ADAS block sets when it did not see the key (e.g. after a remote start). */
internal const val DTC_KEY_CODE = "U1166-87"
private const val DTC_KEY_CLASS = "ADAS"

/** True for U1166-87 of the ADAS block, whatever its description: the dialog adds a hint under it. */
internal fun isDtcKeyCode(f: DtcFound): Boolean = f.row.code == DTC_KEY_CODE && DtcBlockClass.of(f.block) == DTC_KEY_CLASS
