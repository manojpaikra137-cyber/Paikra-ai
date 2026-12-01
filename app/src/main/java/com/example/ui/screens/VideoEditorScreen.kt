package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MotionEffect
import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.localization.AppLanguage
import com.example.localization.UiStrings
import com.example.media.TimedSubtitleCue
import com.example.media.TimedSubtitleEngine
import com.example.media.TimelineSubtitleCue
import com.example.ui.ExportUiState
import com.example.ui.PlaybackUiState
import com.example.ui.components.Mp4VideoPreviewCard
import com.example.ui.components.TimedSubtitlesCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue
import java.io.File
import kotlin.math.roundToInt

@Composable
fun VideoEditorScreen(
    strings: UiStrings,
    appLanguage: AppLanguage,
    activeProject: VideoProjectEntity?,
    scenes: List<SceneEntity>,
    timedSubtitles: List<TimelineSubtitleCue>,
    selectedSceneId: Long?,
    generatingSceneIds: Set<Long>,
    showSubtitles: Boolean,
    playbackState: PlaybackUiState,
    exportState: ExportUiState,
    editorError: String?,
    subtitleSyncMessage: String?,
    onSelectScene: (Long) -> Unit,
    onTogglePlayback: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onSyncTimedSubtitles: () -> Unit,
    onSeekToTimedCue: (TimelineSubtitleCue) -> Unit,
    onDismissSubtitleSyncMessage: () -> Unit,
    onGenerateFrame: (SceneEntity) -> Unit,
    onGenerateAllFrames: () -> Unit,
    onAttachPhoto: (SceneEntity, Uri) -> Unit,
    onRegenerateScript: (SceneEntity) -> Unit,
    onUpdateScene: (SceneEntity) -> Unit,
    onMoveScene: (SceneEntity, Int) -> Unit,
    onDeleteScene: (SceneEntity) -> Unit,
    onAddBlankScene: () -> Unit,
    onOpenStoryPreview: () -> Unit,
    onExportMp4: () -> Unit,
    onSaveToGallery: () -> Unit,
    onGoToCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var photoTargetScene by remember { mutableStateOf<SceneEntity?>(null) }
    val scenePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val target = photoTargetScene
            if (uri != null && target != null) {
                onAttachPhoto(target, uri)
            }
            photoTargetScene = null
        }
    )

    if (activeProject == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.MovieCreation,
                        contentDescription = null,
                        tint = ImperialGold,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.noActiveProjectTitle, style = MaterialTheme.typography.titleMedium, color = RoyalNavy)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.noActiveProjectDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onGoToCreate,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = ChampagneGold),
                        modifier = Modifier.testTag("editor_go_create_button")
                    ) {
                        Text(strings.goToCreateBtn)
                    }
                }
            }
        }
        return
    }

    val currentPreviewScene = if (playbackState.isPlaying) {
        scenes.getOrNull(playbackState.currentSceneIndex)
    } else {
        scenes.firstOrNull { it.id == selectedSceneId } ?: scenes.firstOrNull()
    }
    val selectedScene = scenes.firstOrNull { it.id == selectedSceneId } ?: scenes.firstOrNull()
    val missingFramesCount = scenes.count { it.frameImagePath.isNullOrBlank() || !File(it.frameImagePath).exists() }
    val totalDurationSec = scenes.sumOf { it.durationSeconds.coerceIn(2, 12) }

    val previewSceneIdx = scenes.indexOfFirst { it.id == currentPreviewScene?.id }.coerceAtLeast(0)
    val previewSceneDurationMs = ((currentPreviewScene?.durationSeconds ?: 5).coerceIn(2, 12)) * 1000L
    val activeSceneTimeMs = (playbackState.sceneProgress * previewSceneDurationMs).toLong()
        .coerceIn(0L, previewSceneDurationMs)
    val globalElapsedMs = remember(scenes, previewSceneIdx, activeSceneTimeMs) {
        val priorMs = scenes.take(previewSceneIdx).sumOf { it.durationSeconds.coerceIn(2, 12) * 1000L }
        priorMs + activeSceneTimeMs
    }
    val currentSceneCues = remember(timedSubtitles, currentPreviewScene) {
        if (currentPreviewScene == null) {
            emptyList()
        } else {
            val matched = timedSubtitles.filter { it.sceneId == currentPreviewScene.id }
            if (matched.isNotEmpty()) {
                matched.mapIndexed { idx, item ->
                    TimedSubtitleCue(
                        index = idx,
                        startMs = item.sceneStartMs,
                        endMs = item.sceneEndMs,
                        text = item.text
                    )
                }
            } else {
                TimedSubtitleEngine.resolveCuesForScene(currentPreviewScene)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp)) {
                Text(
                    text = activeProject.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = RoyalNavy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeProject.moralLesson.isNotBlank()) {
                    Text(
                        text = activeProject.moralLesson,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Obsidian Cinema Preview Canvas
        item {
            CinemaPreviewPlayer(
                scene = currentPreviewScene,
                sceneCues = currentSceneCues,
                sceneTimeMs = activeSceneTimeMs,
                globalElapsedMs = globalElapsedMs,
                isGenerating = currentPreviewScene?.id in generatingSceneIds,
                showSubtitles = showSubtitles,
                playbackState = playbackState,
                totalDurationSec = totalDurationSec,
                strings = strings,
                onTogglePlayback = onTogglePlayback,
                onToggleSubtitles = onToggleSubtitles,
                modifier = Modifier.widthIn(max = 760.dp)
            )
        }

        // Batch Actions & Export Card
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenStoryPreview,
                        enabled = scenes.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ImperialGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_story_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ViewCarousel,
                            contentDescription = null,
                            tint = RoyalNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${strings.storyPreviewBtn} (${scenes.size})",
                            color = RoyalNavy
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (missingFramesCount > 0) {
                            Button(
                                onClick = onGenerateAllFrames,
                                enabled = generatingSceneIds.isEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioBlue,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("generate_all_frames_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${strings.generateAllFramesBtn} ($missingFramesCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Button(
                            onClick = onOpenStoryPreview,
                            enabled = scenes.isNotEmpty() && missingFramesCount == 0 && exportState !is ExportUiState.Exporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianBlack,
                                contentColor = ChampagneGold
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_mp4_button")
                        ) {
                            Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.exportMp4Btn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (missingFramesCount > 0) {
                        Text(
                            text = if (appLanguage == AppLanguage.HINDI)
                                "MP4 एक्सपोर्ट के लिए हर दृश्य में AI फ्रेम बनाएं या गैलरी से फोटो चुनें।"
                            else
                                "Generate AI frames or pick photos for all scenes ($missingFramesCount remaining) before exporting MP4.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = exportState is ExportUiState.Exporting) {
                        val p = (exportState as? ExportUiState.Exporting)?.progress ?: 0f
                        Column {
                            Text(
                                text = "${strings.exportingMp4Status} ${(p * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { p },
                                color = ImperialGold,
                                trackColor = SoftSkyTint,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    AnimatedVisibility(visible = exportState is ExportUiState.Error) {
                        val msg = (exportState as? ExportUiState.Error)?.message.orEmpty()
                        Text(msg, style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                    }

                    editorError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonError.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, CrimsonError)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(err, style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                            }
                        }
                    }
                }
            }
        }

        // Generated MP4 Video Preview Component (displays automatically once MP4 synthesis completes)
        val completedMp4Path = when (exportState) {
            is ExportUiState.Success -> exportState.mp4Path
            else -> activeProject.exportedMp4Path
        }?.takeIf { path -> File(path).exists() }

        if (completedMp4Path != null) {
            item {
                Mp4VideoPreviewCard(
                    mp4Path = completedMp4Path,
                    appLanguage = appLanguage,
                    strings = strings,
                    gallerySaved = (exportState as? ExportUiState.Success)?.gallerySaved == true,
                    onSaveToGallery = onSaveToGallery,
                    onBeforeStartPlayback = {
                        if (playbackState.isPlaying) {
                            onTogglePlayback()
                        }
                    },
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }
        }

        // Timeline Header & Horizontal Scene Strip
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.sceneTimelineTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalNavy
                    )
                    OutlinedButton(
                        onClick = onAddBlankScene,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_scene_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scene")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(scenes, key = { _, s -> s.id }) { index, scene ->
                        val isSelected = scene.id == selectedScene?.id
                        val hasFrame = !scene.frameImagePath.isNullOrBlank() && File(scene.frameImagePath).exists()
                        val busy = scene.id in generatingSceneIds

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ObsidianBlack else PureWhite,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ImperialGold else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .width(142.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectScene(scene.id) }
                                .testTag("timeline_scene_$index")
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hasFrame) {
                                        AsyncImage(
                                            model = File(scene.frameImagePath!!),
                                            contentDescription = scene.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (busy) {
                                        CircularProgressIndicator(
                                            color = ChampagneGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "No Frame",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ObsidianBlack.copy(alpha = 0.8f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "${scene.durationSeconds}s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${index + 1}. ${scene.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) PureWhite else RoyalNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { onMoveScene(scene, -1) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Move Left",
                                            tint = if (isSelected) ChampagneGold else RoyalNavy
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteScene(scene) },
                                        enabled = scenes.size > 1,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = strings.deleteLabel,
                                            tint = if (isSelected) PureWhite.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveScene(scene, 1) },
                                        enabled = index < scenes.lastIndex,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Move Right",
                                            tint = if (isSelected) ChampagneGold else RoyalNavy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Timed Subtitles Track (auto-generated from AI story transcript)
        item {
            TimedSubtitlesCard(
                timelineCues = timedSubtitles,
                activeSceneId = currentPreviewScene?.id,
                activeSceneTimeMs = activeSceneTimeMs,
                showSubtitles = showSubtitles,
                appLanguage = appLanguage,
                strings = strings,
                syncMessage = subtitleSyncMessage,
                onSyncFromTranscript = onSyncTimedSubtitles,
                onCueClick = onSeekToTimedCue,
                onDismissMessage = onDismissSubtitleSyncMessage,
                modifier = Modifier.widthIn(max = 760.dp)
            )
        }

        // Selected Scene Inspector
        if (selectedScene != null) {
            item {
                SceneInspectorCard(
                    scene = selectedScene,
                    isGenerating = selectedScene.id in generatingSceneIds,
                    strings = strings,
                    appLanguage = appLanguage,
                    onGenerateFrame = { onGenerateFrame(selectedScene) },
                    onPickPhoto = {
                        photoTargetScene = selectedScene
                        scenePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRegenerateScript = { onRegenerateScript(selectedScene) },
                    onUpdateScene = onUpdateScene,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CinemaPreviewPlayer(
    scene: SceneEntity?,
    sceneCues: List<TimedSubtitleCue>,
    sceneTimeMs: Long,
    globalElapsedMs: Long,
    isGenerating: Boolean,
    showSubtitles: Boolean,
    playbackState: PlaybackUiState,
    totalDurationSec: Int,
    strings: UiStrings,
    onTogglePlayback: () -> Unit,
    onToggleSubtitles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = scene?.let { runCatching { MotionEffect.valueOf(it.motionEffect) }.getOrDefault(MotionEffect.ZOOM_IN) }
        ?: MotionEffect.ZOOM_IN
    val progress = if (playbackState.isPlaying) playbackState.sceneProgress else 0f
    val activeTimedCue = remember(sceneCues, sceneTimeMs) {
        TimedSubtitleEngine.activeCueAt(sceneCues, sceneTimeMs)
    }
    val liveSubtitleText = activeTimedCue?.text?.takeIf { it.isNotBlank() }
        ?: scene?.subtitleText.orEmpty()
    val scale = when (motion) {
        MotionEffect.ZOOM_IN -> 1.0f + 0.12f * progress
        MotionEffect.ZOOM_OUT -> 1.12f - 0.12f * progress
        MotionEffect.PAN_LEFT, MotionEffect.PAN_RIGHT -> 1.10f
        MotionEffect.STATIC -> 1.0f
    }
    val offsetX = when (motion) {
        MotionEffect.PAN_LEFT -> (0.5f - progress) * 32f
        MotionEffect.PAN_RIGHT -> (progress - 0.5f) * 32f
        else -> 0f
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
        border = BorderStroke(1.5.dp, ImperialGold)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                val framePath = scene?.frameImagePath
                if (!framePath.isNullOrBlank() && File(framePath).exists()) {
                    AsyncImage(
                        model = File(framePath),
                        contentDescription = scene.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX
                            )
                    )
                } else if (isGenerating) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ChampagneGold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Synthesizing 16:9 Frame...", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = ImperialGold,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = scene?.title ?: "Select a scene",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite
                        )
                        Text(
                            text = "Tap 'Generate AI Frame' or 'Pick Photo' below",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }

                // Centered "Paikra Ai" watermark at 30% opacity + Top-Right App Logo matching MP4 export
                if (!framePath.isNullOrBlank() && File(framePath).exists()) {
                    Text(
                        text = "Paikra Ai",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = ObsidianBlack.copy(alpha = 0.30f),
                                offset = Offset(1f, 1f),
                                blurRadius = 3f
                            )
                        ),
                        color = PureWhite.copy(alpha = 0.30f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("video_center_watermark")
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, ImperialGold, CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.92f))
                            .testTag("video_logo_overlay"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_paikra_logo),
                            contentDescription = "PAIKRA AI Video Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }

                // Live Timed Subtitle Overlay (synced to AI story transcript)
                if (showSubtitles && scene != null && liveSubtitleText.isNotBlank()) {
                    AnimatedContent(
                        targetState = liveSubtitleText,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(120))
                        },
                        label = "timed_subtitle_transition",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("video_timed_subtitle_overlay")
                    ) { cueText ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBlack.copy(alpha = 0.84f),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = cueText,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Playback Transport Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onTogglePlayback,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("play_preview_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (playbackState.isPlaying) strings.pausePreviewBtn else strings.playPreviewBtn)
                }

                Text(
                    text = "${TimedSubtitleEngine.formatClockMmSs(globalElapsedMs)} / ${TimedSubtitleEngine.formatClockMmSs(totalDurationSec * 1000L)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.ClosedCaption,
                        contentDescription = strings.subtitlesToggle,
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = showSubtitles,
                        onCheckedChange = { onToggleSubtitles() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = ImperialGold
                        ),
                        modifier = Modifier.testTag("subtitles_toggle_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun SceneInspectorCard(
    scene: SceneEntity,
    isGenerating: Boolean,
    strings: UiStrings,
    appLanguage: AppLanguage,
    onGenerateFrame: () -> Unit,
    onPickPhoto: () -> Unit,
    onRegenerateScript: () -> Unit,
    onUpdateScene: (SceneEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var narration by remember(scene.id, scene.narrationText) { mutableStateOf(scene.narrationText) }
    var subtitle by remember(scene.id, scene.subtitleText) { mutableStateOf(scene.subtitleText) }
    var visualPrompt by remember(scene.id, scene.visualPrompt) { mutableStateOf(scene.visualPrompt) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = scene.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalNavy,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoftSkyTint
                ) {
                    Text(
                        text = "${scene.cameraAngle} • ${scene.mood}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Frame & Script Generation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onGenerateFrame,
                    enabled = !isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioBlue, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("generate_scene_frame_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.generateFrameBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("pick_scene_photo_button")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = strings.replacePhotoBtn, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.replacePhotoBtn)
                }

                OutlinedButton(
                    onClick = onRegenerateScript,
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("regen_scene_script_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Regenerate Script", modifier = Modifier.size(16.dp))
                }
            }

            // Duration Slider
            Column {
                Text(
                    text = "${strings.durationLabel}: ${scene.durationSeconds}s",
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalNavy
                )
                Slider(
                    value = scene.durationSeconds.toFloat(),
                    onValueChange = { newVal ->
                        onUpdateScene(scene.copy(durationSeconds = newVal.roundToInt().coerceIn(2, 12)))
                    },
                    valueRange = 2f..12f,
                    steps = 9,
                    colors = SliderDefaults.colors(thumbColor = ImperialGold, activeTrackColor = StudioBlue)
                )
            }

            // Motion Effect Selector
            Column {
                Text(strings.motionLabel, style = MaterialTheme.typography.titleSmall, color = RoyalNavy)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MotionEffect.entries.forEach { effect ->
                        val selected = scene.motionEffect == effect.name
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateScene(scene.copy(motionEffect = effect.name)) },
                            label = { Text(if (appLanguage == AppLanguage.HINDI) effect.labelHi else effect.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = ChampagneGold
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = narration,
                onValueChange = {
                    narration = it
                    onUpdateScene(scene.copy(narrationText = it))
                },
                label = { Text(strings.narrationLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scene_narration_input")
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = {
                    subtitle = it
                    onUpdateScene(scene.copy(subtitleText = it))
                },
                label = { Text(strings.subtitleLabel) },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scene_subtitle_input")
            )

            OutlinedTextField(
                value = visualPrompt,
                onValueChange = {
                    visualPrompt = it
                    onUpdateScene(scene.copy(visualPrompt = it))
                },
                label = { Text(strings.visualPromptLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scene_visual_prompt_input")
            )
        }
    }
}
