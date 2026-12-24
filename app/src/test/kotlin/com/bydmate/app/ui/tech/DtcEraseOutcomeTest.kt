package com.bydmate.app.ui.tech

import com.bydmate.app.R
import com.bydmate.app.data.dtc.DtcErasePhase
import com.bydmate.app.data.dtc.DtcEraseState
import com.bydmate.app.data.dtc.DtcScanError
import com.bydmate.app.helper.dtc.DtcEraseResult
import com.bydmate.app.helper.dtc.DtcWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtcEraseOutcomeTest {
    private fun ended(vararg confirms: String, reason: String = "", error: DtcScanError? = null) =
        DtcEraseState(DtcErasePhase.ENDED, results = confirms.map { DtcEraseResult(0x7A2, it, null, "", null) }, reason = reason, error = error)

    @Test fun `nothing is said while it runs`() = assertNull(dtcEraseOutcome(DtcEraseState(DtcErasePhase.ERASING)))

    @Test fun `an erase that did not run says why`() =
        assertEquals(R.string.tech_dtc_erase_needs_scan, dtcEraseOutcome(ended(error = DtcScanError.ERASE_NEEDS_SCAN)))

    @Test fun `a stopped erase says what stopped it`() =
        assertEquals(R.string.tech_dtc_stop_not_park, dtcEraseOutcome(ended(DtcWire.CONFIRM_NOT_RUN, reason = "not_park gear=4")))

    @Test fun `one block that refused is told, not hidden behind the erased ones`() =
        assertEquals(R.string.tech_dtc_v_refused, dtcEraseOutcome(ended(DtcWire.CONFIRM_REFUSED)))

    @Test fun `all blocks erased`() = assertEquals(R.string.tech_dtc_v_erased, dtcEraseOutcome(ended()))
}
