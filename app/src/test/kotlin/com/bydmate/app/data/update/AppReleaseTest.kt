package com.bydmate.app.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AppReleaseTest {
    private fun release(version: String) = AppRelease(version, "BYDFriend-v$version.apk", "", 1)

    @Test fun `versions compare by number, not by letter`() {
        assertTrue(release("2.1.10").newerThan("2.1.9"))
        assertTrue(release("2.2").newerThan("2.1.9"))
        assertFalse(release("2.1.8").newerThan("2.1.8"))
        assertFalse(release("2.1.7").newerThan("2.1.8"))
        assertFalse(release("2.1").newerThan("2.1.0"))
    }

    @Test fun `update_json as the release workflow writes it`() {
        val json = """{"version":"2.1.8","file":"BYDFriend-v2.1.8.apk","sha256":"ab12","size":17040681}"""
        assertEquals(AppRelease("2.1.8", "BYDFriend-v2.1.8.apk", "ab12", 17_040_681), AppRelease.parse(json))
    }

    @Test fun `a file name that is not our APK is refused`() {
        listOf("../../x.apk", "BYDFriend-v2.1.8.apk/../y", "other.apk").forEach { file ->
            assertThrows(IllegalArgumentException::class.java) {
                AppRelease.parse("""{"version":"9","file":"$file","sha256":"","size":1}""")
            }
        }
    }
}
