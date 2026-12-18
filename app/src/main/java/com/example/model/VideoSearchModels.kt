package com.example.model

enum class VideoSearchPlatform(val label: String) {
    ALL("All (YT + Bili)"),
    YOUTUBE("YouTube"),
    BILIBILI("Bilibili"),
}

enum class VideoSearchDurationFilter(val label: String) {
    ALL("အားလုံး"),
    SHORT_UNDER_5M("< 5 မိနစ်"),
    LONG_10M_PLUS("10+ မိနစ်"),
}

data class VideoSearchResultItem(
    val id: String,
    val platform: VideoSearchPlatform,
    val title: String,
    val channelName: String,
    val durationLabel: String,
    val viewCountLabel: String,
    val watchUrl: String,
    val thumbnailUrl: String?,
)

data class VideoSearchOutcome(
    val items: List<VideoSearchResultItem>,
    val youtubeFailed: Boolean = false,
    val bilibiliFailed: Boolean = false,
)

data class VideoSearchPreviewInfo(
    val item: VideoSearchResultItem,
    val isLoading: Boolean = false,
    val playableStreamUrl: String? = null,
    val playableHeaders: Map<String, String> = emptyMap(),
    val durationMs: Long? = null,
    val captionPreview: String? = null,
    val errorMessage: String? = null,
)

data class UrlDirectDownloadState(
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
)

data class VideoSearchUiState(
    val isOpen: Boolean = false,
    val query: String = "",
    val selectedPlatform: VideoSearchPlatform = VideoSearchPlatform.ALL,
    val selectedDurationFilter: VideoSearchDurationFilter = VideoSearchDurationFilter.ALL,
    val recentQueries: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val currentPage: Int = 1,
    val canLoadMore: Boolean = false,
    val results: List<VideoSearchResultItem> = emptyList(),
    val activePreview: VideoSearchPreviewInfo? = null,
    val errorMessage: String? = null,
    val hasSearchedOnce: Boolean = false,
)
