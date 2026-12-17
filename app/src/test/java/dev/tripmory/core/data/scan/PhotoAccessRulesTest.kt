package dev.tripmory.core.data.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoAccessRulesTest {
    @Test
    fun preAndroid13UsesExternalStorageGrant() {
        assertEquals(
            PhotoAccess.FULL,
            PhotoAccessRules.photoAccessFor(
                sdkInt = 32,
                readImagesGranted = false,
                readExternalGranted = true,
                userSelectedGranted = false,
            ),
        )
        assertEquals(
            PhotoAccess.DENIED,
            PhotoAccessRules.photoAccessFor(
                sdkInt = 26,
                readImagesGranted = true,
                readExternalGranted = false,
                userSelectedGranted = true,
            ),
        )
    }

    @Test
    fun android13UsesReadMediaImages() {
        assertEquals(
            PhotoAccess.FULL,
            PhotoAccessRules.photoAccessFor(
                sdkInt = 33,
                readImagesGranted = true,
                readExternalGranted = false,
                userSelectedGranted = false,
            ),
        )
        assertEquals(
            PhotoAccess.DENIED,
            PhotoAccessRules.photoAccessFor(
                sdkInt = 33,
                readImagesGranted = false,
                readExternalGranted = true,
                userSelectedGranted = true,
            ),
        )
    }

    @Test
    fun android14CanGrantPartialPhotoAccess() {
        assertEquals(
            PhotoAccess.PARTIAL,
            PhotoAccessRules.photoAccessFor(
                sdkInt = 34,
                readImagesGranted = false,
                readExternalGranted = false,
                userSelectedGranted = true,
            ),
        )
        assertEquals(
            PhotoAccess.FULL,
            PhotoAccessRules.photoAccessFor(
                sdkInt = 34,
                readImagesGranted = true,
                readExternalGranted = false,
                userSelectedGranted = false,
            ),
        )
    }

    @Test
    fun mediaLocationRequiresAndroid10() {
        assertFalse(PhotoAccessRules.requiresMediaLocationPermission(28))
        assertTrue(PhotoAccessRules.requiresMediaLocationPermission(29))
    }
}
