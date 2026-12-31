package com.bydmate.app.ui.home.graphite

import android.content.Context
import android.graphics.drawable.VectorDrawable
import androidx.appcompat.content.res.AppCompatResources
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class GraphiteAssetsTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    /** Every pictogram the app ships. */
    private val icons = drawables("gr_ic_")

    private fun drawables(prefix: String) = R.drawable::class.java.fields.map { it.name }.filter { it.startsWith(prefix) }

    /** Robolectric's BitmapFactory does not decode WebP, so read the size from the RIFF header. */
    private fun webpSize(b: ByteArray): Pair<Int, Int> {
        fun u16(o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
        fun u24(o: Int) = u16(o) or ((b[o + 2].toInt() and 0xFF) shl 16)
        assertEquals("RIFF", String(b, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP", String(b, 8, 4, Charsets.US_ASCII))
        return when (val fourCc = String(b, 12, 4, Charsets.US_ASCII)) {
            "VP8 " -> (u16(26) and 0x3FFF) to (u16(28) and 0x3FFF)
            "VP8L" -> {
                val bits = u16(21) or (u16(23) shl 16)
                ((bits and 0x3FFF) + 1) to (((bits shr 14) and 0x3FFF) + 1)
            }
            "VP8X" -> (u24(24) + 1) to (u24(27) + 1)
            else -> error("unknown WebP chunk $fourCc")
        }
    }

    @Test
    fun iconsInflate() {
        assertTrue(icons.isNotEmpty())
        val density = ctx.resources.displayMetrics.density
        for (n in icons) {
            val id = ctx.resources.getIdentifier(n, "drawable", ctx.packageName)
            assertTrue("missing $n", id != 0)
            val d = AppCompatResources.getDrawable(ctx, id)
            assertTrue("$n is not a VectorDrawable", d is VectorDrawable)
            assertEquals("$n width", Math.round(24 * density), d!!.intrinsicWidth)
            assertEquals("$n height", Math.round(24 * density), d.intrinsicHeight)
        }
    }

    /** The six pictures, each in the size of Basic's photo card and of Pano's: no scaling on the car's screen, and light. */
    @Test
    fun photosFitTheirCards() {
        fun check(prefix: String, size: Pair<Int, Int>, limit: Int): List<String> = drawables(prefix).map { n ->
            val bytes = ctx.resources.openRawResource(R.drawable::class.java.getField(n).getInt(null)).use { it.readBytes() }
            assertEquals(n, size, webpSize(bytes))
            assertTrue("$n is ${bytes.size} bytes", bytes.size <= limit)
            n.removePrefix(prefix)
        }
        val basic = check("gr_photo_", 920 to 440, 150_000)
        assertEquals(6, basic.size)
        assertEquals(basic, check("gr_pano_", 1464 to 452, 220_000))
    }

    @Test
    fun interFontExists() {
        assertTrue(R.font.gr_inter != 0)
        assertNotNull(ctx.resources.openRawResource(R.font.gr_inter))
    }
}
