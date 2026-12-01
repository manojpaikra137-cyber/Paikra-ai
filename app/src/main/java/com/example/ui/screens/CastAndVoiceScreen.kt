package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.VideoStyle
import com.example.ai.VoicePersona
import com.example.data.local.CharacterLockEntity
import com.example.data.local.SavedCharacterEntity
import com.example.data.local.VideoProjectEntity
import com.example.localization.AppLanguage
import com.example.localization.UiStrings
import com.example.ui.CharacterPanelUiState
import com.example.ui.VoiceUiState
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
import com.example.ui.theme.WarmGoldTint
import java.io.File

@Composable
fun CastAndVoiceScreen(
    strings: UiStrings,
    appLanguage: AppLanguage,
    activeProject: VideoProjectEntity?,
    projectCharacters: List<CharacterLockEntity>,
    savedCharacters: List<SavedCharacterEntity>,
    characterPanelState: CharacterPanelUiState,
    voiceState: VoiceUiState,
    onUpdateDraft: (name: String?, role: String?, dna: String?, outfit: String?, style: VideoStyle?) -> Unit,
    onUploadAndAnalyzeCharacterVisual: (Uri) -> Unit,
    onGenerateBaseCharacterVisual: () -> Unit,
    onSaveCharacterConsistencyProfile: () -> Unit,
    onClearDraft: () -> Unit,
    onLoadSavedCharacter: (SavedCharacterEntity) -> Unit,
    onToggleSavedInjection: (SavedCharacterEntity) -> Unit,
    onDeleteSavedCharacter: (Long) -> Unit,
    onToggleProjectCharacterLock: (CharacterLockEntity) -> Unit,
    onPromoteProjectCharacter: (CharacterLockEntity) -> Unit,
    onAttachPhotoToProjectCharacter: (CharacterLockEntity, Uri) -> Unit,
    onGenerateVisualForProjectCharacter: (CharacterLockEntity) -> Unit,
    onAddProjectCharacter: (name: String, role: String, visualDna: String, outfit: String) -> Unit,
    onSetVoiceLanguage: (String) -> Unit,
    onSelectPersona: (VoicePersona) -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onStopVoice: () -> Unit,
    onSynthesizeAllScenes: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var projectPhotoTarget by remember { mutableStateOf<CharacterLockEntity?>(null) }

    val draftPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) onUploadAndAnalyzeCharacterVisual(uri)
        }
    )

    val projectCharPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val target = projectPhotoTarget
            if (uri != null && target != null) {
                onAttachPhotoToProjectCharacter(target, uri)
            }
            projectPhotoTarget = null
        }
    )

    var sampleScript by remember(voiceState.languageCode) {
        mutableStateOf(
            if (voiceState.languageCode == "hi") {
                "नमस्कार! पैकरा AI स्टूडियो में आपका स्वागत है। सच्चाई और ईमानदारी हमेशा जीतती है।"
            } else {
                "Welcome to PAIKRA AI Studio. Every great moral story begins with kindness and courage."
            }
        )
    }

    val isHindiUi = appLanguage == AppLanguage.HINDI
    val activeInjected = savedCharacters.filter { it.injectInFutureScenes }
    val injectedPreviewText = activeInjected.joinToString(" | ") { c ->
        "${c.name} (${c.role}): ${c.visualDna}, ${c.outfitAndColors}"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp)) {
                Text(
                    text = if (isHindiUi) "कैरेक्टर कंसिस्टेंसी और आवाज़" else "Character Consistency & Voice",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RoyalNavy
                )
            }
        }

        // Character Consistency Builder Panel (Upload or Generate Base Visual + Save for Future Scene Prompts)
        item {
            CharacterConsistencyBuilderCard(
                isHindiUi = isHindiUi,
                state = characterPanelState,
                onUploadPhotoClick = {
                    draftPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onGenerateVisualClick = onGenerateBaseCharacterVisual,
                onUpdateDraft = onUpdateDraft,
                onSaveClick = onSaveCharacterConsistencyProfile,
                onClearDraft = onClearDraft,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        // Saved Characters Vault + Active Prompt Injection Preview
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHindiUi) "सेव किए गए कंसिस्टेंसी पात्र (${savedCharacters.size})" else "Saved Consistency Profiles (${savedCharacters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalNavy
                        )
                        Surface(shape = RoundedCornerShape(10.dp), color = WarmGoldTint) {
                            Text(
                                text = "${activeInjected.size} Active",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianBlack,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (savedCharacters.isEmpty()) {
                        Text(
                            text = if (isHindiUi)
                                "ऊपर से बेस कैरेक्टर विज़ुअल अपलोड या जनरेट करें और भविष्य के दृश्यों में स्वतः उपयोग के लिए सेव करें।"
                            else
                                "Upload or generate a base character visual above and save its description to auto-inject into future stories and scene prompts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.dp, ImperialGold)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (isHindiUi) "भविष्य के सीन प्रॉम्प्ट में इंजेक्ट होने वाला विवरण" else "INJECTED INTO FUTURE SCENE PROMPTS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = injectedPreviewText.ifBlank {
                                        if (isHindiUi) "कोई पात्र सक्रिय नहीं है (टॉगल चालू करें)।" else "No saved characters toggled active."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite.copy(alpha = 0.88f),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (savedCharacters.isNotEmpty()) {
            items(savedCharacters, key = { "saved_${it.id}" }) { saved ->
                SavedCharacterCard(
                    saved = saved,
                    isHindiUi = isHindiUi,
                    onEdit = { onLoadSavedCharacter(saved) },
                    onToggleInject = { onToggleSavedInjection(saved) },
                    onDelete = { onDeleteSavedCharacter(saved.id) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        // Current Project Cast Locks (when a project is open)
        if (activeProject != null) {
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.characterLockTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalNavy
                                )
                                Text(
                                    text = activeProject.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioBlue
                                )
                            }
                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("add_character_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.addCharacterBtn)
                            }
                        }
                    }
                }
            }

            items(projectCharacters, key = { "proj_${it.id}" }) { character ->
                ProjectCharacterLockCard(
                    character = character,
                    strings = strings,
                    isBusy = characterPanelState.isGeneratingPortrait,
                    onToggle = { onToggleProjectCharacterLock(character) },
                    onPromoteToVault = { onPromoteProjectCharacter(character) },
                    onPickPhoto = {
                        projectPhotoTarget = character
                        projectCharPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onGenerateVisual = { onGenerateVisualForProjectCharacter(character) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        // Hindi & English AI Voice Studio
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, ImperialGold)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SoftSkyTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = StudioBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.voiceStudioTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalNavy
                            )
                            Text(
                                text = strings.voiceStudioDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.voiceLanguageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = voiceState.languageCode == "hi",
                            onClick = { onSetVoiceLanguage("hi") },
                            label = { Text("हिन्दी (hi-IN)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = ChampagneGold
                            ),
                            modifier = Modifier.testTag("voice_lang_hi")
                        )
                        FilterChip(
                            selected = voiceState.languageCode == "en",
                            onClick = { onSetVoiceLanguage("en") },
                            label = { Text("English (en-US)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = ChampagneGold
                            ),
                            modifier = Modifier.testTag("voice_lang_en")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.voicePersonaLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoicePersona.entries.forEach { persona ->
                            FilterChip(
                                selected = voiceState.persona == persona,
                                onClick = { onSelectPersona(persona) },
                                label = {
                                    Text(if (appLanguage == AppLanguage.HINDI) persona.labelHi else persona.labelEn)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioBlue,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.testTag("voice_persona_${persona.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.pitchLabel}: ${"%.2f".format(voiceState.pitch)}", style = MaterialTheme.typography.labelLarge)
                        Text("${strings.speedLabel}: ${"%.2f".format(voiceState.rate)}x", style = MaterialTheme.typography.labelLarge)
                    }
                    Slider(
                        value = voiceState.pitch,
                        onValueChange = onPitchChange,
                        valueRange = 0.7f..1.35f,
                        colors = SliderDefaults.colors(thumbColor = ImperialGold, activeTrackColor = RoyalNavy)
                    )
                    Slider(
                        value = voiceState.rate,
                        onValueChange = onRateChange,
                        valueRange = 0.7f..1.35f,
                        colors = SliderDefaults.colors(thumbColor = ImperialGold, activeTrackColor = StudioBlue)
                    )

                    OutlinedTextField(
                        value = sampleScript,
                        onValueChange = { sampleScript = it },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_sample_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (voiceState.isSpeaking) onStopVoice() else onPreviewVoice(sampleScript)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianBlack,
                                contentColor = ChampagneGold
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preview_voice_button")
                        ) {
                            Icon(
                                imageVector = if (voiceState.isSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (voiceState.isSpeaking) strings.stopVoiceBtn else strings.previewVoiceBtn)
                        }

                        if (activeProject != null) {
                            Button(
                                onClick = onSynthesizeAllScenes,
                                enabled = !voiceState.isSynthesizingBatch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioBlue,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("synth_all_audio_button")
                            ) {
                                if (voiceState.isSynthesizingBatch) {
                                    CircularProgressIndicator(
                                        color = PureWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(strings.synthAllAudioBtn, maxLines = 1)
                                }
                            }
                        }
                    }

                    voiceState.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(msg, style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                    }
                    voiceState.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AddCharacterDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, role, dna, outfit ->
                onAddProjectCharacter(name, role, dna, outfit)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CharacterConsistencyBuilderCard(
    isHindiUi: Boolean,
    state: CharacterPanelUiState,
    onUploadPhotoClick: () -> Unit,
    onGenerateVisualClick: () -> Unit,
    onUpdateDraft: (name: String?, role: String?, dna: String?, outfit: String?, style: VideoStyle?) -> Unit,
    onSaveClick: () -> Unit,
    onClearDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBusy = state.isAnalyzingPhoto || state.isGeneratingPortrait

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.5.dp, ImperialGold)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isHindiUi) "कैरेक्टर कंसिस्टेंसी पैनल" else "Character Consistency",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalNavy
                        )
                        Text(
                            text = if (isHindiUi) "बेस विज़ुअल अपलोड या जनरेट करें और विवरण सेव करें" else "Upload or generate base visual & save DNA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.draftId != 0L || state.name.isNotBlank() || state.referenceImagePath != null) {
                    TextButton(onClick = onClearDraft) {
                        Text(if (isHindiUi) "नया" else "New")
                    }
                }
            }

            // Base Character Visual Preview + Upload / Generate Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianElevated),
                    contentAlignment = Alignment.Center
                ) {
                    val path = state.referenceImagePath
                    if (!path.isNullOrBlank() && File(path).exists()) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "Base Character Visual",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isBusy) {
                        CircularProgressIndicator(
                            color = ChampagneGold,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Base Character Placeholder",
                            tint = ChampagneGold.copy(alpha = 0.7f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onUploadPhotoClick,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_base_character_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isAnalyzingPhoto) "Analyzing..." else if (isHindiUi) "फोटो अपलोड करें" else "Upload Visual",
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onGenerateVisualClick,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianBlack,
                            contentColor = ChampagneGold
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_base_character_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.isGeneratingPortrait) "Generating..." else if (isHindiUi) "बेस विज़ुअल बनाएं" else "Generate Visual",
                            maxLines = 1
                        )
                    }
                }
            }

            // Style Chips for Character Portrait Generation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoStyle.entries.forEach { style ->
                    FilterChip(
                        selected = state.style == style,
                        onClick = { onUpdateDraft(null, null, null, null, style) },
                        label = { Text(if (isHindiUi) style.labelHi else style.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioBlue,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { onUpdateDraft(it, null, null, null, null) },
                    label = { Text(if (isHindiUi) "पात्र का नाम" else "Character Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("consistency_name_input")
                )
                OutlinedTextField(
                    value = state.role,
                    onValueChange = { onUpdateDraft(null, it, null, null, null) },
                    label = { Text(if (isHindiUi) "भूमिका" else "Role") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("consistency_role_input")
                )
            }

            OutlinedTextField(
                value = state.visualDna,
                onValueChange = { onUpdateDraft(null, null, it, null, null) },
                label = { Text(if (isHindiUi) "चेहरा, उम्र, बाल व शारीरिक विवरण" else "Visual Description (Face, Age, Hair)") },
                placeholder = { Text("e.g., 10-year-old boy, warm brown eyes, wavy dark hair, gentle smile") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("consistency_dna_input")
            )

            OutlinedTextField(
                value = state.outfitAndColors,
                onValueChange = { onUpdateDraft(null, null, null, it, null) },
                label = { Text(if (isHindiUi) "पोशाक और रंग" else "Outfit & Signature Colors") },
                placeholder = { Text("e.g., Royal blue kurta, golden waistcoat, wooden satchel") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("consistency_outfit_input")
            )

            AnimatedVisibility(visible = state.statusMessage != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(state.statusMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                }
            }

            AnimatedVisibility(visible = state.errorMessage != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(state.errorMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                }
            }

            Button(
                onClick = onSaveClick,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalNavy,
                    contentColor = ChampagneGold
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_character_consistency_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHindiUi) "विवरण सेव करें (भविष्य के दृश्यों में लॉक)" else "Save & Inject in Future Scenes",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SavedCharacterCard(
    saved: SavedCharacterEntity,
    isHindiUi: Boolean,
    onEdit: () -> Unit,
    onToggleInject: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(18.dp),
        color = if (saved.injectInFutureScenes) WarmGoldTint else PureWhite,
        border = BorderStroke(
            width = if (saved.injectInFutureScenes) 1.5.dp else 1.dp,
            color = if (saved.injectInFutureScenes) ImperialGold else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                val path = saved.referenceImagePath
                if (!path.isNullOrBlank() && File(path).exists()) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = saved.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.Person, contentDescription = saved.name, tint = ChampagneGold)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(saved.name, style = MaterialTheme.typography.titleSmall, color = RoyalNavy)
                Text(saved.role, style = MaterialTheme.typography.labelSmall, color = StudioBlue)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = saved.visualDna,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ObsidianBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = saved.injectInFutureScenes,
                    onCheckedChange = { onToggleInject() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ChampagneGold,
                        checkedTrackColor = ObsidianBlack
                    ),
                    modifier = Modifier.testTag("saved_char_switch_${saved.id}")
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = if (isHindiUi) "हटाएं" else "Delete",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectCharacterLockCard(
    character: CharacterLockEntity,
    strings: UiStrings,
    isBusy: Boolean,
    onToggle: () -> Unit,
    onPromoteToVault: () -> Unit,
    onPickPhoto: () -> Unit,
    onGenerateVisual: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (character.isLocked) WarmGoldTint else PureWhite,
        border = BorderStroke(
            width = if (character.isLocked) 1.5.dp else 1.dp,
            color = if (character.isLocked) ImperialGold else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (character.isLocked) ObsidianBlack else SoftSkyTint),
                        contentAlignment = Alignment.Center
                    ) {
                        val path = character.referenceImagePath
                        if (!path.isNullOrBlank() && File(path).exists()) {
                            AsyncImage(
                                model = File(path),
                                contentDescription = character.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = character.name,
                                tint = if (character.isLocked) ChampagneGold else StudioBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(character.name, style = MaterialTheme.typography.titleSmall, color = RoyalNavy)
                        Text(character.role, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (character.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = null,
                        tint = if (character.isLocked) ObsidianBlack else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (character.isLocked) strings.lockedLabel else strings.unlockedLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (character.isLocked) ObsidianBlack else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = character.isLocked,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ChampagneGold,
                            checkedTrackColor = ObsidianBlack
                        ),
                        modifier = Modifier.testTag("character_lock_switch_${character.id}")
                    )
                }
            }

            Text(text = "DNA: ${character.visualDna}", style = MaterialTheme.typography.bodyMedium, color = ObsidianBlack)
            if (character.outfitAndColors.isNotBlank()) {
                Text(text = "Outfit: ${character.outfitAndColors}", style = MaterialTheme.typography.labelMedium, color = RoyalNavy)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Photo", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onGenerateVisual,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Portrait", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPromoteToVault,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AddCharacterDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, role: String, dna: String, outfit: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Protagonist") }
    var dna by remember { mutableStateOf("") }
    var outfit by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lock New Character DNA", color = RoyalNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Character Name") }, singleLine = true)
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role (e.g. Hero, Mentor)") }, singleLine = true)
                OutlinedTextField(value = dna, onValueChange = { dna = it }, label = { Text("Visual Traits (age, face, hair)") }, minLines = 2)
                OutlinedTextField(value = outfit, onValueChange = { outfit = it }, label = { Text("Signature Outfit & Colors") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, role, dna, outfit) },
                enabled = name.isNotBlank() && dna.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = ChampagneGold)
            ) {
                Text("Lock Character")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
