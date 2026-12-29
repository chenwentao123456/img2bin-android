package cc.eu.iamcwt.img2bin.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class BinCodecTest {
    @Test
    fun encodesHeaderAndBgraPixelsIdenticallyToLiteImage2Bin() {
        // 2x1:
        // pixel 0: R=255, G=0,  B=0,  A=255 -> BGRA: 00 00 FF FF
        // pixel 1: R=10,  G=20, B=30, A=128 -> BGRA: 1E 14 0A 80
        val rgba = byteArrayOf(
            255.toByte(), 0, 0, 255.toByte(),
            10, 20, 30, 128.toByte(),
        )
        val result = BinCodec.encodeRgbaToBin(rgba, 2, 1)
        val expected = byteArrayOf(
            // Magic = 256 LE
            0x00, 0x01, 0x00, 0x00,
            // Size = (2 << 0) + (1 << 16) LE
            0x02, 0x00, 0x01, 0x00,
            // BGRA pixel 0
            0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(),
            // BGRA pixel 1
            0x1E, 0x14, 0x0A, 0x80.toByte(),
        )
        assertArrayEquals(expected, result)
    }

    @Test
    fun encodesArgbPixelsAndRoundTripsLosslessly() {
        val width = 3
        val height = 2
        val pixels = intArrayOf(
            0xFFFF0000.toInt(), // Red
            0xFF00FF00.toInt(), // Green
            0xFF0000FF.toInt(), // Blue
            0x80112233.toInt(),
            0x00000000,
            0xFFFFFFFF.toInt(),
        )

        val bin = BinCodec.encodeArgbPixelsToBin(pixels, width, height)
        val parsed = BinCodec.parseBin(bin)

        assertTrue(parsed.ok)
        assertEquals(BinCodec.MAGIC, parsed.header?.magic)
        assertEquals(width, parsed.header?.width)
        assertEquals(height, parsed.header?.height)
        assertEquals(BinCodec.HEADER_SIZE + pixels.size * 4, parsed.header?.totalBytes)
        assertArrayEquals(pixels, parsed.argbPixels)
    }

    @Test
    fun encodes336x480SizeWordCorrectly() {
        val w = 336
        val h = 480
        val bin = BinCodec.encodeArgbPixelsToBin(IntArray(w * h), w, h)
        val buf = ByteBuffer.wrap(bin, 0, 8).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(256, buf.int)
        assertEquals((w shl 0) or (h shl 16), buf.int)
        assertEquals(8 + w * h * 4, bin.size)
    }

    @Test
    fun rejectsMalformedBins() {
        assertFalse(BinCodec.parseBin(ByteArray(4)).ok)

        val badMagic = ByteArray(12)
        ByteBuffer.wrap(badMagic).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(999)
            .putInt((1 shl 0) or (1 shl 16))
        assertFalse(BinCodec.parseBin(badMagic).ok)

        val truncated = ByteArray(10)
        ByteBuffer.wrap(truncated).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(256)
            .putInt((1 shl 0) or (1 shl 16))
        assertFalse(BinCodec.parseBin(truncated).ok)
    }

    @Test
    fun replacesImageExtensionsCaseInsensitively() {
        assertEquals("photo.bin", BinCodec.replaceExtensionWithBin("photo.PNG"))
        assertEquals("avatar.bin", BinCodec.replaceExtensionWithBin("avatar.jpeg"))
        assertEquals("icon.bin", BinCodec.replaceExtensionWithBin("icon.BMP"))
        assertEquals("banner.bin", BinCodec.replaceExtensionWithBin("banner.webp"))
        assertEquals("noext.bin", BinCodec.replaceExtensionWithBin("noext"))
    }
}
