package cc.eu.iamcwt.img2bin.core

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Strict Kotlin implementation of the lite-image2bin.js binary protocol:
 * - Bytes 0..3: uint32 LE = 256 (0x00000100)
 * - Bytes 4..7: uint32 LE = (width << 0) + (height << 16)
 * - Bytes 8.. : row-major BGRA pixels (4 bytes per pixel)
 */
object BinCodec {
    const val HEADER_SIZE = 8
    const val BYTES_PER_PIXEL = 4
    const val MAGIC = 256L
    const val MAX_DIMENSION = 65535

    private val IMAGE_EXT_REGEX = Regex(
        "(\\.png|\\.jpg|\\.bmp|\\.jpeg|\\.webp|\\.gif|\\.avif)$",
        RegexOption.IGNORE_CASE,
    )

    fun replaceExtensionWithBin(filename: String): String {
        if (IMAGE_EXT_REGEX.containsMatchIn(filename)) {
            return filename.replace(IMAGE_EXT_REGEX, ".bin")
        }
        val dot = filename.lastIndexOf('.')
        return if (dot > 0) "${filename.substring(0, dot)}.bin" else "$filename.bin"
    }

    fun buildHeaderInfo(
        width: Int,
        height: Int,
        actualTotalBytes: Int? = null,
        magic: Long = MAGIC,
    ): BinHeaderInfo {
        val safeW = width.coerceAtLeast(0)
        val safeH = height.coerceAtLeast(0)
        val sizeWord = (((safeW and 0xFFFF) shl 0) or ((safeH and 0xFFFF) shl 16)).toLong() and 0xFFFFFFFFL
        val pixelCount = safeW * safeH
        val pixelBytes = pixelCount * BYTES_PER_PIXEL
        val expectedTotalBytes = HEADER_SIZE + pixelBytes
        return BinHeaderInfo(
            magic = magic,
            sizeWord = sizeWord,
            width = safeW,
            height = safeH,
            headerBytes = HEADER_SIZE,
            pixelBytes = pixelBytes,
            totalBytes = actualTotalBytes ?: expectedTotalBytes,
            expectedTotalBytes = expectedTotalBytes,
            pixelCount = pixelCount,
        )
    }

    fun encodeRgbaToBin(rgba: ByteArray, width: Int, height: Int): ByteArray {
        validateDimensions(width, height)
        val pixelBytes = width * height * BYTES_PER_PIXEL
        require(rgba.size == pixelBytes) {
            "像素数据长度不匹配：期望 $pixelBytes 字节，实际 ${rgba.size} 字节"
        }

        val out = ByteArray(HEADER_SIZE + pixelBytes)
        writeHeader(out, width, height)

        var dst = HEADER_SIZE
        var src = 0
        while (src < pixelBytes) {
            out[dst] = rgba[src + 2] // B
            out[dst + 1] = rgba[src + 1] // G
            out[dst + 2] = rgba[src] // R
            out[dst + 3] = rgba[src + 3] // A
            dst += 4
            src += 4
        }
        return out
    }

    /**
     * Encodes Android ARGB_8888 pixel integers (0xAARRGGBB) into BGRA .bin bytes.
     */
    fun encodeArgbPixelsToBin(argbPixels: IntArray, width: Int, height: Int): ByteArray {
        validateDimensions(width, height)
        val pixelCount = width * height
        require(argbPixels.size == pixelCount) {
            "像素数量不匹配：期望 $pixelCount，实际 ${argbPixels.size}"
        }

        val out = ByteArray(HEADER_SIZE + pixelCount * BYTES_PER_PIXEL)
        writeHeader(out, width, height)

        var dst = HEADER_SIZE
        for (px in argbPixels) {
            out[dst] = (px and 0xFF).toByte() // B
            out[dst + 1] = ((px ushr 8) and 0xFF).toByte() // G
            out[dst + 2] = ((px ushr 16) and 0xFF).toByte() // R
            out[dst + 3] = ((px ushr 24) and 0xFF).toByte() // A
            dst += 4
        }
        return out
    }

    fun parseBin(bytes: ByteArray): ParsedBinResult {
        if (bytes.size < HEADER_SIZE) {
            return ParsedBinResult(
                ok = false,
                error = "文件过小（${bytes.size} 字节），至少需要 $HEADER_SIZE 字节文件头。",
                rawBytes = bytes,
            )
        }

        val headerBuf = ByteBuffer.wrap(bytes, 0, HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        val magic = headerBuf.int.toLong() and 0xFFFFFFFFL
        val sizeWord = headerBuf.int.toLong() and 0xFFFFFFFFL
        val width = (sizeWord and 0xFFFFL).toInt()
        val height = ((sizeWord ushr 16) and 0xFFFFL).toInt()
        val header = buildHeaderInfo(width, height, bytes.size, magic)

        if (magic != MAGIC) {
            val actualHex = "0x%08X".format(magic)
            return ParsedBinResult(
                ok = false,
                error = "Magic 不匹配：期望 $MAGIC (0x00000100)，实际 $magic ($actualHex)。",
                header = header,
                rawBytes = bytes,
            )
        }

        if (width == 0 || height == 0) {
            return ParsedBinResult(
                ok = false,
                error = "图像尺寸无效：${width}×${height}。",
                header = header,
                rawBytes = bytes,
            )
        }

        val expectedLong = HEADER_SIZE.toLong() + width.toLong() * height.toLong() * BYTES_PER_PIXEL.toLong()
        if (bytes.size.toLong() != expectedLong) {
            val diff = bytes.size.toLong() - expectedLong
            val msg = if (diff < 0) {
                "像素数据不完整：缺少 ${-diff} 字节（期望 $expectedLong，实际 ${bytes.size}）。"
            } else {
                "文件包含多余字节：多出 $diff 字节（期望 $expectedLong，实际 ${bytes.size}）。"
            }
            return ParsedBinResult(
                ok = false,
                error = msg,
                header = header,
                rawBytes = bytes,
            )
        }

        val pixelCount = width * height
        val argbPixels = IntArray(pixelCount)
        var src = HEADER_SIZE
        for (i in 0 until pixelCount) {
            val b = bytes[src].toInt() and 0xFF
            val g = bytes[src + 1].toInt() and 0xFF
            val r = bytes[src + 2].toInt() and 0xFF
            val a = bytes[src + 3].toInt() and 0xFF
            argbPixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            src += 4
        }

        return ParsedBinResult(
            ok = true,
            header = header,
            argbPixels = argbPixels,
            rawBytes = bytes,
        )
    }

    private fun validateDimensions(width: Int, height: Int) {
        require(width in 1..MAX_DIMENSION && height in 1..MAX_DIMENSION) {
            "尺寸超出范围：${width}×${height}（必须为 1–$MAX_DIMENSION 的整数）"
        }
    }

    private fun writeHeader(out: ByteArray, width: Int, height: Int) {
        val sizeWord = ((width and 0xFFFF) or ((height and 0xFFFF) shl 16))
        ByteBuffer.wrap(out, 0, HEADER_SIZE)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(MAGIC.toInt())
            .putInt(sizeWord)
    }
}
