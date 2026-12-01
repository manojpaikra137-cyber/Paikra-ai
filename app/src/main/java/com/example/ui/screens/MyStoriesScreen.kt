package com.example.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.CreationMode
import com.example.ai.StoryContentLanguage
import com.example.ai.VideoStyle
import com.example.data.local.StoryGalleryItem
import com.example.data.local.StoryTranscriptEntity
import com.example.localization.AppLanguage
import com.example.ui.GalleryShareUiState
import com.example.ui.components.StoryTranscriptCard
import com.example.ui.components.TranscriptReaderDialog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.WarmGoldTint
import java.io.File

private enum class StoryGalleryFilter(val labelEn: String, val labelHi: String) {
    ALL("All", "सभी"),
    MORAL("Moral Stories", "नैतिक कहानियाँ"),
    HINDI("Hindi", "हिन्दी"),
    ENGLISH("English", "अंग्रेज़ी"),
    MP4_READY("MP4 Ready", "MP4 तैयार")
}

private enum class GallerySectionTab(val labelEn: String, val labelHi: String) {
    VIDEO_STORIES("Stories", "कहानियाँ"),
    TRANSCRIPTS("Transcripts", "ट्रांसक्रिप्ट")
}

@Composable
fun MyStoriesScreen(
    appLanguage: AppLanguage,
    stories: List<StoryGalleryItem>,
    transcripts: List<StoryTranscriptEntity>,
    activeProjectId: Long?,
    galleryShareState: GalleryShareUiState,
    isSpeaking: Boolean,
    onOpenInStoryReader: (Long) -> Unit,
    onOpenInEditor: (Long) -> Unit,
    onExportAndShareStory: (StoryGalleryItem) -> Unit,
    onCancelShareExport: () -> Unit,
    onShareLaunched: () -> Unit,
    onRenameStory: (Long, String) -> Unit,
    onDeleteStory: (Long) -> Unit,
    onDeleteTranscript: (Long) -> Unit,
    onListenTranscript: (String, String) -> Unit,
    onStopVoice: () -> Unit,
    onCreateMoralStory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHi = appLanguage == AppLanguage.HINDI
    var activeTab by remember { mutableStateOf(GallerySectionTab.VIDEO_STORIES) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(StoryGalleryFilter.ALL) }
    var renameTarget by remember { mutableStateOf<StoryGalleryItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<StoryGalleryItem?>(null) }
    var selectedTranscript by remember { mutableStateOf<StoryTranscriptEntity?>(null) }
    var deleteTranscriptTarget by remember { mutableStateOf<StoryTranscriptEntity?>(null) }
    var shareIntentError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(galleryShareState) {
        if (galleryShareState is GalleryShareUiState.ReadyToShare) {
            val launched = launchVideoShareIntent(
                context = context,
                mp4Path = galleryShareState.mp4Path,
                title = galleryShareState.title,
                moralLesson = galleryShareState.moralLesson,
                chooserTitle = if (isHi) "कहानी वीडियो शेयर करें" else "Share Story Video"
            )
            if (!launched) {
                shareIntentError = if (isHi) {
                    "वीडियो शेयर करने के लिए कोई संगत ऐप नहीं मिला।"
                } else {
                    "Could not open share sheet for this MP4 video."
                }
            }
            onShareLaunched()
        }
    }

    val filteredStories = remember(stories, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        stories.filter { item ->
            val matchesFilter = when (selectedFilter) {
                StoryGalleryFilter.ALL -> true
                StoryGalleryFilter.MORAL -> item.creationMode == CreationMode.MORAL_STORY.name
                StoryGalleryFilter.HINDI -> item.contentLanguage == StoryContentLanguage.HINDI.name ||
                    item.contentLanguage == StoryContentLanguage.BILINGUAL.name
                StoryGalleryFilter.ENGLISH -> item.contentLanguage == StoryContentLanguage.ENGLISH.name ||
                    item.contentLanguage == StoryContentLanguage.BILINGUAL.name
                StoryGalleryFilter.MP4_READY -> !item.exportedMp4Path.isNullOrBlank() && File(item.exportedMp4Path).exists()
            }
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.topic.lowercase().contains(q) ||
                item.moralLesson.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val filteredTranscripts = remember(transcripts, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        transcripts.filter { item ->
            val matchesFilter = when (selectedFilter) {
                StoryGalleryFilter.ALL, StoryGalleryFilter.MORAL, StoryGalleryFilter.MP4_READY -> true
                StoryGalleryFilter.HINDI -> item.contentLanguage == StoryContentLanguage.HINDI.name ||
                    item.contentLanguage == StoryContentLanguage.BILINGUAL.name
                StoryGalleryFilter.ENGLISH -> item.contentLanguage == StoryContentLanguage.ENGLISH.name ||
                    item.contentLanguage == StoryContentLanguage.BILINGUAL.name
            }
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.topic.lowercase().contains(q) ||
                item.moralLesson.lowercase().contains(q) ||
                item.fullTranscript.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val existingProjectIds = remember(stories) { stories.map { it.id }.toSet() }

    val mp4Count = remember(stories) {
        stories.count { !it.exportedMp4Path.isNullOrBlank() && File(it.exportedMp4Path).exists() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val columns = if (maxWidth >= 600.dp) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .testTag("my_stories_grid"),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(columns) }) {
                MyStoriesHeroHeader(
                    isHi = isHi,
                    totalCount = stories.size,
                    mp4Count = mp4Count,
                    transcriptCount = transcripts.size,
                    onCreateClick = onCreateMoralStory
                )
            }

            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GallerySectionTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val countSuffix = if (tab == GallerySectionTab.VIDEO_STORIES) {
                            "(${stories.size})"
                        } else {
                            "(${transcripts.size})"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ObsidianBlack else PureWhite,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ImperialGold else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeTab = tab }
                                .testTag("gallery_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "${if (isHi) tab.labelHi else tab.labelEn} $countSuffix",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) ChampagneGold else RoyalNavy
                                )
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = if (isHi) "शीर्षक, विषय या नैतिक शिक्षा खोजें..."
                                else "Search stories by title, topic, or moral..."
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = if (isHi) "खोजें" else "Search",
                                tint = StudioBlue
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("my_stories_clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = if (isHi) "खोज साफ़ करें" else "Clear search"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PureWhite,
                            unfocusedContainerColor = PureWhite,
                            focusedBorderColor = StudioBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_stories_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StoryGalleryFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = if (isHi) filter.labelHi else filter.labelEn,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ObsidianBlack,
                                    selectedLabelColor = ChampagneGold,
                                    containerColor = PureWhite,
                                    labelColor = RoyalNavy
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = ImperialGold
                                ),
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (activeTab == GallerySectionTab.VIDEO_STORIES) {
                if (filteredStories.isEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        EmptyStoriesGalleryCard(
                            isHi = isHi,
                            hasAnyStories = stories.isNotEmpty(),
                            onResetFilters = {
                                searchQuery = ""
                                selectedFilter = StoryGalleryFilter.ALL
                            },
                            onCreateMoralStory = onCreateMoralStory
                        )
                    }
                } else {
                    items(
                        items = filteredStories,
                        key = { "story_${it.id}" }
                    ) { item ->
                        StoryGalleryCard(
                            item = item,
                            isHi = isHi,
                            isActive = item.id == activeProjectId,
                            isExportingThis = (galleryShareState as? GalleryShareUiState.PreparingFrames)?.projectId == item.id ||
                                (galleryShareState as? GalleryShareUiState.ExportingMp4)?.projectId == item.id,
                            onReadStory = { onOpenInStoryReader(item.id) },
                            onOpenEditor = { onOpenInEditor(item.id) },
                            onShareStory = { onExportAndShareStory(item) },
                            onRequestRename = {
                                renameTarget = item
                                renameText = item.title
                            },
                            onRequestDelete = { deleteTarget = item }
                        )
                    }
                }
            } else {
                if (filteredTranscripts.isEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        EmptyStoriesGalleryCard(
                            isHi = isHi,
                            hasAnyStories = transcripts.isNotEmpty(),
                            onResetFilters = {
                                searchQuery = ""
                                selectedFilter = StoryGalleryFilter.ALL
                            },
                            onCreateMoralStory = onCreateMoralStory
                        )
                    }
                } else {
                    items(
                        items = filteredTranscripts,
                        key = { "transcript_${it.id}" }
                    ) { transcript ->
                        StoryTranscriptCard(
                            transcript = transcript,
                            isHi = isHi,
                            hasLinkedProject = transcript.projectId in existingProjectIds,
                            onReadTranscript = { selectedTranscript = transcript },
                            onOpenLinkedProject = { onOpenInEditor(transcript.projectId) },
                            onDeleteTranscript = { deleteTranscriptTarget = transcript }
                        )
                    }
                }
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = PureWhite,
            title = {
                Text(
                    text = if (isHi) "कहानी का नाम बदलें" else "Rename Story",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalNavy
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isHi) "अपनी सेव की गई कहानी के लिए नया शीर्षक लिखें।"
                        else "Enter a new title for this saved story.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        label = {
                            Text(if (isHi) "कहानी का शीर्षक" else "Story Title")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_story_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameStory(target.id, renameText)
                        renameTarget = null
                    },
                    enabled = renameText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianBlack,
                        contentColor = ChampagneGold
                    ),
                    modifier = Modifier.testTag("confirm_rename_story_button")
                ) {
                    Text(if (isHi) "सेव करें" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameTarget = null },
                    modifier = Modifier.testTag("cancel_rename_story_button")
                ) {
                    Text(if (isHi) "रद्द करें" else "Cancel")
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PureWhite,
            title = {
                Text(
                    text = if (isHi) "कहानी हटाएं?" else "Delete Story?",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalNavy
                )
            },
            text = {
                Text(
                    text = if (isHi) {
                        "\"${target.title}\" और इसके सभी दृश्य व पात्र स्थायी रूप से हटा दिए जाएंगे।"
                    } else {
                        "\"${target.title}\" along with its scenes and characters will be permanently deleted from your library."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStory(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonError,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.testTag("confirm_delete_story_button")
                ) {
                    Text(if (isHi) "हटाएं" else "Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier.testTag("cancel_delete_story_button")
                ) {
                    Text(if (isHi) "रद्द करें" else "Cancel")
                }
            }
        )
    }

    when (galleryShareState) {
        is GalleryShareUiState.PreparingFrames -> {
            val total = galleryShareState.total.coerceAtLeast(1)
            val fraction = (galleryShareState.completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            AlertDialog(
                onDismissRequest = {},
                containerColor = ObsidianBlack,
                title = {
                    Text(
                        text = if (isHi) "वीडियो तैयार हो रहा है" else "Preparing Story Video",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneGold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = galleryShareState.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isHi) {
                                "दृश्य फ्रेम बनाए जा रहे हैं (${galleryShareState.completed}/${galleryShareState.total})..."
                            } else {
                                "Synthesizing scene frames (${galleryShareState.completed}/${galleryShareState.total})..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChampagneGold
                        )
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = ImperialGold,
                            trackColor = PureWhite.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = onCancelShareExport,
                        modifier = Modifier.testTag("cancel_gallery_share_export_button")
                    ) {
                        Text(if (isHi) "रद्द करें" else "Cancel", color = PureWhite)
                    }
                }
            )
        }
        is GalleryShareUiState.ExportingMp4 -> {
            val percent = (galleryShareState.progress * 100f).toInt().coerceIn(0, 100)
            AlertDialog(
                onDismissRequest = {},
                containerColor = ObsidianBlack,
                title = {
                    Text(
                        text = if (isHi) "MP4 एक्सपोर्ट हो रहा है" else "Exporting MP4 Video",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneGold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = galleryShareState.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isHi) {
                                "720p H.264 MP4 एनकोड हो रहा है ($percent%)..."
                            } else {
                                "Encoding 720p H.264 MP4 ($percent%)..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChampagneGold
                        )
                        LinearProgressIndicator(
                            progress = { galleryShareState.progress.coerceIn(0f, 1f) },
                            color = ImperialGold,
                            trackColor = PureWhite.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = onCancelShareExport,
                        modifier = Modifier.testTag("cancel_gallery_share_export_button")
                    ) {
                        Text(if (isHi) "रद्द करें" else "Cancel", color = PureWhite)
                    }
                }
            )
        }
        is GalleryShareUiState.Error -> {
            val failedStory = stories.firstOrNull { it.id == galleryShareState.projectId }
            AlertDialog(
                onDismissRequest = onCancelShareExport,
                containerColor = PureWhite,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = CrimsonError
                    )
                },
                title = {
                    Text(
                        text = if (isHi) "वीडियो एक्सपोर्ट विफल" else "Video Export Failed",
                        style = MaterialTheme.typography.titleLarge,
                        color = RoyalNavy
                    )
                },
                text = {
                    Text(
                        text = galleryShareState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onCancelShareExport()
                            onOpenInEditor(galleryShareState.projectId)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalNavy,
                            contentColor = ChampagneGold
                        ),
                        modifier = Modifier.testTag("share_error_open_editor_button")
                    ) {
                        Text(if (isHi) "एडिटर खोलें" else "Open Editor")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (failedStory != null) {
                            TextButton(
                                onClick = {
                                    launchTextStoryShareIntent(
                                        context = context,
                                        title = failedStory.title,
                                        moralLesson = failedStory.moralLesson,
                                        chooserTitle = if (isHi) "कहानी टेक्स्ट शेयर करें" else "Share Story Text"
                                    )
                                    onCancelShareExport()
                                },
                                modifier = Modifier.testTag("share_story_text_fallback_button")
                            ) {
                                Text(if (isHi) "टेक्स्ट शेयर करें" else "Share Text", color = StudioBlue)
                            }
                        }
                        TextButton(onClick = onCancelShareExport) {
                            Text(if (isHi) "बंद करें" else "Close")
                        }
                    }
                }
            )
        }
        else -> Unit
    }

    shareIntentError?.let { msg ->
        AlertDialog(
            onDismissRequest = { shareIntentError = null },
            containerColor = PureWhite,
            title = {
                Text(
                    text = if (isHi) "शेयर सूचना" else "Share Notice",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalNavy
                )
            },
            text = {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { shareIntentError = null }) {
                    Text(if (isHi) "ठीक है" else "OK")
                }
            }
        )
    }

    selectedTranscript?.let { transcript ->
        TranscriptReaderDialog(
            transcript = transcript,
            isHi = isHi,
            isSpeaking = isSpeaking,
            hasLinkedProject = transcript.projectId in existingProjectIds,
            onListen = onListenTranscript,
            onStopVoice = onStopVoice,
            onOpenLinkedProject = { onOpenInEditor(transcript.projectId) },
            onDismiss = {
                if (isSpeaking) onStopVoice()
                selectedTranscript = null
            }
        )
    }

    deleteTranscriptTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTranscriptTarget = null },
            containerColor = PureWhite,
            title = {
                Text(
                    text = if (isHi) "ट्रांसक्रिप्ट हटाएं?" else "Delete Transcript?",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalNavy
                )
            },
            text = {
                Text(
                    text = if (isHi) {
                        "\"${target.title}\" का सेव किया गया ट्रांसक्रिप्ट स्थानीय Room डेटाबेस से हट जाएगा।"
                    } else {
                        "The saved Room transcript for \"${target.title}\" will be permanently removed."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTranscript(target.id)
                        deleteTranscriptTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonError,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.testTag("confirm_delete_transcript_button")
                ) {
                    Text(if (isHi) "हटाएं" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTranscriptTarget = null }) {
                    Text(if (isHi) "रद्द करें" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun MyStoriesHeroHeader(
    isHi: Boolean,
    totalCount: Int,
    mp4Count: Int,
    transcriptCount: Int,
    onCreateClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.dp, ImperialGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(ObsidianBlack, RoyalNavy.copy(alpha = 0.92f), ObsidianBlack)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarmGoldTint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CollectionsBookmark,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isHi) "मेरी कहानियों की गैलरी" else "My Stories Gallery",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            Text(
                                text = if (isHi) "Room डेटाबेस में सुरक्षित आपकी सभी AI कहानियाँ"
                                else "Your saved AI moral stories & video reels",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Button(
                        onClick = onCreateClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("my_stories_new_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isHi) "नई कहानी" else "New Story",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GalleryStatChip(
                        label = if (isHi) "कहानियाँ" else "Stories",
                        value = totalCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    GalleryStatChip(
                        label = if (isHi) "ट्रांसक्रिप्ट" else "Transcripts",
                        value = transcriptCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    GalleryStatChip(
                        label = if (isHi) "MP4" else "MP4",
                        value = mp4Count.toString(),
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PureWhite.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite.copy(alpha = 0.82f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ChampagneGold
            )
        }
    }
}

@Composable
private fun StoryGalleryCard(
    item: StoryGalleryItem,
    isHi: Boolean,
    isActive: Boolean,
    isExportingThis: Boolean,
    onReadStory: () -> Unit,
    onOpenEditor: () -> Unit,
    onShareStory: () -> Unit,
    onRequestRename: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val style = remember(item.style) {
        runCatching { VideoStyle.valueOf(item.style) }.getOrDefault(VideoStyle.CARTOON_3D)
    }
    val mode = remember(item.creationMode) {
        runCatching { CreationMode.valueOf(item.creationMode) }.getOrDefault(CreationMode.MORAL_STORY)
    }
    val lang = remember(item.contentLanguage) {
        runCatching { StoryContentLanguage.valueOf(item.contentLanguage) }.getOrDefault(StoryContentLanguage.ENGLISH)
    }
    val hasCoverFile = remember(item.coverFramePath) {
        !item.coverFramePath.isNullOrBlank() && File(item.coverFramePath).exists()
    }
    val hasMp4 = remember(item.exportedMp4Path) {
        !item.exportedMp4Path.isNullOrBlank() && File(item.exportedMp4Path).exists()
    }
    val relativeDate = remember(item.updatedAt) {
        DateUtils.getRelativeTimeSpanString(
            item.updatedAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onReadStory)
            .testTag("story_gallery_card_${item.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) ImperialGold else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // 16:9 Cover Visual
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ObsidianBlack)
            ) {
                if (hasCoverFile) {
                    AsyncImage(
                        model = File(item.coverFramePath!!),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val fallbackRes = if (style == VideoStyle.REALISTIC) {
                        R.drawable.img_style_realistic
                    } else {
                        R.drawable.img_style_3d_cartoon
                    }
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    ObsidianBlack.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                // Top badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianBlack.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = if (isHi) style.labelHi else style.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioBlue.copy(alpha = 0.90f)
                        ) {
                            Text(
                                text = if (isHi) lang.labelHi else lang.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (hasMp4) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldSuccess
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "MP4",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                            }
                        }
                    }
                }

                // Bottom scene count & date bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .align(Alignment.BottomStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBlack.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = if (isHi) "${mode.labelHi} • ${item.sceneCount} दृश्य"
                            else "${mode.labelEn} • ${item.sceneCount} scenes",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = relativeDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.9f)
                    )
                }
            }

            // Story Details & Actions
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RoyalNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.topic.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.topic,
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRequestRename,
                            modifier = Modifier.testTag("rename_story_button_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = if (isHi) "नाम बदलें" else "Rename story",
                                tint = RoyalNavy
                            )
                        }
                        IconButton(
                            onClick = onRequestDelete,
                            modifier = Modifier.testTag("delete_story_button_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = if (isHi) "कहानी हटाएं" else "Delete story",
                                tint = CrimsonError
                            )
                        }
                    }
                }

                if (item.moralLesson.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarmGoldTint.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.moralLesson,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReadStory,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DeepSapphire),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_story_reader_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = DeepSapphire,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHi) "कहानी पढ़ें" else "Read Story",
                            color = DeepSapphire,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onOpenEditor,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianBlack,
                            contentColor = ChampagneGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_story_editor_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHi) "वीडियो एडिटर" else "Video Editor",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Button(
                    onClick = onShareStory,
                    enabled = !isExportingThis,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasMp4) StudioBlue else RoyalNavy,
                        contentColor = if (hasMp4) PureWhite else ChampagneGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("share_story_button_${item.id}")
                ) {
                    if (isExportingThis) {
                        CircularProgressIndicator(
                            color = ChampagneGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHi) "तैयार हो रहा है..." else "Preparing MP4...",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isHi) "वीडियो शेयर करें" else "Share story video",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                hasMp4 && isHi -> "MP4 वीडियो शेयर करें"
                                hasMp4 -> "Share MP4 Video"
                                isHi -> "वीडियो एक्सपोर्ट व शेयर करें"
                                else -> "Export & Share Video"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStoriesGalleryCard(
    isHi: Boolean,
    hasAnyStories: Boolean,
    onResetFilters: () -> Unit,
    onCreateMoralStory: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SoftSkyTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = StudioBlue,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = when {
                    hasAnyStories && isHi -> "कोई मेल खाती कहानी नहीं मिली"
                    hasAnyStories -> "No Matching Stories Found"
                    isHi -> "आपकी कहानी गैलरी खाली है"
                    else -> "Your Story Gallery is Empty"
                },
                style = MaterialTheme.typography.titleMedium,
                color = RoyalNavy
            )
            Text(
                text = when {
                    hasAnyStories && isHi -> "दूसरा खोज शब्द या फ़िल्टर चुनकर देखें।"
                    hasAnyStories -> "Try clearing your search or choosing a different filter."
                    isHi -> "AI से अपनी पहली नैतिक कहानी बनाएं — वह यहाँ अपने आप सेव हो जाएगी।"
                    else -> "Generate your first AI moral story in Hindi or English — it saves automatically here."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (hasAnyStories) {
                OutlinedButton(
                    onClick = onResetFilters,
                    modifier = Modifier.testTag("reset_my_stories_filters_button")
                ) {
                    Text(if (isHi) "फ़िल्टर रीसेट करें" else "Reset Filters")
                }
            } else {
                Button(
                    onClick = onCreateMoralStory,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_my_stories_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isHi) "नैतिक कहानी बनाएं" else "Generate Moral Story",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun launchVideoShareIntent(
    context: Context,
    mp4Path: String,
    title: String,
    moralLesson: String,
    chooserTitle: String
): Boolean {
    val file = File(mp4Path)
    if (!file.exists() || file.length() == 0L) return false
    return runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val caption = buildString {
            append(title)
            if (moralLesson.isNotBlank()) {
                append("\n\n")
                append(moralLesson)
            }
            append("\n\nCreated with PAIKRA AI")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(context.contentResolver, title, uri)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        true
    }.getOrDefault(false)
}

private fun launchTextStoryShareIntent(
    context: Context,
    title: String,
    moralLesson: String,
    chooserTitle: String
) {
    runCatching {
        val text = buildString {
            append(title)
            if (moralLesson.isNotBlank()) {
                append("\n\n")
                append(moralLesson)
            }
            append("\n\nCreated with PAIKRA AI")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
