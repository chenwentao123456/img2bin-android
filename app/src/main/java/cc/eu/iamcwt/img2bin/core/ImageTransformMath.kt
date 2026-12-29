package cc.eu.iamcwt.img2bin.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Kotlin geometry math for rotation bounding boxes, target size resolution,
 * and Cover / Contain / Stretch draw rectangles. Covered by JVM unit tests.
 */
object ImageTransformMath {
    /**
     * Returns the axis-aligned bounding box of a (srcW x srcH) image rotated by [angleDeg].
     */
    fun rotatedBoundingBox(srcW: Int, srcH: Int, angleDeg: Float): Pair<Float, Float> {
        val rad = Math.toRadians(angleDeg.toDouble())
        val c = abs(cos(rad)).toFloat()
        val s = abs(sin(rad)).toFloat()
        val outW = srcW * c + srcH * s
        val outH = srcW * s + srcH * c
        return outW to outH
    }

    fun resolveTargetSize(
        rotatedWidth: Int,
        rotatedHeight: Int,
        config: ConversionConfig,
    ): Pair<Int, Int> {
        return when (config.mode) {
            SizeMode.ORIGINAL -> rotatedWidth.coerceIn(1, BinCodec.MAX_DIMENSION) to
                rotatedHeight.coerceIn(1, BinCodec.MAX_DIMENSION)

            SizeMode.PRESET_336X480 -> {
                if (config.width == 480 && config.height == 336) 480 to 336 else 336 to 480
            }

            SizeMode.CUSTOM -> {
                val w = if (config.width > 0) config.width else rotatedWidth
                val h = if (config.height > 0) config.height else rotatedHeight
                w.coerceIn(1, BinCodec.MAX_DIMENSION) to h.coerceIn(1, BinCodec.MAX_DIMENSION)
            }
        }
    }

    fun anchorToOffset(anchor: Anchor9): Pair<Float, Float> =
        (anchor.ax * 2f - 1f) to (anchor.ay * 2f - 1f)

    fun computeDrawRect(
        srcW: Float,
        srcH: Float,
        dstW: Float,
        dstH: Float,
        fitMode: FitMode,
        anchor: Anchor9,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        useCustomOffset: Boolean = false,
    ): DrawRectResult {
        if (srcW <= 0f || srcH <= 0f || dstW <= 0f || dstH <= 0f) {
            return DrawRectResult(0f, 0f, srcW, srcH, 0f, 0f, dstW, dstH, 0f, 0f)
        }

        if (fitMode == FitMode.STRETCH) {
            return DrawRectResult(0f, 0f, srcW, srcH, 0f, 0f, dstW, dstH, 0f, 0f)
        }

        val srcRatio = srcW / srcH
        val dstRatio = dstW / dstH

        if (fitMode == FitMode.CONTAIN) {
            val dw: Float
            val dh: Float
            if (srcRatio > dstRatio) {
                dw = dstW
                dh = dstW / srcRatio
            } else {
                dh = dstH
                dw = dstH * srcRatio
            }
            val dx = (dstW - dw) * anchor.ax
            val dy = (dstH - dh) * anchor.ay
            return DrawRectResult(0f, 0f, srcW, srcH, dx, dy, dw, dh, 0f, 0f)
        }

        // FitMode.COVER
        val sw: Float
        val sh: Float
        if (srcRatio > dstRatio) {
            sw = srcH * dstRatio
            sh = srcH
        } else {
            sw = srcW
            sh = srcW / dstRatio
        }

        val maxPanX = max(0f, srcW - sw)
        val maxPanY = max(0f, srcH - sh)

        val normX = if (useCustomOffset) ((offsetX + 1f) / 2f).coerceIn(0f, 1f) else anchor.ax
        val normY = if (useCustomOffset) ((offsetY + 1f) / 2f).coerceIn(0f, 1f) else anchor.ay

        return DrawRectResult(
            sx = maxPanX * normX,
            sy = maxPanY * normY,
            sw = sw,
            sh = sh,
            dx = 0f,
            dy = 0f,
            dw = dstW,
            dh = dstH,
            maxPanX = maxPanX,
            maxPanY = maxPanY,
        )
    }

    fun roundedRotatedSize(srcW: Int, srcH: Int, angleDeg: Float): Pair<Int, Int> {
        val (w, h) = rotatedBoundingBox(srcW, srcH, angleDeg)
        return max(1, w.roundToInt()) to max(1, h.roundToInt())
    }
}
