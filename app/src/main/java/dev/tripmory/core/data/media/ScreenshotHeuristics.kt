package dev.tripmory.core.data.media

import java.util.Locale

/**
 * Conservative screenshot detection based on MediaStore folder/file names.
 * It is a "suspected screenshot" flag; it never removes a photo from the timeline.
 */
object ScreenshotHeuristics {
    fun looksLikeScreenshot(relativePathOrData: String?, displayName: String?): Boolean {
        val haystack = listOfNotNull(relativePathOrData, displayName)
            .joinToString("/")
            .lowercase(Locale.ROOT)
        return haystack.contains("screenshot") ||
            haystack.contains("截屏") ||
            haystack.contains("截图")
    }
}
