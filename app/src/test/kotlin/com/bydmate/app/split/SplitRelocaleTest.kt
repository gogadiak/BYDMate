package com.bydmate.app.split

import android.content.Context
import io.mockk.mockk
import org.junit.Assert.assertSame
import org.junit.Test

/** The language switch reaches the split overlay with the caller's context (C-5). */
class SplitRelocaleTest {

    @Test
    fun `relocale reaches the split overlay with the supplied context`() {
        val productionAction = SplitUserToggle.overlayRelocaleAction
        var capturedCtx: Context? = null
        SplitUserToggle.overlayRelocaleAction = { ctx -> capturedCtx = ctx }
        try {
            val fakeCtx = mockk<Context>(relaxed = true)
            SplitUserToggle.relocale(fakeCtx)
            assertSame(fakeCtx, capturedCtx)
        } finally {
            SplitUserToggle.overlayRelocaleAction = productionAction
        }
    }
}
