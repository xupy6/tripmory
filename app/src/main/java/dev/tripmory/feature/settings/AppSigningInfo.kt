package dev.tripmory.feature.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class AppSigningInfo(
    val packageName: String,
    val signingSha1: String?,
)

/**
 * Shows the currently installed package and signing certificate so the user
 * can bind an AMap Android SDK key to the build they actually run.
 */
object AppSigningInfoReader {
    @Suppress("DEPRECATION")
    fun read(context: Context): AppSigningInfo {
        val packageName = context.packageName
        val certificate = try {
            val packageManager = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                info.signingInfo?.apkContentsSigners?.firstOrNull()
            } else {
                val info = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES,
                )
                info.signatures?.firstOrNull()
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }

        return AppSigningInfo(
            packageName = packageName,
            signingSha1 = certificate?.toByteArray()?.let(::sha1Fingerprint),
        )
    }

    private fun sha1Fingerprint(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(bytes)
        return digest.joinToString(":") { byte -> "%02X".format(byte.toInt() and 0xff) }
    }
}
