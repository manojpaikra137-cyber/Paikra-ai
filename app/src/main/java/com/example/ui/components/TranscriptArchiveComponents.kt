package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.StoryContentLanguage
import com.example.ai.StoryMood
import com.example.ai.VideoStyle
import com.example.data.local.StoryTranscriptEntity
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

@Composable
fun StoryTranscriptCard(
    transcript: StoryTranscriptEntity,
    isHi: Boolean,
    hasLinkedProject: Boolean,
    onReadTranscript: () -> Unit,
    onOpenLinkedProject: () -> Unit,
    onDeleteTranscript: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = remember(transcript.style) {
        runCatching { VideoStyle.valueOf(transcript.style) }.getOrDefault(VideoStyle.CARTOON_3D)
    }
    val lang = remember(transcript.contentLanguage) {
        runCatching { StoryContentLanguage.valueOf(transcript.contentLanguage) }.getOrDefault(StoryContentLanguage.ENGLISH)
    }
    val mood = remember(transcript.mood) {
        runCatching { StoryMood.valueOf(transcript.mood) }.getOrDefault(StoryMood.HAPPY)
    }
    val relativeTime = remember(transcript.createdAt) {
        DateUtils.getRelativeTimeSpanString(
            transcript.createdAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onReadTranscript)
            .testTag("transcript_card_${transcript.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBlack,
                        border = BorderStroke(1.dp, ImperialGold)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = transcript.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RoyalNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$relativeTime • ${transcript.sceneCount} ${if (isHi) "दृश्य" else "scenes"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteTranscript,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_transcript_button_${transcript.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = if (isHi) "ट्रांसक्रिप्ट हटाएं" else "Delete transcript",
                        tint = CrimsonError
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = ObsidianBlack) {
                    Text(
                        text = if (isHi) lang.labelHi else lang.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftSkyTint) {
                    Text(
                        text = if (isHi) mood.labelHi else mood.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = WarmGoldTint) {
                    Text(
                        text = if (isHi) style.labelHi else style.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianBlack,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (transcript.moralLesson.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmGoldTint.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = transcript.moralLesson,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalNavy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = transcript.fullTranscript,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReadTranscript,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DeepSapphire),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("view_transcript_button_${transcript.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = DeepSapphire,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isHi) "पूरा पढ़ें" else "Read Transcript",
                        color = DeepSapphire,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (hasLinkedProject) {
                    Button(
                        onClick = onOpenLinkedProject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianBlack,
                            contentColor = ChampagneGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("open_transcript_project_button_${transcript.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHi) "एडिटर खोलें" else "Open Editor",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TranscriptReaderDialog(
    transcript: StoryTranscriptEntity,
    isHi: Boolean,
    isSpeaking: Boolean,
    hasLinkedProject: Boolean,
    onListen: (String, String) -> Unit,
    onStopVoice: () -> Unit,
    onOpenLinkedProject: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var copiedFeedback by remember(transcript.id) { mutableStateOf(false) }
    val voiceLang = if (transcript.contentLanguage == StoryContentLanguage.ENGLISH.name) "en" else "hi"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Column {
                Text(
                    text = transcript.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalNavy
                )
                if (transcript.topic.isNotBlank()) {
                    Text(
                        text = transcript.topic,
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioBlue
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isSpeaking) {
                                onStopVoice()
                            } else {
                                onListen(transcript.fullTranscript, voiceLang)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("listen_transcript_button")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSpeaking) {
                                if (isHi) "रोकें" else "Stop"
                            } else {
                                if (isHi) "सुनें" else "Listen"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText(transcript.title, transcript.fullTranscript))
                            copiedFeedback = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_transcript_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (copiedFeedback) {
                                if (isHi) "कॉपी हो गया" else "Copied"
                            } else {
                                if (isHi) "कॉपी करें" else "Copy"
                            },
                            color = if (copiedFeedback) EmeraldSuccess else RoyalNavy
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftSkyTint.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = transcript.fullTranscript,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ObsidianBlack,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (hasLinkedProject) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenLinkedProject()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianBlack,
                        contentColor = ChampagneGold
                    ),
                    modifier = Modifier.testTag("dialog_open_transcript_editor_button")
                ) {
                    Text(if (isHi) "एडिटर खोलें" else "Open Editor")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(if (isHi) "बंद करें" else "Close")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = {
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, transcript.title)
                                putExtra(Intent.EXTRA_TEXT, transcript.fullTranscript)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    sendIntent,
                                    if (isHi) "कहानी ट्रांसक्रिप्ट शेयर करें" else "Share Story Transcript"
                                )
                            )
                        }
                    },
                    modifier = Modifier.testTag("share_transcript_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isHi) "शेयर" else "Share")
                }
                if (hasLinkedProject) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isHi) "बंद करें" else "Close")
                    }
                }
            }
        }
    )
}
