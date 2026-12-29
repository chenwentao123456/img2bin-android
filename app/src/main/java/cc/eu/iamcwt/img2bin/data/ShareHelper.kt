package cc.eu.iamcwt.img2bin.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object ShareHelper {
    fun shareBytes(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        chooserTitle: String,
    ) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Keep cache tidy by writing deterministic sanitized file name
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(exportDir, safeName)
        file.writeBytes(bytes)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
