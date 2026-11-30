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

    data class UpToDate(
        val latestTagName: String,
        val noReleasesPublished: Boolean = false,
    ) : AppUpdateUiState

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

    data class CheckFailed(
        val message: String,
        val httpCode: Int? = null,
    ) : AppUpdateUiState

    data class Dismissed(
        val release: AppUpdateReleaseInfo,
    ) : AppUpdateUiState
}

sealed interface AppUpdateCheckResult {
    data class UpdateAvailable(
        val release: AppUpdateReleaseInfo,
    ) : AppUpdateCheckResult

    data class UpToDate(
        val latestTagName: String,
        val currentVersionName: String,
        val currentVersionCode: Int,
        val noReleasesPublished: Boolean = false,
    ) : AppUpdateCheckResult

    data class MissingApkAsset(
        val releaseTag: String,
        val releaseUrl: String,
    ) : AppUpdateCheckResult

    data class Error(
        val httpCode: Int? = null,
        val message: String,
    ) : AppUpdateCheckResult
}
