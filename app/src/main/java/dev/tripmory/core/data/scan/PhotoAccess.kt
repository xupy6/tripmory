package dev.tripmory.core.data.scan

enum class PhotoAccess {
    FULL,
    PARTIAL,
    DENIED,
}

/**
 * Pure permission rules separated from Android Context so they can be tested.
 */
object PhotoAccessRules {
    fun photoAccessFor(
        sdkInt: Int,
        readImagesGranted: Boolean,
        readExternalGranted: Boolean,
        userSelectedGranted: Boolean,
    ): PhotoAccess = when {
        sdkInt >= 34 -> when {
            readImagesGranted -> PhotoAccess.FULL
            userSelectedGranted -> PhotoAccess.PARTIAL
            else -> PhotoAccess.DENIED
        }
        sdkInt >= 33 -> if (readImagesGranted) PhotoAccess.FULL else PhotoAccess.DENIED
        else -> if (readExternalGranted) PhotoAccess.FULL else PhotoAccess.DENIED
    }

    fun requiresMediaLocationPermission(sdkInt: Int): Boolean = sdkInt >= 29
}
