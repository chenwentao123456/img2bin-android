package cc.eu.iamcwt.img2bin.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class ZipExporterTest {
    @Test
    fun deduplicatesNamesCaseInsensitively() {
        val out = ZipExporter.deduplicateNames(listOf("a.bin", "A.bin", "a.bin", "b.bin"))
        assertEquals(listOf("a.bin", "A_1.bin", "a_2.bin", "b.bin"), out)
    }

    @Test
    fun createsReadableZipWithExactBytes() {
        val payload1 = byteArrayOf(1, 2, 3, 4)
        val payload2 = byteArrayOf(5, 6, 7)
        val zipBytes = ZipExporter.createZip(
            listOf("icon.bin" to payload1, "ICON.bin" to payload2),
        )

        val extracted = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                extracted[entry.name] = zis.readBytes()
                zis.closeEntry()
            }
        }

        assertEquals(setOf("icon.bin", "ICON_1.bin"), extracted.keys)
        assertArrayEquals(payload1, extracted["icon.bin"])
        assertArrayEquals(payload2, extracted["ICON_1.bin"])
    }
}
