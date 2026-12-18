package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.SrtFormatter
import com.example.data.UrlVideoDownloader
import com.example.model.SplitterPreviewTarget
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.Slate200
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun SplitterPartVideoPreviewDialog(
    target: SplitterPreviewTarget,
    isDownloadingThisPart: Boolean,
    isSavedToPhone: Boolean,
    onDownloadPart: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val playUri = remember(target.exportedFilePath, target.sourceUri) {
        val exported = target.exportedFilePath?.let { File(it) }?.takeIf { it.exists() }
        if (exported != null) Uri.fromFile(exported) else target.sourceUri
    }

    val scope = rememberCoroutineScope()
    val isDisposed = remember(playUri, target.partNumber) { AtomicBoolean(false) }
    var mediaPlayer by remember(playUri, target.partNumber) { mutableStateOf<MediaPlayer?>(null) }
    var mediaSurface by remember(playUri, target.partNumber) { mutableStateOf<AndroidSurface?>(null) }
    var isPrepared by remember(playUri, target.partNumber) { mutableStateOf(false) }
    var isPlaying by remember(playUri, target.partNumber) { mutableStateOf(false) }
    var loadError by remember(playUri, target.partNumber) { mutableStateOf<String?>(null) }
    var currentOffsetMs by remember(playUri, target.partNumber) { mutableLongStateOf(0L) }
    var videoRatio by remember(playUri, target.partNumber) { mutableFloatStateOf(16f / 9f) }

    val segmentDurationMs = target.durationMs.coerceAtLeast(1_000L)

    fun releaseActivePlayer() {
        isDisposed.set(true)
        val mpToRelease = mediaPlayer
        val surfaceToRelease = mediaSurface
        mediaPlayer = null
        mediaSurface = null
        isPrepared = false
        isPlaying = false
        runCatching {
            if (mpToRelease?.isPlaying == true) mpToRelease.stop()
        }
        runCatching { mpToRelease?.release() }
        runCatching { surfaceToRelease?.release() }
    }

    fun seekPlayerToOffset(mp: MediaPlayer, offsetMs: Long) {
        if (isDisposed.get() || !isPrepared) return
        val absoluteMs = (target.startMs + offsetMs.coerceIn(0L, segmentDurationMs)).coerceAtLeast(0L)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(absoluteMs, MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(absoluteMs.toInt())
            }
        }
        currentOffsetMs = offsetMs.coerceIn(0L, segmentDurationMs)
    }

    DisposableEffect(playUri, target.partNumber) {
        onDispose {
            releaseActivePlayer()
        }
    }

    LaunchedEffect(isPlaying, isPrepared, mediaPlayer, target) {
        val mp = mediaPlayer
        if (!isPlaying || !isPrepared || mp == null) return@LaunchedEffect
        while (isPlaying) {
            val posMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(target.startMs)
            val rel = (posMs - target.startMs).coerceIn(0L, segmentDurationMs)
            currentOffsetMs = rel
            if (target.endMs > target.startMs && posMs >= target.endMs - 150L) {
                runCatching { mp.pause() }
                seekPlayerToOffset(mp, 0L)
                isPlaying = false
                break
            }
            delay(120L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = PurpleCardElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("splitter_preview_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.splitter_preview_dialog_title, target.partNumber),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${target.title} • ${SrtFormatter.formatDurationReadable(segmentDurationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_preview_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Preview",
                            tint = PureWhite,
                        )
                    }
                }

                // Video Player Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(videoRatio.coerceIn(0.5f, 2.2f))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Obsidian950),
                    contentAlignment = Alignment.Center,
                ) {
                    if (playUri != null && loadError == null) {
                        key(playUri, target.sourceHeaders, target.partNumber) {
                            AndroidView(
                                factory = { ctx ->
                                    TextureView(ctx).apply {
                                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                            override fun onSurfaceTextureAvailable(
                                                surfaceTexture: SurfaceTexture,
                                                width: Int,
                                                height: Int,
                                            ) {
                                                isDisposed.set(false)
                                                val surface = AndroidSurface(surfaceTexture)
                                                mediaSurface = surface
                                                val mp = MediaPlayer()
                                                mediaPlayer = mp
                                                mp.setAudioAttributes(
                                                    AudioAttributes.Builder()
                                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                        .build()
                                                )
                                                mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                                    if (!isDisposed.get() && vw > 0 && vh > 0) {
                                                        videoRatio = vw.toFloat() / vh.toFloat()
                                                    }
                                                }
                                                mp.setOnPreparedListener { preparedMp ->
                                                    if (isDisposed.get() || mediaPlayer !== preparedMp) {
                                                        runCatching { preparedMp.release() }
                                                        return@setOnPreparedListener
                                                    }
                                                    isPrepared = true
                                                    seekPlayerToOffset(preparedMp, 0L)
                                                    runCatching {
                                                        preparedMp.start()
                                                        isPlaying = true
                                                    }
                                                }
                                                mp.setOnCompletionListener { completedMp ->
                                                    if (isDisposed.get() || mediaPlayer !== completedMp) return@setOnCompletionListener
                                                    isPlaying = false
                                                    seekPlayerToOffset(completedMp, 0L)
                                                }
                                                mp.setOnErrorListener { _, _, _ ->
                                                    if (!isDisposed.get()) {
                                                        loadError = "ဗီဒီယို Play လုပ်၍မရပါ — Download ခလုတ်ဖြင့် သိမ်းဆည်းကြည့်ရှုပါ။"
                                                        isPrepared = false
                                                        isPlaying = false
                                                    }
                                                    true
                                                }
                                                scope.launch {
                                                    val ok = withContext(Dispatchers.IO) {
                                                        if (isDisposed.get()) return@withContext false
                                                        val localCached = if (playUri.scheme?.startsWith("http", ignoreCase = true) == true) {
                                                            UrlVideoDownloader.cacheFileForUrl(ctx, playUri.toString())
                                                                .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
                                                        } else {
                                                            null
                                                        }
                                                        val effectiveUri = localCached?.let { Uri.fromFile(it) } ?: playUri
                                                        val isHttp = effectiveUri.scheme?.startsWith("http", ignoreCase = true) == true
                                                        runCatching {
                                                            if (isHttp && target.sourceHeaders.isNotEmpty()) {
                                                                mp.setDataSource(ctx, effectiveUri, target.sourceHeaders)
                                                            } else {
                                                                mp.setDataSource(ctx, effectiveUri)
                                                            }
                                                            mp.setSurface(surface)
                                                            if (isDisposed.get()) return@withContext false
                                                            mp.prepareAsync()
                                                            true
                                                        }.getOrDefault(false)
                                                    }
                                                    if (!ok || isDisposed.get()) {
                                                        runCatching { mp.release() }
                                                        if (mediaPlayer === mp) mediaPlayer = null
                                                        if (!isDisposed.get() && !ok) {
                                                            runCatching { surface.release() }
                                                            if (mediaSurface === surface) mediaSurface = null
                                                            loadError = "ဗီဒီယို ဖွင့်၍မရပါ — Download ခလုတ်ဖြင့် စမ်းကြည့်ပါ။"
                                                        }
                                                    }
                                                }
                                            }

                                            override fun onSurfaceTextureSizeChanged(
                                                surfaceTexture: SurfaceTexture,
                                                width: Int,
                                                height: Int,
                                            ) = Unit

                                            override fun onSurfaceTextureDestroyed(
                                                surfaceTexture: SurfaceTexture,
                                            ): Boolean {
                                                releaseActivePlayer()
                                                return true
                                            }

                                            override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        if (!isPrepared) {
                            CircularProgressIndicator(
                                color = Gold400,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    } else {
                        Text(
                            text = loadError ?: stringResource(R.string.err_splitter_no_video_for_cut),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                // Scrubber + Play/Pause controls
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val progressFraction = (currentOffsetMs.toFloat() / segmentDurationMs.toFloat()).coerceIn(0f, 1f)
                    Slider(
                        value = progressFraction,
                        onValueChange = { fraction ->
                            val mp = mediaPlayer
                            if (mp != null && isPrepared) {
                                val nextOffset = (fraction * segmentDurationMs).toLong()
                                seekPlayerToOffset(mp, nextOffset)
                            }
                        },
                        enabled = isPrepared,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = Obsidian950,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${SrtFormatter.formatDurationMmSs(currentOffsetMs)} / ${SrtFormatter.formatDurationMmSs(segmentDurationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                        )
                        Surface(
                            color = Obsidian900,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                        ) {
                            val badgeText = when {
                                target.exportedFilePath != null -> "Exported Part MP4"
                                playUri?.scheme?.startsWith("http", ignoreCase = true) == true -> "URL Stream Preview"
                                else -> "Source Segment Preview"
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                // Action Row: Play/Pause + Download MP4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val mp = mediaPlayer ?: return@OutlinedButton
                            if (!isPrepared) return@OutlinedButton
                            if (isPlaying) {
                                runCatching { mp.pause() }
                                isPlaying = false
                            } else {
                                if (currentOffsetMs >= segmentDurationMs - 200L) {
                                    seekPlayerToOffset(mp, 0L)
                                }
                                runCatching {
                                    mp.start()
                                    isPlaying = true
                                }
                            }
                        },
                        enabled = isPrepared,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold300),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_preview_play_pause_btn"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) "Pause" else "Play",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Button(
                        onClick = { onDownloadPart(target.partNumber) },
                        enabled = !isDownloadingThisPart,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSavedToPhone) EmeraldSuccessDark else Gold400,
                            contentColor = Obsidian950,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_preview_download_btn"),
                    ) {
                        if (isDownloadingThisPart) {
                            CircularProgressIndicator(
                                color = Obsidian950,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Saving…",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Icon(
                                imageVector = if (isSavedToPhone) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSavedToPhone) "Saved" else stringResource(R.string.splitter_part_download_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
