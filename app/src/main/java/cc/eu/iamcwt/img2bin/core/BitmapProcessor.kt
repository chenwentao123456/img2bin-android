package cc.eu.iamcwt.img2bin.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import kotlin.math.abs

object BitmapProcessor {
    /**
     * Reads display name from a content Uri, falling back to a generated name.
     */
    fun queryDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return "image_${System.currentTimeMillis()}.png"
    }

    /**
     * Decodes a Bitmap from Uri in ARGB_8888 format and applies EXIF orientation automatically.
     */
    fun decodeBitmap(context: Context, uri: Uri): Bitmap {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: error("无法解码所选图片")

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return raw
        }

        val oriented = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (oriented != raw) raw.recycle()
        return oriented
    }

    /**
     * Applies quarter-turn rotation, fine angle rotation, and horizontal/vertical flip.
     */
    fun applyRotationAndFlip(source: Bitmap, transform: ImageTransformState): Bitmap {
        if (!transform.hasRotationOrFlip) return source

        val angle = transform.totalAngleDeg
        val (outW, outH) = ImageTransformMath.roundedRotatedSize(source.width, source.height, angle)
        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(
                if (transform.flipHorizontal) -1f else 1f,
                if (transform.flipVertical) -1f else 1f,
            )
            postRotate(angle)
            postTranslate(outW / 2f, outH / 2f)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return result
    }

    /**
     * Full pipeline: rotate/flip -> resolve target dimensions -> cover/contain/stretch draw.
     */
    fun renderOutputBitmap(
        source: Bitmap,
        transform: ImageTransformState,
        config: ConversionConfig,
    ): Bitmap {
        val transformed = applyRotationAndFlip(source, transform)
        val (targetW, targetH) = ImageTransformMath.resolveTargetSize(
            transformed.width,
            transformed.height,
            config,
        )

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        if (config.mode != SizeMode.ORIGINAL && config.fitMode == FitMode.CONTAIN) {
            config.padColorArgb?.let { canvas.drawColor(it) }
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (config.mode == SizeMode.ORIGINAL) {
            canvas.drawBitmap(
                transformed,
                Rect(0, 0, transformed.width, transformed.height),
                RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()),
                paint,
            )
        } else {
            val rect = ImageTransformMath.computeDrawRect(
                srcW = transformed.width.toFloat(),
                srcH = transformed.height.toFloat(),
                dstW = targetW.toFloat(),
                dstH = targetH.toFloat(),
                fitMode = config.fitMode,
                anchor = config.anchor,
                offsetX = transform.cropOffsetX,
                offsetY = transform.cropOffsetY,
                useCustomOffset = transform.hasCustomOffset,
            )
            val srcRect = Rect(
                rect.sx.toInt().coerceIn(0, transformed.width - 1),
                rect.sy.toInt().coerceIn(0, transformed.height - 1),
                (rect.sx + rect.sw).toInt().coerceIn(1, transformed.width),
                (rect.sy + rect.sh).toInt().coerceIn(1, transformed.height),
            )
            val dstRect = RectF(rect.dx, rect.dy, rect.dx + rect.dw, rect.dy + rect.dh)
            canvas.drawBitmap(transformed, srcRect, dstRect, paint)
        }

        if (transformed !== source && abs(transform.totalAngleDeg) >= 0f) {
            transformed.recycle()
        }
        return output
    }

    fun bitmapToBin(bitmap: Bitmap): ByteArray {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        return BinCodec.encodeArgbPixelsToBin(pixels, w, h)
    }

    fun argbPixelsToBitmap(pixels: IntArray, width: Int, height: Int): Bitmap {
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
