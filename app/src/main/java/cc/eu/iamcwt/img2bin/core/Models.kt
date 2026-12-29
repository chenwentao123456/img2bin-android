package cc.eu.iamcwt.img2bin.core

import android.net.Uri

enum class SizeMode {
    ORIGINAL,
    PRESET_336X480,
    CUSTOM,
}

enum class FitMode {
    COVER,
    CONTAIN,
    STRETCH,
}

enum class Anchor9(val ax: Float, val ay: Float, val label: String) {
    TOP_LEFT(0f, 0f, "左上"),
    TOP_CENTER(0.5f, 0f, "正上"),
    TOP_RIGHT(1f, 0f, "右上"),
    MIDDLE_LEFT(0f, 0.5f, "左中"),
    MIDDLE_CENTER(0.5f, 0.5f, "居中"),
    MIDDLE_RIGHT(1f, 0.5f, "右中"),
    BOTTOM_LEFT(0f, 1f, "左下"),
    BOTTOM_CENTER(0.5f, 1f, "正下"),
    BOTTOM_RIGHT(1f, 1f, "右下"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

/**
 * Per-image transformation & crop offset state.
 * Rotation and flip are applied BEFORE fitting/cropping into the target dimensions.
 */
data class ImageTransformState(
    /** 0..3 quarter turns (each step = 90 degrees clockwise) */
    val rotationQuarterTurns: Int = 0,
    /** Fine angle adjustment in degrees, clamped to [-45f, 45f] */
    val fineAngleDeg: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    /** Normalized pan offset in [-1f, 1f] used in COVER mode */
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val hasCustomOffset: Boolean = false,
) {
    val totalAngleDeg: Float
        get() = ((rotationQuarterTurns % 4) * 90f) + fineAngleDeg

    val hasRotationOrFlip: Boolean
        get() = (rotationQuarterTurns % 4) != 0 ||
            kotlin.math.abs(fineAngleDeg) > 0.05f ||
            flipHorizontal ||
            flipVertical

    fun resetRotation(): ImageTransformState = copy(
        rotationQuarterTurns = 0,
        fineAngleDeg = 0f,
        flipHorizontal = false,
        flipVertical = false,
    )

    fun resetCropOffset(): ImageTransformState = copy(
        cropOffsetX = 0f,
        cropOffsetY = 0f,
        hasCustomOffset = false,
    )
}

data class ConversionConfig(
    val mode: SizeMode = SizeMode.ORIGINAL,
    val width: Int = 336,
    val height: Int = 480,
    val lockAspect: Boolean = false,
    val fitMode: FitMode = FitMode.COVER,
    val anchor: Anchor9 = Anchor9.MIDDLE_CENTER,
    /** Null means transparent background in CONTAIN mode */
    val padColorArgb: Int? = null,
)

data class ImageQueueItem(
    val id: String,
    val uri: Uri,
    val name: String,
    val outputName: String,
    val srcWidth: Int,
    val srcHeight: Int,
    val transform: ImageTransformState = ImageTransformState(),
)

data class BinHeaderInfo(
    val magic: Long,
    val sizeWord: Long,
    val width: Int,
    val height: Int,
    val headerBytes: Int,
    val pixelBytes: Int,
    val totalBytes: Int,
    val expectedTotalBytes: Int,
    val pixelCount: Int,
)

enum class HexByteRole(val shortLabel: String) {
    MAGIC("Magic"),
    SIZE("Size"),
    B("B"),
    G("G"),
    R("R"),
    A("A"),
}

data class HexByteItem(
    val offset: Int,
    val hex: String,
    val role: HexByteRole,
    val pixelIndex: Int? = null,
)

data class ParsedBinResult(
    val ok: Boolean,
    val error: String? = null,
    val header: BinHeaderInfo? = null,
    val argbPixels: IntArray? = null,
    val rawBytes: ByteArray,
)

data class DrawRectResult(
    val sx: Float,
    val sy: Float,
    val sw: Float,
    val sh: Float,
    val dx: Float,
    val dy: Float,
    val dw: Float,
    val dh: Float,
    val maxPanX: Float,
    val maxPanY: Float,
)
