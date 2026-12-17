package dev.tripmory.core.data.scan

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object PhotoPermissions {
    fun currentAccess(context: Context): PhotoAccess = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            PhotoAccessRules.photoAccessFor(
                sdkInt = Build.VERSION.SDK_INT,
                readImagesGranted = isGranted(context, Manifest.permission.READ_MEDIA_IMAGES),
                readExternalGranted = false,
                userSelectedGranted = isGranted(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ),
            )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            PhotoAccessRules.photoAccessFor(
                sdkInt = Build.VERSION.SDK_INT,
                readImagesGranted = isGranted(context, Manifest.permission.READ_MEDIA_IMAGES),
                readExternalGranted = false,
                userSelectedGranted = false,
            )
        else ->
            PhotoAccessRules.photoAccessFor(
                sdkInt = Build.VERSION.SDK_INT,
                readImagesGranted = false,
                readExternalGranted = isGranted(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                ),
                userSelectedGranted = false,
            )
    }

    /**
     * Permissions to request for photo access on the current API level.
     * ACCESS_MEDIA_LOCATION is requested separately after its own explanation.
     */
    fun photoPermissionRequest(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun requiresMediaLocationPermission(): Boolean =
        PhotoAccessRules.requiresMediaLocationPermission(Build.VERSION.SDK_INT)

    @SuppressLint("InlinedApi")
    fun hasMediaLocationPermission(context: Context): Boolean {
        if (!requiresMediaLocationPermission()) return true
        return isGranted(context, Manifest.permission.ACCESS_MEDIA_LOCATION)
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
