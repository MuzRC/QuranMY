package com.muzrc.quranmy.updater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.quranmy.MainActivity
import com.muzrc.quranmy.R
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground Service (dataSync) untuk memuat turun kemas kini APK QuranMY secara berterusan
 * walaupun skrin peranti dimatikan (screen off) menggunakan PARTIAL_WAKE_LOCK & WifiLock,
 * menyokong ubah hala (redirect) GitHub Releases, dan melaksanakan pemasangan automatik
 * anti-beku sebaik muat turun selesai.
 */
class ApkDownloadService : Service() {

    interface Listener {
        fun onDownloadStateChanged(snapshot: DownloadSnapshot)
    }

    private val downloadExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cancelRequested = AtomicBoolean(false)
    private val isRunning = AtomicBoolean(false)

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_CANCEL_DOWNLOAD) {
            cancelRequested.set(true)
            if (!isRunning.get()) {
                publishState(DownloadSnapshot(state = DownloadState.CANCELLED))
                stopForegroundCompat()
                stopSelf()
            }
            return START_NOT_STICKY
        }

        if (action == ACTION_START_DOWNLOAD) {
            val url = intent.getStringExtra(EXTRA_DOWNLOAD_URL).orEmpty().trim()
            val version = intent.getStringExtra(EXTRA_VERSION_NAME).orEmpty().trim()

            if (url.isEmpty() || version.isEmpty()) {
                stopSelf()
                return START_NOT_STICKY
            }

            if (!isRunning.compareAndSet(false, true)) {
                return START_NOT_STICKY
            }

            cancelRequested.set(false)
            ApkInstaller.resetAutoInstallGuard()
            ensureChannel()

            val initialNotif = buildProgressNotification(version, 0, 0L, -1L)
            startForegroundCompat(initialNotif)

            downloadExecutor.execute {
                runDownloadTask(url, version)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cancelRequested.set(true)
        releaseLocks()
        downloadExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun runDownloadTask(downloadUrl: String, versionName: String) {
        acquireLocks()
        val targetFile = UpdateManager.getTargetApkFile(this, versionName)
        val partFile = File(targetFile.parentFile, "${targetFile.name}.part")

        var conn: HttpURLConnection? = null
        try {
            UpdateManager.cleanupOldApks(this, keepFileName = targetFile.name)

            // Jika fail sah untuk versi ini sudah sedia ada, terus guna tanpa muat turun semula
            if (UpdateManager.isValidApkFile(targetFile)) {
                handleDownloadSuccess(versionName, targetFile)
                return
            }

            publishState(
                DownloadSnapshot(
                    state = DownloadState.DOWNLOADING,
                    versionName = versionName,
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    progressPercent = 0
                )
            )

            conn = openFollowedConnection(downloadUrl)
            val httpCode = conn.responseCode
            if (httpCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Ralat muat turun HTTP $httpCode")
            }

            val totalBytes = conn.contentLengthLong
            var downloaded = 0L
            var lastUiUpdateMs = 0L
            var lastNotifPct = -1

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        if (cancelRequested.get()) {
                            throw InterruptedException("Dibatalkan oleh pengguna")
                        }
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val nowMs = SystemClock.elapsedRealtime()
                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }

                        // Hadkan kadar kemas kini UI & notifikasi supaya ringan pada cip MT6750
                        if (nowMs - lastUiUpdateMs >= 260L || (pct != lastNotifPct && pct - lastNotifPct >= 2)) {
                            lastUiUpdateMs = nowMs
                            lastNotifPct = pct
                            publishState(
                                DownloadSnapshot(
                                    state = DownloadState.DOWNLOADING,
                                    versionName = versionName,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    progressPercent = pct
                                )
                            )
                            updateNotification(buildProgressNotification(versionName, pct, downloaded, totalBytes))
                        }
                    }
                    output.flush()
                }
            }

            if (cancelRequested.get()) {
                partFile.delete()
                publishState(
                    DownloadSnapshot(
                        state = DownloadState.CANCELLED,
                        versionName = versionName
                    )
                )
                return
            }

            if (!UpdateManager.isValidApkFile(partFile)) {
                partFile.delete()
                throw IllegalStateException("Fail APK yang dimuat turun tidak sah atau tidak lengkap.")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            handleDownloadSuccess(versionName, targetFile)
        } catch (_: InterruptedException) {
            if (partFile.exists()) partFile.delete()
            publishState(
                DownloadSnapshot(
                    state = DownloadState.CANCELLED,
                    versionName = versionName
                )
            )
        } catch (e: Exception) {
            if (partFile.exists()) partFile.delete()
            publishState(
                DownloadSnapshot(
                    state = DownloadState.FAILED,
                    versionName = versionName,
                    errorMessage = e.message ?: "Muat turun kemas kini gagal."
                )
            )
        } finally {
            conn?.disconnect()
            releaseLocks()
            isRunning.set(false)
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun handleDownloadSuccess(versionName: String, apkFile: File) {
        val finalSize = apkFile.length()
        publishState(
            DownloadSnapshot(
                state = DownloadState.COMPLETED,
                versionName = versionName,
                downloadedBytes = finalSize,
                totalBytes = finalSize,
                progressPercent = 100,
                apkFilePath = apkFile.absolutePath
            )
        )

        showCompletedInstallNotification(versionName, apkFile)

        // Auto-install satu kali secara non-blocking selepas muat turun selesai
        ApkInstaller.tryAutoInstallOnce(applicationContext, apkFile)
    }

    private fun openFollowedConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "QuranMY-Updater/1.0")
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
                    throw IllegalStateException("Redirect tanpa lokasi muat turun.")
                }
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects += 1
            } else {
                return conn
            }
        }
        throw IllegalStateException("Terlalu banyak ubah hala muat turun.")
    }

    @Suppress("DEPRECATION")
    private fun acquireLocks() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QuranMY:ApkDownloadWakeLock").apply {
                setReferenceCounted(false)
                acquire(15 * 60 * 1000L)
            }
        } catch (_: Exception) {
            wakeLock = null
        }

        try {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm.createWifiLock(lockMode, "QuranMY:ApkDownloadWifiLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
            wifiLock = null
        }
    }

    private fun releaseLocks() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
            // Abaikan
        } finally {
            wakeLock = null
        }
        try {
            wifiLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
            // Abaikan
        } finally {
            wifiLock = null
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIF_ID_PROGRESS, notification)
        }
    }

    @Suppress("DEPRECATION")
    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            stopForeground(true)
        }
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.updater_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.updater_channel_desc)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildProgressNotification(
        versionName: String,
        percent: Int,
        downloaded: Long,
        total: Long
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            6001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, ApkDownloadService::class.java).apply {
            action = ACTION_CANCEL_DOWNLOAD
        }
        val cancelPi = PendingIntent.getService(
            this,
            6002,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detail = if (total > 0L) {
            "${percent}% • ${UpdateManager.formatBytes(downloaded)} / ${UpdateManager.formatBytes(total)}"
        } else {
            UpdateManager.formatBytes(downloaded)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(getString(R.string.updater_notif_downloading_title, versionName))
            .setContentText(detail)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, percent, total <= 0L)
            .setContentIntent(contentPi)
            .addAction(R.drawable.ic_close, getString(R.string.dialog_cancel), cancelPi)
            .build()
    }

    private fun updateNotification(notification: Notification) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID_PROGRESS, notification)
        } catch (_: Exception) {
            // Abaikan jika izin notifikasi belum diberikan
        }
    }

    private fun showCompletedInstallNotification(versionName: String, apkFile: File) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val installIntent = ApkInstaller.buildInstallIntent(this, apkFile)
                ?: Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            val pi = PendingIntent.getActivity(
                this,
                6003,
                installIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_download_done)
                .setContentTitle(getString(R.string.updater_notif_done_title, versionName))
                .setContentText(getString(R.string.updater_notif_done_body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            nm.notify(NOTIF_ID_DONE, notif)
        } catch (_: Exception) {
            // Abaikan
        }
    }

    private fun publishState(snapshot: DownloadSnapshot) {
        latestSnapshot = snapshot
        mainHandler.post {
            for (listener in listeners) {
                listener.onDownloadStateChanged(snapshot)
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "quranmy_updater_channel"
        private const val NOTIF_ID_PROGRESS = 6101
        private const val NOTIF_ID_DONE = 6102

        const val ACTION_START_DOWNLOAD = "com.muzrc.quranmy.updater.ACTION_START_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "com.muzrc.quranmy.updater.ACTION_CANCEL_DOWNLOAD"
        const val EXTRA_DOWNLOAD_URL = "extra_download_url"
        const val EXTRA_VERSION_NAME = "extra_version_name"

        private val listeners = CopyOnWriteArraySet<Listener>()

        @Volatile
        var latestSnapshot: DownloadSnapshot = DownloadSnapshot()
            private set

        fun addListener(listener: Listener) {
            listeners.add(listener)
        }

        fun removeListener(listener: Listener) {
            listeners.remove(listener)
        }

        fun startDownload(context: Context, downloadUrl: String, versionName: String) {
            val intent = Intent(context.applicationContext, ApkDownloadService::class.java).apply {
                action = ACTION_START_DOWNLOAD
                putExtra(EXTRA_DOWNLOAD_URL, downloadUrl)
                putExtra(EXTRA_VERSION_NAME, versionName)
            }
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context.applicationContext, ApkDownloadService::class.java).apply {
                action = ACTION_CANCEL_DOWNLOAD
            }
            context.applicationContext.startService(intent)
        }
    }
}
