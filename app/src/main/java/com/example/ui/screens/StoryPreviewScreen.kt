package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MotionEffect
import com.example.ai.StoryContentLanguage
import com.example.ai.VideoStyle
import com.example.data.local.CharacterLockEntity
import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.localization.AppLanguage
import com.example.localization.UiStrings
import com.example.media.TimedSubtitleEngine
import com.example.ui.ExportUiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.WarmGoldTint
import java.io.File
import java.util.Locale

@Composable
fun StoryPreviewScreen(
    strings: UiStrings,
    appLanguage: AppLanguage,
    activeProject: VideoProjectEntity?,
    characters: List<CharacterLockEntity>,
    scenes: List<SceneEntity>,
    generatingSceneIds: Set<Long>,
    showSubtitles: Boolean,
    exportState: ExportUiState,
    onBack: () -> Unit,
    onEditScene: (Long) -> Unit,
    onGenerateAllFrames: () -> Unit,
    onStartFinalExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isHindi = appLanguage == AppLanguage.HINDI
    val totalDurationSec = scenes.sumOf { it.durationSeconds.coerceIn(2, 12) }
    val missingFramesCount = scenes.count {
        it.frameImagePath.isNullOrBlank() || !File(it.frameImagePath).exists()
    }

    if (activeProject == null || scenes.isEmpty()) {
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
                        imageVector = Icons.Filled.ViewCarousel,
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
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = ChampagneGold)
                    ) {
                        Text(strings.backToEditorBtn)
                    }
                }
            }
        }
        return
    }

    val style = remember(activeProject.style) {
        runCatching { VideoStyle.valueOf(activeProject.style) }.getOrDefault(VideoStyle.CARTOON_3D)
    }
    val contentLang = remember(activeProject.contentLanguage) {
        runCatching { StoryContentLanguage.valueOf(activeProject.contentLanguage) }
            .getOrDefault(StoryContentLanguage.ENGLISH)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("story_preview_screen")
    ) {
        // Inline Top Storyboard Navigation Header
        Surface(
            color = PureWhite,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("story_preview_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = RoyalNavy
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.storyPreviewTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RoyalNavy
                    )
                    Text(
                        text = strings.storyPreviewSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioBlue
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, ImperialGold),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${scenes.size} • ${totalDurationSec}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGold
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val useTwoColumns = maxWidth >= 600.dp
            val sceneRows = remember(scenes, useTwoColumns) {
                if (useTwoColumns) scenes.chunked(2) else scenes.map { listOf(it) }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("story_preview_board"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Storyboard Summary Card
                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                        border = BorderStroke(1.5.dp, ImperialGold)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ImperialGold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ImperialGold)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ViewCarousel,
                                            contentDescription = null,
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isHindi) "प्री-एक्सपोर्ट स्टोरीबोर्ड" else "PRE-EXPORT STORYBOARD",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ChampagneGold
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (missingFramesCount == 0) {
                                        EmeraldSuccess.copy(alpha = 0.18f)
                                    } else {
                                        ChampagneGold.copy(alpha = 0.16f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (missingFramesCount == 0) EmeraldSuccess else ImperialGold
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (missingFramesCount == 0) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldSuccess,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (missingFramesCount == 0) {
                                                if (isHindi) "एक्सपोर्ट के लिए तैयार" else "Ready to Export"
                                            } else {
                                                if (isHindi) "$missingFramesCount फ्रेम बाकी" else "$missingFramesCount Frames Needed"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (missingFramesCount == 0) EmeraldSuccess else ChampagneGold
                                        )
                                    }
                                }
                            }

                            Text(
                                text = activeProject.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )

                            if (activeProject.moralLesson.isNotBlank()) {
                                Text(
                                    text = activeProject.moralLesson,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChampagneGold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StoryboardMetaPill(if (isHindi) style.labelHi else style.labelEn)
                                StoryboardMetaPill(if (isHindi) contentLang.labelHi else contentLang.labelEn)
                                StoryboardMetaPill(
                                    if (showSubtitles) {
                                        if (isHindi) "टाइम्ड सबटायटल चालू" else "Timed Subtitles ON"
                                    } else {
                                        if (isHindi) "सबटायटल बंद" else "Subtitles OFF"
                                    }
                                )
                            }

                            if (characters.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    characters.forEach { ch ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ObsidianElevated,
                                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Person,
                                                    contentDescription = null,
                                                    tint = ChampagneGold,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${ch.name} (${ch.role})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PureWhite
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Storyboard Scene Cards (1-col phone / 2-col tablet)
                items(sceneRows) { rowScenes ->
                    Row(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rowScenes.forEach { scene ->
                            val shotIndex = scenes.indexOfFirst { it.id == scene.id }.coerceAtLeast(0)
                            StoryboardScenePanel(
                                shotNumber = shotIndex + 1,
                                scene = scene,
                                isGenerating = scene.id in generatingSceneIds,
                                showSubtitles = showSubtitles,
                                appLanguage = appLanguage,
                                onEditScene = { onEditScene(scene.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (useTwoColumns && rowScenes.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }

        // Sticky Pre-Export Bottom Action Bar
        Surface(
            color = PureWhite,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("story_preview_back_to_editor_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.backToEditorBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (missingFramesCount > 0) {
                    Button(
                        onClick = onGenerateAllFrames,
                        enabled = generatingSceneIds.isEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioBlue,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("story_preview_generate_frames_button")
                    ) {
                        if (generatingSceneIds.isNotEmpty()) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = "${strings.generateAllFramesBtn} ($missingFramesCount)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Button(
                        onClick = onStartFinalExport,
                        enabled = exportState !is ExportUiState.Exporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianBlack,
                            contentColor = ChampagneGold
                        ),
                        border = BorderStroke(1.dp, ImperialGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("begin_final_export_button")
                    ) {
                        Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.beginFinalExportBtn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryboardMetaPill(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.16f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.9f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun StoryboardScenePanel(
    shotNumber: Int,
    scene: SceneEntity,
    isGenerating: Boolean,
    showSubtitles: Boolean,
    appLanguage: AppLanguage,
    onEditScene: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHindi = appLanguage == AppLanguage.HINDI
    val hasFrame = !scene.frameImagePath.isNullOrBlank() && File(scene.frameImagePath).exists()
    val motion = remember(scene.motionEffect) {
        runCatching { MotionEffect.valueOf(scene.motionEffect) }.getOrDefault(MotionEffect.ZOOM_IN)
    }
    val motionLabel = if (isHindi) motion.labelHi else motion.labelEn
    val firstCueText = remember(scene.id, scene.narrationText, scene.subtitleText, scene.timedSubtitlesJson) {
        TimedSubtitleEngine.resolveCuesForScene(scene).firstOrNull()?.text
            ?.takeIf { it.isNotBlank() }
            ?: scene.subtitleText
    }

    Card(
        modifier = modifier.testTag("storyboard_scene_card_${shotNumber - 1}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            // Filmstrip Shot Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBlack)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ImperialGold
                    ) {
                        Text(
                            text = String.format(Locale.US, "SHOT %02d", shotNumber),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ObsidianBlack,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = scene.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${scene.durationSeconds}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChampagneGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 16:9 Storyboard Panel (Generated Frame OR Stylized Sketch Viewfinder)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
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

                    Text(
                        text = "Paikra Ai",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = ObsidianBlack.copy(alpha = 0.30f),
                                offset = Offset(1f, 1f),
                                blurRadius = 2f
                            )
                        ),
                        color = PureWhite.copy(alpha = 0.30f),
                        modifier = Modifier.align(Alignment.Center)
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.2.dp, ImperialGold, CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_paikra_logo),
                            contentDescription = "PAIKRA AI Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                } else {
                    // Basic Storyboard Viewfinder Sketch Representation
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color(0xFFD4AF37).copy(alpha = 0.18f)
                        val thirdW = size.width / 3f
                        val thirdH = size.height / 3f
                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1.5f)
                        drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1.5f)
                        drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1.5f)
                        drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1.5f)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                color = ChampagneGold,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isHindi) "AI फ्रेम बन रहा है..." else "Synthesizing Frame...",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MovieCreation,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = scene.visualPrompt.ifBlank { scene.title },
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Bottom-Left Camera & Motion Pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${scene.cameraAngle} • $motionLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite
                        )
                    }
                }
            }

            // Storyboard Beat Details
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (scene.narrationText.isNotBlank()) {
                    Text(
                        text = scene.narrationText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ObsidianBlack,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showSubtitles && firstCueText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftSkyTint,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ClosedCaption,
                                contentDescription = null,
                                tint = StudioBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = firstCueText,
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarmGoldTint
                    ) {
                        Text(
                            text = scene.mood,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBlack,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onEditScene,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("storyboard_edit_scene_${shotNumber - 1}")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isHindi) "बदलें" else "Edit Shot", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
