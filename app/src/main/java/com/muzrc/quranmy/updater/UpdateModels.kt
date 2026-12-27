package com.muzrc.quranmy.updater

data class RemoteVersionInfo(
    val latestVersion: String,
    val versionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val currentVersionCode: Int,
        val remote: RemoteVersionInfo
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val currentVersionCode: Int
    ) : UpdateCheckResult()

    data class Error(val message: String) : UpdateCheckResult()
}

enum class DownloadState {
    IDLE,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadSnapshot(
    val state: DownloadState = DownloadState.IDLE,
    val versionName: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val progressPercent: Int = 0,
    val apkFilePath: String = "",
    val errorMessage: String = ""
)
