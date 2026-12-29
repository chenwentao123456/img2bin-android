package cc.eu.iamcwt.img2bin.core

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipExporter {
    fun deduplicateNames(names: List<String>): List<String> {
        val seen = mutableMapOf<String, Int>()
        return names.map { raw ->
            val key = raw.lowercase()
            val count = seen[key] ?: 0
            seen[key] = count + 1
            if (count == 0) {
                raw
            } else {
                val dot = raw.lastIndexOf('.')
                if (dot > 0) {
                    "${raw.substring(0, dot)}_$count${raw.substring(dot)}"
                } else {
                    "${raw}_$count"
                }
            }
        }
    }

    fun createZip(entries: List<Pair<String, ByteArray>>): ByteArray {
        val uniqueNames = deduplicateNames(entries.map { it.first })
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEachIndexed { idx, (_, data) ->
                zos.putNextEntry(ZipEntry(uniqueNames[idx]))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
