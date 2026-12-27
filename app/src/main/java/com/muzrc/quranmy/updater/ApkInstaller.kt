package com.muzrc.quranmy.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Pemasang APK automatik anti-beku (non-blocking Handler + bendera anti-gandaan)
 * melalui FileProvider beserta semakan izin sumber tidak diketahui.
 */
object ApkInstaller {

    enum class InstallLaunchResult {
        LAUNCHED,
        PERMISSION_REQUIRED,
        ALREADY_LAUNCHED,
        INVALID_FILE,
        ERROR
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val lastAutoInstalledPath = AtomicReference<String>("")
    private val lastLaunchElapsedMs = AtomicLong(0L)
    private val pendingInstallPath = AtomicReference<String>("")

    private const val LAUNCH_COOLDOWN_MS = 2_000L

    fun resetAutoInstallGuard() {
        lastAutoInstalledPath.set("")
    }

    fun getPendingInstallFile(): File? {
        val path = pendingInstallPath.get()
        if (path.isNullOrBlank()) return null
        val file = File(path)
        return if (UpdateManager.isValidApkFile(file)) file else null
    }

    fun clearPendingInstall() {
        pendingInstallPath.set("")
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return try {
            context.applicationContext.packageManager.canRequestPackageInstalls()
        } catch (_: Exception) {
            true
        }
    }

    /**
     * Laksana pemasangan automatik satu kali selepas muat turun selesai
     * supaya tidak melancarkan tetingkap pemasangan berganda atau membekukan aplikasi.
     */
    fun tryAutoInstallOnce(context: Context, apkFile: File): InstallLaunchResult {
        val path = apkFile.absolutePath
        val previous = lastAutoInstalledPath.get()
        if (previous == path) {
            return InstallLaunchResult.ALREADY_LAUNCHED
        }
        val result = launchInstall(context, apkFile, openSettingsIfMissingPermission = false)
        if (result == InstallLaunchResult.LAUNCHED) {
            lastAutoInstalledPath.set(path)
        } else if (result == InstallLaunchResult.PERMISSION_REQUIRED) {
            pendingInstallPath.set(path)
        }
        return result
    }

    /**
     * Lancar pemasang APK secara manual (cth. dari butang "Pasang APK Tersimpan" atau notifikasi).
     */
    fun launchInstall(
        context: Context,
        apkFile: File,
        openSettingsIfMissingPermission: Boolean = true
    ): InstallLaunchResult {
        if (!UpdateManager.isValidApkFile(apkFile)) {
            return InstallLaunchResult.INVALID_FILE
        }

        val now = SystemClock.elapsedRealtime()
        val prevLaunch = lastLaunchElapsedMs.get()
        if (now - prevLaunch in 0 until LAUNCH_COOLDOWN_MS) {
            return InstallLaunchResult.ALREADY_LAUNCHED
        }

        val appCtx = context.applicationContext
        if (!canRequestPackageInstalls(appCtx)) {
            pendingInstallPath.set(apkFile.absolutePath)
            if (openSettingsIfMissingPermission) {
                openUnknownSourcesSettings(appCtx)
            }
            return InstallLaunchResult.PERMISSION_REQUIRED
        }

        lastLaunchElapsedMs.set(now)
        pendingInstallPath.set("")

        return try {
            val uri = FileProvider.getUriForFile(
                appCtx,
                "${appCtx.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            // Jalankan secara tak menyekat pada main thread untuk elak install freeze
            mainHandler.post {
                try {
                    appCtx.startActivity(intent)
                } catch (_: Exception) {
                    // Abaikan jika sistem menyekat pelancaran latar belakang (notifikasi tetap ada)
                }
            }
            InstallLaunchResult.LAUNCHED
        } catch (_: Exception) {
            InstallLaunchResult.ERROR
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        val appCtx = context.applicationContext
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appCtx.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        mainHandler.post {
            try {
                appCtx.startActivity(intent)
            } catch (_: Exception) {
                // Abaikan
            }
        }
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent? {
        if (!UpdateManager.isValidApkFile(apkFile)) return null
        val appCtx = context.applicationContext
        return try {
            val uri = FileProvider.getUriForFile(
                appCtx,
                "${appCtx.packageName}.fileprovider",
                apkFile
            )
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (_: Exception) {
            null
        }
    }
}
