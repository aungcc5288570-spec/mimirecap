package com.example.model

data class AppUpdateReleaseInfo(
    val tagName: String,
    val displayVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long = 0L,
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState

    data object Checking : AppUpdateUiState

    data class Available(
        val release: AppUpdateReleaseInfo,
    ) : AppUpdateUiState

    data class Downloading(
        val release: AppUpdateReleaseInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : AppUpdateUiState

    data class ReadyToInstall(
        val release: AppUpdateReleaseInfo,
        val apkFilePath: String,
    ) : AppUpdateUiState

    data class Error(
        val release: AppUpdateReleaseInfo,
        val message: String,
    ) : AppUpdateUiState

    data class Dismissed(
        val release: AppUpdateReleaseInfo,
    ) : AppUpdateUiState
}
