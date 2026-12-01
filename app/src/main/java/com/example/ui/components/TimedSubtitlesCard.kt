package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.UiStrings
import com.example.media.TimedSubtitleEngine
import com.example.media.TimelineSubtitleCue
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.WarmGoldTint
import kotlinx.coroutines.delay

@Composable
fun TimedSubtitlesCard(
    timelineCues: List<TimelineSubtitleCue>,
    activeSceneId: Long?,
    activeSceneTimeMs: Long,
    showSubtitles: Boolean,
    appLanguage: AppLanguage,
    strings: UiStrings,
    syncMessage: String?,
    onSyncFromTranscript: () -> Unit,
    onCueClick: (TimelineSubtitleCue) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var copiedSrt by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val activeGlobalIndex = remember(timelineCues, activeSceneId, activeSceneTimeMs) {
        timelineCues.firstOrNull { cue ->
            cue.sceneId == activeSceneId && activeSceneTimeMs in cue.sceneStartMs until cue.sceneEndMs
        }?.globalIndex
            ?: timelineCues.lastOrNull { it.sceneId == activeSceneId && activeSceneTimeMs >= it.sceneEndMs }?.globalIndex
            ?: timelineCues.firstOrNull { it.sceneId == activeSceneId }?.globalIndex
    }

    LaunchedEffect(activeGlobalIndex) {
        val idx = activeGlobalIndex ?: return@LaunchedEffect
        val itemPos = timelineCues.indexOfFirst { it.globalIndex == idx }
        if (itemPos >= 0) {
            listState.animateScrollToItem(itemPos)
        }
    }

    LaunchedEffect(copiedSrt) {
        if (copiedSrt) {
            delay(2000L)
            copiedSrt = false
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timed_subtitles_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ClosedCaption,
                            contentDescription = null,
                            tint = ImperialGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.timedSubtitlesTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val countText = if (appLanguage == AppLanguage.HINDI) {
                            "${timelineCues.size} टाइम्ड क्यू • ${if (showSubtitles) "वीडियो पर सक्रिय" else "सबटायटल बंद"}"
                        } else {
                            "${timelineCues.size} timed cues • ${if (showSubtitles) "Active on video" else "Hidden"}"
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showSubtitles) StudioBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSyncFromTranscript,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sync_timed_subtitles_button")
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.syncSubtitlesBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        val srt = TimedSubtitleEngine.formatSrt(timelineCues)
                        if (srt.isNotBlank()) {
                            clipboard.setText(AnnotatedString(srt))
                            copiedSrt = true
                        }
                    },
                    enabled = timelineCues.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (copiedSrt) EmeraldSuccess else RoyalNavy
                    ),
                    modifier = Modifier.testTag("copy_srt_button")
                ) {
                    Icon(
                        imageVector = if (copiedSrt) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (copiedSrt) {
                            if (appLanguage == AppLanguage.HINDI) "कॉपी हुआ" else "Copied"
                        } else {
                            strings.copySrtBtn
                        }
                    )
                }
            }

            AnimatedVisibility(visible = !syncMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldSuccess.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismissMessage() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = syncMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalNavy
                        )
                    }
                }
            }

            if (timelineCues.isEmpty()) {
                Text(
                    text = if (appLanguage == AppLanguage.HINDI) {
                        "टाइम्ड सबटायटल बनाने के लिए दृश्यों में कहानी की नैरेशन जोड़ें।"
                    } else {
                        "Add story narration in scenes to automatically generate timed subtitle cues."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(timelineCues, key = { it.globalIndex }) { cue ->
                        val isActive = cue.globalIndex == activeGlobalIndex
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) ObsidianBlack else SoftSkyTint,
                            border = BorderStroke(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) ImperialGold else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .width(216.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onCueClick(cue) }
                                .testTag("timed_cue_card_${cue.globalIndex}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isActive) ImperialGold.copy(alpha = 0.22f) else WarmGoldTint
                                    ) {
                                        Text(
                                            text = "${TimedSubtitleEngine.formatTimestampShort(cue.globalStartMs)} → ${TimedSubtitleEngine.formatTimestampShort(cue.globalEndMs)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isActive) ChampagneGold else RoyalNavy,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "S${cue.sceneOrderIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) ImperialGold else StudioBlue
                                    )
                                }
                                Text(
                                    text = cue.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isActive) PureWhite else RoyalNavy,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
