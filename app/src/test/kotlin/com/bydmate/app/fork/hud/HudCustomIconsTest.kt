package com.bydmate.app.fork.hud

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HudCustomIconsTest {
    private class FakeAssets(
        val files: Map<String, ByteArray>,
        val broken: Set<String> = emptySet(),
        val listFails: Boolean = false,
    ) : HudCustomIcons.AssetSource {
        var lists = 0; var reads = 0
        override fun names(): List<String> {
            lists++
            if (listFails) throw java.io.IOException("asset list failed")
            return files.keys.toList()
        }
        override fun read(name: String): ByteArray {
            reads++
            if (name in broken) throw java.io.IOException("cannot read $name")
            return files.getValue(name)
        }
    }

    private val ours = byteArrayOf(1)

    @Before fun reset() {
        HudCustomIcons.resetForTest(null)
    }

    @Test fun loadsThePicturesOnceAndNothingElse() {
        val fake = FakeAssets(mapOf("0x2.png" to ours, "readme.txt" to byteArrayOf(9)))
        HudCustomIcons.resetForTest(fake)
        assertArrayEquals(ours, HudCustomIcons.iconFor(2))
        assertNull(HudCustomIcons.iconFor(5))
        assertNull(HudCustomIcons.iconFor(0))
        assertEquals(1, fake.lists)
        assertEquals(1, fake.reads)
    }

    @Test fun aBrokenIconIsSkippedAndTheOthersStay() {
        HudCustomIcons.resetForTest(FakeAssets(mapOf("0x1.png" to ours, "0x2.png" to byteArrayOf(7)), broken = setOf("0x2.png")))
        assertArrayEquals(ours, HudCustomIcons.iconFor(1))
        assertNull(HudCustomIcons.iconFor(2))
    }

    @Test fun aFailedListingIsNotRetriedEveryTick() {
        val fake = FakeAssets(mapOf("0x1.png" to ours), listFails = true)
        HudCustomIcons.resetForTest(fake)
        repeat(10) { assertNull(HudCustomIcons.iconFor(1)) }
        assertEquals(1, fake.lists)
    }

    @Test fun shippedAssetsAre38x41AndCoverTheDrawnCodes() {
        val names = File("src/main/assets/navi_fork").list().orEmpty().toSet()
        val expected = ((0x1..0x4) + (0x7..0x2c) + 0x30).map { "0x%x.png".format(it) }.toSet()
        assertEquals(expected, names)
        for (n in names) {
            val b = File("src/main/assets/navi_fork/$n").readBytes()
            val w = java.nio.ByteBuffer.wrap(b, 16, 4).int; val h = java.nio.ByteBuffer.wrap(b, 20, 4).int
            assertEquals("$n size", 38 to 41, w to h)
        }
    }

    @Test fun shippedAssetsAreValid() {
        val dir = File("src/main/assets/navi_fork")
        val author = File("src/main/assets/navi").list().orEmpty().toSet()
        val files = dir.listFiles().orEmpty()
        assertTrue("navi_fork must not be empty", files.isNotEmpty())
        val sig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        for (f in files) {
            assertTrue("name ${f.name}", Regex("0x[0-9a-f]{1,2}\\.png").matches(f.name))
            assertTrue("${f.name} is not in the author's mapping", f.name in author)
            assertTrue("${f.name} > 48 KB", f.length() <= 48 * 1024)
            val b = f.readBytes()
            assertArrayEquals("${f.name} signature", sig, b.copyOf(8))
            assertEquals("${f.name} IHDR", "IHDR", String(b, 12, 4, Charsets.ISO_8859_1))
        }
    }
}
