package com.example.ui.components

import android.content.Intent
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.localization.AppLanguage
import com.example.localization.UiStrings
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun Mp4VideoPreviewCard(
    mp4Path: String,
    appLanguage: AppLanguage,
    strings: UiStrings,
    gallerySaved: Boolean,
    onSaveToGallery: () -> Unit,
    onBeforeStartPlayback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mp4File = remember(mp4Path) { File(mp4Path) }
    if (!mp4File.exists() || mp4File.length() == 0L) return

    val isHindi = appLanguage == AppLanguage.HINDI
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPrepared by remember(mp4Path) { mutableStateOf(false) }
    var isPlaying by remember(mp4Path) { mutableStateOf(false) }
    var durationMs by remember(mp4Path) { mutableIntStateOf(0) }
    var currentPosMs by remember(mp4Path) { mutableIntStateOf(0) }
    var playerError by remember(mp4Path) { mutableStateOf<String?>(null) }
    var loadedPath by remember { mutableStateOf<String?>(null) }

    val fileSizeMb = remember(mp4Path, mp4File.length()) {
        String.format(Locale.US, "%.2f MB", mp4File.length() / (1024f * 1024f))
    }

    // Poll current playback position while playing
    LaunchedEffect(isPlaying, mp4Path) {
        while (isPlaying) {
            val view = videoViewRef
            if (view != null && isPrepared) {
                currentPosMs = view.currentPosition.coerceAtLeast(0)
            }
            delay(200L)
        }
    }

    // Pause cleanly on lifecycle ON_PAUSE and release on dispose
    DisposableEffect(lifecycleOwner, mp4Path) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                videoViewRef?.let { view ->
                    if (view.isPlaying) {
                        view.pause()
                        isPlaying = false
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("generated_mp4_preview_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.5.dp, ImperialGold)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(EmeraldSuccess.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoFile,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isHindi) "तैयार MP4 वीडियो प्रीव्यू" else "Rendered MP4 Video Preview",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite
                        )
                        Text(
                            text = "1280×720 H.264 • $fileSizeMb",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldSuccess.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "MP4 READY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldSuccess
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 16:9 Native Android VideoView Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setOnPreparedListener { mp ->
                                durationMs = mp.duration.coerceAtLeast(1)
                                isPrepared = true
                                playerError = null
                                // Render first video frame cleanly before user hits Play
                                seekTo(1)
                            }
                            setOnCompletionListener {
                                isPlaying = false
                                currentPosMs = durationMs
                            }
                            setOnErrorListener { _, what, extra ->
                                isPlaying = false
                                isPrepared = false
                                playerError = "Video playback error ($what/$extra)"
                                true
                            }
                        }
                    },
                    update = { view ->
                        videoViewRef = view
                        if (loadedPath != mp4Path) {
                            loadedPath = mp4Path
                            isPrepared = false
                            isPlaying = false
                            currentPosMs = 0
                            playerError = null
                            view.setVideoPath(mp4File.absolutePath)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mp4_video_surface")
                )

                if (playerError != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonError,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = playerError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite
                        )
                    }
                } else if (!isPrepared) {
                    CircularProgressIndicator(
                        color = ChampagneGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                } else if (!isPlaying) {
                    // Centered Play overlay when paused
                    IconButton(
                        onClick = {
                            onBeforeStartPlayback()
                            videoViewRef?.let { view ->
                                if (currentPosMs >= durationMs - 150) {
                                    view.seekTo(0)
                                    currentPosMs = 0
                                }
                                view.start()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.78f))
                            .testTag("mp4_overlay_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = if (isHindi) "MP4 चलाएं" else "Play MP4",
                            tint = ChampagneGold,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Seekbar + Timecode
            val sliderFraction = if (durationMs > 0) {
                (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            Slider(
                value = sliderFraction,
                onValueChange = { frac ->
                    if (isPrepared && durationMs > 0) {
                        val targetMs = (frac * durationMs).toInt().coerceIn(0, durationMs)
                        currentPosMs = targetMs
                        videoViewRef?.seekTo(targetMs)
                    }
                },
                enabled = isPrepared,
                colors = SliderDefaults.colors(
                    thumbColor = ChampagneGold,
                    activeTrackColor = ImperialGold,
                    inactiveTrackColor = PureWhite.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mp4_seek_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = {
                            val view = videoViewRef ?: return@Button
                            if (isPlaying) {
                                view.pause()
                                isPlaying = false
                            } else {
                                onBeforeStartPlayback()
                                if (currentPosMs >= durationMs - 150) {
                                    view.seekTo(0)
                                    currentPosMs = 0
                                }
                                view.start()
                                isPlaying = true
                            }
                        },
                        enabled = isPrepared,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("mp4_preview_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPlaying) strings.pausePreviewBtn else strings.playPreviewBtn,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    IconButton(
                        onClick = {
                            val view = videoViewRef ?: return@IconButton
                            onBeforeStartPlayback()
                            view.seekTo(0)
                            currentPosMs = 0
                            view.start()
                            isPlaying = true
                        },
                        enabled = isPrepared,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .testTag("mp4_preview_replay")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = if (isHindi) "फिर से चलाएं" else "Replay MP4",
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = "${formatDurationMs(currentPosMs)} / ${formatDurationMs(durationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Save to Gallery & Share MP4 Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveToGallery,
                    enabled = !gallerySaved,
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_gallery_button")
                ) {
                    Icon(
                        imageVector = if (gallerySaved) Icons.Filled.CheckCircle else Icons.Filled.SaveAlt,
                        contentDescription = null,
                        tint = if (gallerySaved) EmeraldSuccess else ChampagneGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (gallerySaved) {
                            if (isHindi) "सेव हो गया" else "Saved"
                        } else {
                            strings.saveGalleryBtn
                        },
                        color = if (gallerySaved) EmeraldSuccess else ChampagneGold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        if (mp4File.exists()) {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                mp4File
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, strings.shareMp4Btn))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalNavy,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_mp4_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.shareMp4Btn, maxLines = 1)
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
