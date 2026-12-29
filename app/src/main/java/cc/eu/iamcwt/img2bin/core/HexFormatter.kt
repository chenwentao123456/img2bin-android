package cc.eu.iamcwt.img2bin.core

object HexFormatter {
    fun formatHexDump(bytes: ByteArray, limit: Int = 32): List<HexByteItem> {
        val count = minOf(bytes.size, limit)
        return List(count) { i ->
            val value = bytes[i].toInt() and 0xFF
            val hex = "%02X".format(value)
            when {
                i < 4 -> HexByteItem(i, hex, HexByteRole.MAGIC)
                i < 8 -> HexByteItem(i, hex, HexByteRole.SIZE)
                else -> {
                    val pixelOffset = i - 8
                    val pixelIndex = pixelOffset / 4
                    val role = when (pixelOffset % 4) {
                        0 -> HexByteRole.B
                        1 -> HexByteRole.G
                        2 -> HexByteRole.R
                        else -> HexByteRole.A
                    }
                    HexByteItem(i, hex, role, pixelIndex)
                }
            }
        }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
    }

    fun formatHex32(value: Long): String = "0x%08X".format(value and 0xFFFFFFFFL)
}
