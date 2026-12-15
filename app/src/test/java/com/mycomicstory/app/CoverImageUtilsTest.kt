package com.mycomicstory.app

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverImageUtilsTest {
    @Test
    fun keepsSmallImagesAtFullResolution() {
        assertEquals(1, CoverImageUtils.calculateInSampleSize(1200, 800, 2048))
    }

    @Test
    fun downsamplesLargeImagesToWithinTheBound() {
        assertEquals(4, CoverImageUtils.calculateInSampleSize(8000, 3000, 2048))
        assertEquals(8, CoverImageUtils.calculateInSampleSize(16000, 12000, 2048))
    }

    @Test
    fun handlesMaximumBitmapDimensionsWithoutOverflow() {
        assertEquals(1_048_576, CoverImageUtils.calculateInSampleSize(Int.MAX_VALUE, Int.MAX_VALUE, 2048))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidImageDimensions() {
        CoverImageUtils.calculateInSampleSize(0, 100, 2048)
    }
}
