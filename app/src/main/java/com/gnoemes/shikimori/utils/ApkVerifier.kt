package com.gnoemes.shikimori.utils

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import java.io.File

object ApkVerifier {

    private const val TAG = "AppUpdate"

    @Suppress("DEPRECATION")
    fun matchesInstalledApp(context: Context, apk: File): Boolean = try {
        val manager = context.packageManager
        val downloaded = manager.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNATURES)

        when {
            downloaded == null -> {
                Log.e(TAG, "could not read ${apk.absolutePath} as an apk")
                false
            }
            downloaded.packageName != context.packageName -> {
                Log.e(TAG, "apk is a different app: ${downloaded.packageName}")
                false
            }
            else -> {
                val installed = manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                val ours = installed.signatures?.toHashSet().orEmpty()
                val theirs = downloaded.signatures?.toHashSet().orEmpty()

                val same = ours.isNotEmpty() && ours == theirs
                if (!same) Log.e(TAG, "signature mismatch: ${theirs.size} signature(s) in the apk")
                else Log.d(TAG, "signature matches, version code ${downloaded.versionCode}")

                same
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "verification threw for ${apk.absolutePath}", e)
        false
    }

    @Suppress("DEPRECATION")
    fun isDowngrade(context: Context, apk: File): Boolean = try {
        val manager = context.packageManager
        val downloaded = manager.getPackageArchiveInfo(apk.absolutePath, 0)
        val installed = manager.getPackageInfo(context.packageName, 0)

        val downgrade = downloaded != null && downloaded.versionCode < installed.versionCode
        if (downgrade) {
            Log.e(TAG, "downloaded version code ${downloaded!!.versionCode} is older than " +
                    "the installed ${installed.versionCode}")
        }

        downgrade
    } catch (e: Exception) {
        Log.e(TAG, "version check threw for ${apk.absolutePath}", e)
        false
    }
}