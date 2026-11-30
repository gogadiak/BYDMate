package com.bydmate.app.ui.settings

import com.bydmate.app.data.autoservice.FidRegistry.TX_GET_INT
import com.bydmate.app.data.vehicle.BatchReadItem

/**
 * READ-side HUD content gates for the diagnostic dump (#269), from the Setting device (dev=1023):
 * the car's own «Опц. содержимое → Навигация» switch and its status. Read only.
 */
internal object HudDiagnostics {

    private const val DEV = 1023

    /** Printed label to fid, all tx=5, in print order. */
    private val FIDS: List<Pair<String, Int>> = listOf(
        "dynamic_navi_function_set" to 1276174394,    // SET_DYNAMIC_NAVI_FUNCTION_STATUS_SET (1=on, 2=off)
        "dynamic_navi_function_status" to 951058472,  // its status feedback (==1 means on)
    )

    fun batchItems(): List<BatchReadItem> = FIDS.map { (_, fid) -> BatchReadItem(TX_GET_INT, DEV, fid) }

    /** Same shape as [WindowDiagnostics.format]. */
    fun format(readings: List<Pair<Int, Int>>?): List<String> =
        FIDS.withReadings(readings)?.map { (row, reading) -> fidDumpRow(row.first, DEV, row.second, reading) }
            ?: listOf("(unavailable)")

    /** The trace form of the same read: `<set>/<status>`, each the value, `e<status>` for an
     *  autoservice error, `na` without an answer. */
    fun gate(readings: List<Pair<Int, Int>>?): String = FIDS.indices.joinToString("/") { i ->
        val (status, value) = readings?.takeIf { it.size == FIDS.size }?.get(i) ?: return@joinToString "na"
        if (status == 0) value.toString() else "e$status"
    }

}
