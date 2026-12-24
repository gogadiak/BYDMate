package com.bydmate.app.ui.components

import com.bydmate.app.R
import com.bydmate.app.data.autoservice.AdbVerdict
import org.junit.Assert.assertEquals
import org.junit.Test

class AdbVerdictBodyTest {

    @Test
    fun `off after reboot warns Android 10 users instead of promising an automatic restore`() {
        assertEquals(R.string.adb_dialog_off_after_reboot_body_unsupported, adbVerdictBody(AdbVerdict.OFF_AFTER_REBOOT, restoreSupported = false))
        assertEquals(R.string.adb_dialog_off_after_reboot_body, adbVerdictBody(AdbVerdict.OFF_AFTER_REBOOT, restoreSupported = true))
    }
}
