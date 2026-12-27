package com.muzrc.quranmy.audio

import android.content.Context
import com.muzrc.quranmy.model.QariOption
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Pengurus storan & muat turun audio EveryAyah CDN mengikut ayat secara luar talian.
 * Laluan fail tempatan: filesDir/quran_audio/{qariId}/{SSS}{AAA}.mp3
 */
object QuranAudioStore {

    private const val ROOT_AUDIO_DIR = "quran_audio"
    private const val MIN_VALID_MP3_BYTES = 1024L

    fun buildEveryAyahUrl(qari: QariOption, surahNumber: Int, ayahNumber: Int): String {
        val code = formatAyahCode(surahNumber, ayahNumber)
        return "https://everyayah.com/data/${qari.everyAyahFolder}/$code.mp3"
    }

    fun formatAyahCode(surahNumber: Int, ayahNumber: Int): String {
        return String.format(Locale.US, "%03d%03d", surahNumber, ayahNumber)
    }

    fun getQariDir(context: Context, qariId: String): File {
        val root = File(context.applicationContext.filesDir, ROOT_AUDIO_DIR)
        val dir = File(root, qariId)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getAyahFile(context: Context, qariId: String, surahNumber: Int, ayahNumber: Int): File {
        val code = formatAyahCode(surahNumber, ayahNumber)
        return File(getQariDir(context, qariId), "$code.mp3")
    }

    fun isAyahDownloaded(context: Context, qariId: String, surahNumber: Int, ayahNumber: Int): Boolean {
        val f = getAyahFile(context, qariId, surahNumber, ayahNumber)
        return f.exists() && f.length() >= MIN_VALID_MP3_BYTES
    }

    fun getDownloadedAyahsForSurah(context: Context, qariId: String, surahNumber: Int): Set<Int> {
        val dir = File(File(context.applicationContext.filesDir, ROOT_AUDIO_DIR), qariId)
        if (!dir.exists()) return emptySet()
        val prefix = String.format(Locale.US, "%03d", surahNumber)
        val files = dir.listFiles() ?: return emptySet()
        val result = HashSet<Int>()
        for (file in files) {
            val name = file.name
            if (
                name.startsWith(prefix) &&
                name.endsWith(".mp3") &&
                name.length == 10 &&
                file.length() >= MIN_VALID_MP3_BYTES
            ) {
                val ayahNum = name.substring(3, 6).toIntOrNull()
                if (ayahNum != null && ayahNum >= 1) {
                    result.add(ayahNum)
                }
            }
        }
        return result
    }

    fun getQariStats(context: Context, qariId: String): Pair<Int, Long> {
        val dir = File(File(context.applicationContext.filesDir, ROOT_AUDIO_DIR), qariId)
        if (!dir.exists()) return Pair(0, 0L)
        val files = dir.listFiles() ?: return Pair(0, 0L)
        var count = 0
        var bytes = 0L
        for (f in files) {
            if (f.isFile && f.name.endsWith(".mp3") && f.length() >= MIN_VALID_MP3_BYTES) {
                count += 1
                bytes += f.length()
            }
        }
        return Pair(count, bytes)
    }

    fun getTotalStats(context: Context): Pair<Int, Long> {
        val root = File(context.applicationContext.filesDir, ROOT_AUDIO_DIR)
        if (!root.exists()) return Pair(0, 0L)
        var count = 0
        var bytes = 0L
        val qariDirs = root.listFiles() ?: return Pair(0, 0L)
        for (dir in qariDirs) {
            if (!dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (f in files) {
                if (f.isFile && f.name.endsWith(".mp3") && f.length() >= MIN_VALID_MP3_BYTES) {
                    count += 1
                    bytes += f.length()
                }
            }
        }
        return Pair(count, bytes)
    }

    fun downloadAyah(context: Context, qari: QariOption, surahNumber: Int, ayahNumber: Int): File {
        val targetFile = getAyahFile(context, qari.id, surahNumber, ayahNumber)
        if (targetFile.exists() && targetFile.length() >= MIN_VALID_MP3_BYTES) {
            return targetFile
        }

        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        val urlStr = buildEveryAyahUrl(qari, surahNumber, ayahNumber)
        val conn = openFollowedConnection(urlStr)
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (tempFile.length() < MIN_VALID_MP3_BYTES) {
                tempFile.delete()
                throw IllegalStateException("Fail audio tidak sah atau terlalu kecil")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            return targetFile
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }

    fun deleteAyah(context: Context, qariId: String, surahNumber: Int, ayahNumber: Int): Boolean {
        val f = getAyahFile(context, qariId, surahNumber, ayahNumber)
        return if (f.exists()) f.delete() else false
    }

    fun deleteSurahAudio(context: Context, qariId: String, surahNumber: Int): Int {
        val dir = File(File(context.applicationContext.filesDir, ROOT_AUDIO_DIR), qariId)
        if (!dir.exists()) return 0
        val prefix = String.format(Locale.US, "%03d", surahNumber)
        val files = dir.listFiles() ?: return 0
        var deleted = 0
        for (file in files) {
            if (file.name.startsWith(prefix) && (file.name.endsWith(".mp3") || file.name.endsWith(".part"))) {
                if (file.delete()) deleted += 1
            }
        }
        return deleted
    }

    fun clearAllAudioCache(context: Context) {
        val root = File(context.applicationContext.filesDir, ROOT_AUDIO_DIR)
        if (root.exists()) {
            root.deleteRecursively()
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    private fun openFollowedConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 4) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 25000
                setRequestProperty("User-Agent", "QuranMY-Audio/1.0")
            }
            val code = conn.responseCode
            if (
                code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) {
                    throw IllegalStateException("Redirect tanpa lokasi")
                }
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects += 1
            } else {
                return conn
            }
        }
        throw IllegalStateException("Terlalu banyak redirect")
    }
}
