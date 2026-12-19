package com.bydmate.app.data.autoservice

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Android revokes an ADB key unused for 7 days; after a week parked adbd refuses ours on the TLS port
 * and only the driver re-enabling ADB by hand helps (AndyShaman 5.1.0, #568). The restore switches the
 * expiry off, and says so plainly when the key was refused all the same.
 */
class AdbRestoreKeyExpiryTest {

    private fun manager(system: AdbRestoreSystem) = AdbRestoreManager(RestoreFakePrefs(), system, TestScope())

    @Test
    fun `the 7-day key expiry is switched off before wireless debugging goes on`() = runTest {
        val system = RestoreFakeSystemV2()

        manager(system).attemptIfNeeded("service_start")

        assertEquals(0L, system.keyTimeoutMs)
        assertTrue(system.calls.toString(), system.calls.indexOf("key_timeout=0") < system.calls.indexOf("adb_wifi_enabled=1"))
    }

    @Test
    fun `a key that never expires is not written again`() = runTest {
        val system = RestoreFakeSystemV2().apply { keyTimeoutMs = 0L }

        manager(system).attemptIfNeeded("service_start")

        assertFalse(system.calls.toString(), system.calls.any { it.startsWith("key_timeout=") })
    }

    @Test
    fun `without WRITE_SECURE_SETTINGS nothing is written`() = runTest {
        val system = object : RestoreFakeSystemV2() {
            override fun hasWriteSecureSettings(): Boolean = false
            override suspend fun selfGrantWriteSecureSettings(): Boolean = false
        }

        manager(system).attemptIfNeeded("service_start")

        assertFalse(system.calls.toString(), system.calls.any { it.startsWith("key_timeout=") })
    }

    @Test
    fun `a key adbd refuses ends the attempt as AuthRejected, with no wait for the classic port`() = runTest {
        val system = RestoreFakeSystemV2().apply { tcpipRefusal = TcpipAttempt.AuthRejected }
        val m = manager(system)

        m.attemptIfNeeded("service_start")

        assertEquals(AdbRestoreState.AuthRejected, m.state.value)
        val afterRefusal = system.calls.drop(system.calls.lastIndexOf("tcpip-refused") + 1)
        assertFalse(afterRefusal.toString(), afterRefusal.any { it.startsWith("classic=") })
    }

    @Test
    fun `a refused key reads as no access in the verdict`() {
        assertEquals(
            AdbVerdict.NO_ACCESS,
            evaluateAdbVerdict(
                daemonHealthy = false, adbConnected = false, lastFailure = null,
                restoreState = AdbRestoreState.AuthRejected, adbWifiEnabled = 1, daemonEverAlive = true,
            ),
        )
    }
}
