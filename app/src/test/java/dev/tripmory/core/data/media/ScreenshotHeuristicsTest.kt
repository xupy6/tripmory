package dev.tripmory.core.data.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotHeuristicsTest {
    @Test
    fun detectsEnglishScreenshotFolders() {
        assertTrue(
            ScreenshotHeuristics.looksLikeScreenshot(
                relativePathOrData = "Pictures/Screenshots/",
                displayName = "Screenshot_20261003-100000.png",
            ),
        )
    }

    @Test
    fun detectsChineseScreenshotFolders() {
        assertTrue(
            ScreenshotHeuristics.looksLikeScreenshot(
                relativePathOrData = "Pictures/截图/",
                displayName = "IMG_0001.png",
            ),
        )
    }

    @Test
    fun ordinaryCameraPhotoIsNotScreenshot() {
        assertFalse(
            ScreenshotHeuristics.looksLikeScreenshot(
                relativePathOrData = "DCIM/Camera/",
                displayName = "IMG_20261003_100000.jpg",
            ),
        )
    }
}
