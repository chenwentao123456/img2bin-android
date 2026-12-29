package cc.eu.iamcwt.img2bin.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageTransformMathTest {
    @Test
    fun swapsDimensionsFor90And270DegreeRotations() {
        val (w90, h90) = ImageTransformMath.roundedRotatedSize(336, 480, 90f)
        assertEquals(480, w90)
        assertEquals(336, h90)

        val (w270, h270) = ImageTransformMath.roundedRotatedSize(336, 480, 270f)
        assertEquals(480, w270)
        assertEquals(336, h270)

        val (w180, h180) = ImageTransformMath.roundedRotatedSize(336, 480, 180f)
        assertEquals(336, w180)
        assertEquals(480, h180)
    }

    @Test
    fun computes45DegreeBoundingBoxForSquare() {
        val (w, h) = ImageTransformMath.rotatedBoundingBox(100, 100, 45f)
        assertEquals(141.42136f, w, 0.01f)
        assertEquals(141.42136f, h, 0.01f)
    }

    @Test
    fun computesCenteredCoverCropFor336x480() {
        val rect = ImageTransformMath.computeDrawRect(
            srcW = 1000f,
            srcH = 500f,
            dstW = 336f,
            dstH = 480f,
            fitMode = FitMode.COVER,
            anchor = Anchor9.MIDDLE_CENTER,
        )
        assertEquals(350f, rect.sw, 0.01f)
        assertEquals(500f, rect.sh, 0.01f)
        assertEquals(650f, rect.maxPanX, 0.01f)
        assertEquals(325f, rect.sx, 0.01f)
        assertEquals(0f, rect.sy, 0.01f)
    }

    @Test
    fun clampsCoverDragOffset() {
        val left = ImageTransformMath.computeDrawRect(
            1000f, 500f, 336f, 480f, FitMode.COVER, Anchor9.MIDDLE_CENTER,
            offsetX = -5f, offsetY = 0f, useCustomOffset = true,
        )
        assertEquals(0f, left.sx, 0.01f)

        val right = ImageTransformMath.computeDrawRect(
            1000f, 500f, 336f, 480f, FitMode.COVER, Anchor9.MIDDLE_CENTER,
            offsetX = 5f, offsetY = 0f, useCustomOffset = true,
        )
        assertEquals(650f, right.sx, 0.01f)
    }

    @Test
    fun computesContainAndStretchRects() {
        val contain = ImageTransformMath.computeDrawRect(
            800f, 400f, 336f, 480f, FitMode.CONTAIN, Anchor9.MIDDLE_CENTER,
        )
        assertEquals(336f, contain.dw, 0.01f)
        assertEquals(168f, contain.dh, 0.01f)
        assertEquals(156f, contain.dy, 0.01f)

        val stretch = ImageTransformMath.computeDrawRect(
            100f, 200f, 336f, 480f, FitMode.STRETCH, Anchor9.TOP_LEFT,
        )
        assertEquals(336f, stretch.dw, 0.01f)
        assertEquals(480f, stretch.dh, 0.01f)
    }
}
