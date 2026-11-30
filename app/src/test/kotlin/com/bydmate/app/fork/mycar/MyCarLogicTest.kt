package com.bydmate.app.fork.mycar

import com.bydmate.app.util.fakeSharedPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class MyCarLogicTest {

    @Test fun `car name round-trips`() {
        val s = MyCarSettings(fakeSharedPrefs(mutableMapOf()))
        assertEquals("", s.carName.value)
        s.setCarName("Барс")
        assertEquals("Барс", s.carName.value)
    }
}
