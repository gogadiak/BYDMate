package com.bydmate.app.data.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], application = android.app.Application::class)
class UpdateRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** A repository whose every request answers [code] and [body], without a network. */
    private fun repo(code: Int, body: ByteArray) = UpdateRepository(
        OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("")
                .body(body.toResponseBody()).build()
        }.build(),
        context,
    )

    // printf abc | sha256sum
    private val abc = AppRelease("2.1.8", "BYDFriend-v2.1.8.apk", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", 3)

    @Test fun `the published file is kept and the last percent is 100`() = runBlocking {
        val percents = mutableListOf<Int>()
        val apk = repo(200, "abc".toByteArray()).download(abc) { percents += it }
        assertArrayEquals("abc".toByteArray(), apk.readBytes())
        assertEquals(100, percents.last())
    }

    @Test fun `a file that is not the published one is refused`() {
        assertThrows(IOException::class.java) { runBlocking { repo(200, "abd".toByteArray()).download(abc) {} } }
    }

    @Test fun `a missing release says its HTTP code`() {
        val e = assertThrows(IOException::class.java) { runBlocking { repo(404, ByteArray(0)).latest() } }
        assertEquals("HTTP 404", e.message)
    }
}
