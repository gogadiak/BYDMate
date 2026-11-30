package com.bydmate.app.fork.cells.motors

import com.bydmate.app.data.vehicle.HelperClient
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MotorTempsTest {

    @Test fun `no data and out of range read as a dash`() {
        assertNull(motorTempOrNull(-40))
        assertNull(motorTempOrNull(65535))
        assertNull(motorTempOrNull(151))
        assertEquals(-39, motorTempOrNull(-39))
        assertEquals(44, motorTempOrNull(44))
    }

    @Test fun `the four 0x4DA fids are read on the Gb device with getInt`() {
        assertEquals(listOf(0x4DA00100, 0x4DA00118, 0x4DA00164, 0x4DA0016C), MOTOR_TEMP_ITEMS.map { it.fid })
        MOTOR_TEMP_ITEMS.forEach {
            assertEquals(1039, it.dev)
            assertEquals(5, it.tx)
        }
    }

    private fun reader(reply: List<Pair<Int, Int>>?): MotorTempsReader {
        val helper = mockk<HelperClient>()
        coEvery { helper.readBatch(MOTOR_TEMP_ITEMS) } returns reply
        return HelperMotorTempsReader(helper)
    }

    @Test fun `helper reader maps the reply in order and drops bad values one by one`() = runBlocking {
        assertEquals(MotorTemps(26, 31, 27, 38), reader(listOf(0 to 26, 0 to 31, 0 to 27, 0 to 38)).read())
        assertEquals(MotorTemps(null, 31, 27, null), reader(listOf(-1 to 26, 0 to 31, 0 to 27, 0 to -40)).read())
        assertNull(reader(null).read())
        assertNull(reader(listOf(0 to 26)).read())
    }
}
