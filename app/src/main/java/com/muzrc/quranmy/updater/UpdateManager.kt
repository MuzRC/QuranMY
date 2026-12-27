package com.muzrc.quranmy.updater

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Pengurus semakan versi & fail APK kemas kini QuranMY daripada GitHub MuzRC/QuranMY.
 * Menggunakan HttpURLConnection + org.json.JSONObject tanpa pustaka berat.
 */
object UpdateManager {

    private const val VERSION_JSON_URL =
        "https://raw.githubusercontent.com/MuzRC/QuranMY/main/version.json"
    private const val UPDATES_DIR_NAME = "updates"
    private const val MIN_VALID_APK_BYTES = 500_000L

    fun getCurrentVersionName(context: Context): String {
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    fun getCurrentVersionCode(context: Context): Int {
        return try {
            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                info.versionCode
            }
        } catch (_: Exception) {
            1
        }
    }

    fun getUpdatesDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, UPDATES_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getTargetApkFile(context: Context, versionName: String): File {
        val safeVer = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(getUpdatesDir(context), "QuranMY-v$safeVer.apk")
    }

    fun findSavedValidApk(context: Context): File? {
        val dir = getUpdatesDir(context)
        val files = dir.listFiles() ?: return null
        return files
            .filter { it.isFile && it.name.endsWith(".apk") && isValidApkFile(it) }
            .maxByOrNull { it.lastModified() }
    }

    fun cleanupOldApks(context: Context, keepFileName: String? = null) {
        val dir = getUpdatesDir(context)
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (keepFileName != null && f.name == keepFileName) continue
            if (f.isFile && (f.name.endsWith(".apk") || f.name.endsWith(".part"))) {
                f.delete()
            }
        }
    }

    fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < MIN_VALID_APK_BYTES) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val b0 = raf.read()
                val b1 = raf.read()
                val b2 = raf.read()
                val b3 = raf.read()
                b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04
            }
        } catch (_: Exception) {
            false
        }
    }

    fun checkForUpdate(context: Context): UpdateCheckResult {
        val curName = getCurrentVersionName(context)
        val curCode = getCurrentVersionCode(context)

        val urlWithBust = "$VERSION_JSON_URL?t=${System.currentTimeMillis()}"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlWithBust).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 15_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "QuranMY-Updater/$curName")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return UpdateCheckResult.UpToDate(curName, curCode)
            }
            if (code != HttpURLConnection.HTTP_OK) {
                return UpdateCheckResult.Error("Pelayan mengembalikan kod HTTP $code.")
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val latestVer = json.optString("latestVersion", "").trim()
            val remoteCode = json.optInt("versionCode", 0)
            val notes = json.optString("releaseNotes", "").trim()
            val downloadUrl = json.optString("downloadUrl", "").trim()

            if (latestVer.isEmpty() || remoteCode <= 0 || downloadUrl.isEmpty()) {
                return UpdateCheckResult.Error("Format version.json tidak lengkap.")
            }

            if (remoteCode > curCode) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = curName,
                    currentVersionCode = curCode,
                    remote = RemoteVersionInfo(
                        latestVersion = latestVer,
                        versionCode = remoteCode,
                        releaseNotes = notes,
                        downloadUrl = downloadUrl
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(curName, curCode)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Gagal menyambung ke pelayan kemas kini.")
        } finally {
            conn?.disconnect()
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }
}
