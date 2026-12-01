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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Man
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Woman
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.CreationMode
import com.example.ai.NarratorVoiceProfile
import com.example.ai.StoryContentLanguage
import com.example.ai.StoryMood
import com.example.ai.VideoStyle
import com.example.localization.AppLanguage
import com.example.localization.UiStrings
import com.example.ui.GenerationUiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.WarmGoldTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateStudioScreen(
    strings: UiStrings,
    appLanguage: AppLanguage,
    selectedMode: CreationMode,
    selectedStyle: VideoStyle,
    selectedStoryLanguage: StoryContentLanguage,
    selectedMood: StoryMood,
    selectedVoiceProfile: NarratorVoiceProfile,
    isPreviewingVoice: Boolean,
    topic: String,
    sceneCount: Int,
    autoGenerateFrames: Boolean,
    referencePhotoUri: Uri?,
    generationState: GenerationUiState,
    onModeChange: (CreationMode) -> Unit,
    onStyleChange: (VideoStyle) -> Unit,
    onStoryLanguageChange: (StoryContentLanguage) -> Unit,
    onMoodChange: (StoryMood) -> Unit,
    onVoiceProfileChange: (NarratorVoiceProfile) -> Unit,
    onPreviewVoiceProfile: () -> Unit,
    onStopVoicePreview: () -> Unit,
    onTopicChange: (String) -> Unit,
    onSceneCountChange: (Int) -> Unit,
    onAutoGenerateFramesChange: (Boolean) -> Unit,
    onPhotoSelected: (Uri?) -> Unit,
    onGenerateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var voiceDropdownExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> onPhotoSelected(uri) }
    )

    val quickIdeas = if (appLanguage == AppLanguage.HINDI) {
        listOf(
            "ईमानदार लकड़हारा और सोने की कुल्हाड़ी",
            "लालची कुत्ता और उसकी परछाई",
            "मेहनती चींटी और टिड्डा",
            "एक बहादुर गाँव का लड़का और नन्हा रोबोट"
        )
    } else {
        listOf(
            "The Honest Woodcutter & Golden Axe",
            "A Little Sparrow Saves the Forest",
            "The Kind Potter of Varanasi",
            "Brave Village Girl & Her Cloud Lantern"
        )
    }

    val isBusy = generationState is GenerationUiState.WritingStory ||
        generationState is GenerationUiState.GeneratingFrames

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
                    text = strings.createHeader,
                    style = MaterialTheme.typography.headlineMedium,
                    color = RoyalNavy
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Mode Switcher
                Text(
                    text = strings.creationModeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalNavy
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CreationMode.entries.forEach { mode ->
                        val selected = mode == selectedMode
                        FilterChip(
                            selected = selected,
                            onClick = { onModeChange(mode) },
                            label = {
                                Text(if (appLanguage == AppLanguage.HINDI) mode.labelHi else mode.labelEn)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = ChampagneGold
                            ),
                            modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Visual Style + Story Language Card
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
                    Text(
                        text = strings.visualStyleLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoStyle.entries.forEach { style ->
                            val selected = style == selectedStyle
                            FilterChip(
                                selected = selected,
                                onClick = { onStyleChange(style) },
                                label = {
                                    Text(if (appLanguage == AppLanguage.HINDI) style.labelHi else style.labelEn)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StudioBlue,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.testTag("style_chip_${style.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.storyLanguageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StoryContentLanguage.entries.forEach { lang ->
                            val selected = lang == selectedStoryLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { onStoryLanguageChange(lang) },
                                label = {
                                    Text(if (appLanguage == AppLanguage.HINDI) lang.labelHi else lang.labelEn)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalNavy,
                                    selectedLabelColor = ChampagneGold
                                ),
                                modifier = Modifier.testTag("story_lang_${lang.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.storyMoodLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StoryMood.entries.forEach { mood ->
                            val selected = mood == selectedMood
                            val moodIcon = when (mood) {
                                StoryMood.HAPPY -> Icons.Filled.SentimentSatisfiedAlt
                                StoryMood.ADVENTUROUS -> Icons.Filled.Explore
                                StoryMood.SAD -> Icons.Filled.WaterDrop
                                StoryMood.EDUCATIONAL -> Icons.Filled.School
                                StoryMood.MYSTICAL -> Icons.Filled.NightsStay
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onMoodChange(mood) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = moodIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(if (appLanguage == AppLanguage.HINDI) mood.labelHi else mood.labelEn)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ObsidianBlack,
                                    selectedLabelColor = ChampagneGold,
                                    selectedLeadingIconColor = ChampagneGold,
                                    iconColor = StudioBlue
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = ImperialGold,
                                    selectedBorderWidth = 1.dp
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mood_chip_${mood.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.narratorVoiceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val selectedIcon = when (selectedVoiceProfile) {
                            NarratorVoiceProfile.FEMALE -> Icons.Filled.Woman
                            NarratorVoiceProfile.MALE -> Icons.Filled.Man
                            NarratorVoiceProfile.CHILD -> Icons.Filled.ChildCare
                            NarratorVoiceProfile.ELDER -> Icons.Filled.Elderly
                        }
                        val selectedLabel = if (appLanguage == AppLanguage.HINDI) {
                            selectedVoiceProfile.labelHi
                        } else {
                            selectedVoiceProfile.labelEn
                        }
                        val selectedDesc = if (appLanguage == AppLanguage.HINDI) {
                            selectedVoiceProfile.descHi
                        } else {
                            selectedVoiceProfile.descEn
                        }

                        ExposedDropdownMenuBox(
                            expanded = voiceDropdownExpanded,
                            onExpandedChange = { voiceDropdownExpanded = !voiceDropdownExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = "$selectedLabel • $selectedDesc",
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = selectedIcon,
                                        contentDescription = null,
                                        tint = StudioBlue
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceDropdownExpanded)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioBlue,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = SoftSkyTint.copy(alpha = 0.45f),
                                    unfocusedContainerColor = SoftSkyTint.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                    .minimumInteractiveComponentSize()
                                    .testTag("narrator_voice_dropdown")
                            )

                            ExposedDropdownMenu(
                                expanded = voiceDropdownExpanded,
                                onDismissRequest = { voiceDropdownExpanded = false },
                                containerColor = PureWhite
                            ) {
                                NarratorVoiceProfile.entries.forEach { profile ->
                                    val isChosen = profile == selectedVoiceProfile
                                    val profileIcon = when (profile) {
                                        NarratorVoiceProfile.FEMALE -> Icons.Filled.Woman
                                        NarratorVoiceProfile.MALE -> Icons.Filled.Man
                                        NarratorVoiceProfile.CHILD -> Icons.Filled.ChildCare
                                        NarratorVoiceProfile.ELDER -> Icons.Filled.Elderly
                                    }
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = profileIcon,
                                                contentDescription = null,
                                                tint = if (isChosen) ImperialGold else StudioBlue
                                            )
                                        },
                                        text = {
                                            Column {
                                                Text(
                                                    text = if (appLanguage == AppLanguage.HINDI) profile.labelHi else profile.labelEn,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = RoyalNavy
                                                )
                                                Text(
                                                    text = if (appLanguage == AppLanguage.HINDI) profile.descHi else profile.descEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        trailingIcon = {
                                            if (isChosen) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Selected",
                                                    tint = StudioBlue
                                                )
                                            }
                                        },
                                        onClick = {
                                            onVoiceProfileChange(profile)
                                            voiceDropdownExpanded = false
                                        },
                                        modifier = Modifier.testTag("voice_profile_option_${profile.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.dp, ImperialGold)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPreviewingVoice) onStopVoicePreview() else onPreviewVoiceProfile()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("preview_narrator_voice_button")
                            ) {
                                Icon(
                                    imageVector = if (isPreviewingVoice) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPreviewingVoice) {
                                        strings.stopVoiceBtn
                                    } else {
                                        strings.previewVoiceBtn
                                    },
                                    tint = ChampagneGold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (appLanguage == AppLanguage.HINDI) "दृश्यों की संख्या" else "Scene Count",
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalNavy
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 4, 5, 6).forEach { count ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sceneCount == count) ObsidianBlack else SoftSkyTint,
                                    border = BorderStroke(
                                        1.dp,
                                        if (sceneCount == count) ImperialGold else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSceneCountChange(count) }
                                        .testTag("scene_count_$count")
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (sceneCount == count) ChampagneGold else RoyalNavy,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Photo Picker for Image-to-Video
        if (selectedMode == CreationMode.IMAGE_TO_VIDEO) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("pick_reference_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = strings.pickPhotoBtn,
                                    tint = StudioBlue
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.pickPhotoBtn, color = RoyalNavy)
                            }

                            if (referencePhotoUri != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = com.example.ui.theme.EmeraldSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.photoSelectedLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = com.example.ui.theme.EmeraldSuccess
                                    )
                                }
                            }
                        }

                        if (referencePhotoUri != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AsyncImage(
                                model = referencePhotoUri,
                                contentDescription = "Selected Reference Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }
            }
        }

        // Topic Input + Quick Inspiration Chips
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
                    val hint = when (selectedMode) {
                        CreationMode.MORAL_STORY -> strings.topicHintMoral
                        CreationMode.TEXT_TO_VIDEO -> strings.topicHintTextToVideo
                        CreationMode.IMAGE_TO_VIDEO -> strings.topicHintImageToVideo
                    }
                    OutlinedTextField(
                        value = topic,
                        onValueChange = onTopicChange,
                        placeholder = { Text(hint) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_topic_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.quickIdeasLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepSapphire
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickIdeas.forEachIndexed { index, idea ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftSkyTint,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onTopicChange(idea) }
                                    .testTag("quick_idea_$index")
                            ) {
                                Text(
                                    text = idea,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoyalNavy,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmGoldTint,
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.autoGenerateFramesLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ObsidianBlack
                                )
                                Text(
                                    text = strings.autoGenerateFramesHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianBlack.copy(alpha = 0.72f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = autoGenerateFrames,
                                onCheckedChange = onAutoGenerateFramesChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ChampagneGold,
                                    checkedTrackColor = ObsidianBlack
                                ),
                                modifier = Modifier.testTag("auto_frames_switch")
                            )
                        }
                    }
                }
            }
        }

        // External Video API clarification note for Text-to-Video / Image-to-Video
        if (selectedMode != CreationMode.MORAL_STORY) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, ImperialGold)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (appLanguage == AppLanguage.HINDI)
                                "वर्तमान प्रोटोटाइप Gemini कीफ्रेम + केन बर्न्स मोशन से MP4 बनाता है; पूर्ण टेम्पोरल वीडियो डिफ्यूज़न के लिए बाहरी क्लाउड API (Veo/Runway) जुड़ता है।"
                            else
                                "Prototype synthesizes AI keyframes + Ken Burns motion to MP4; full temporal diffusion requires an external Cloud Video API proxy (Veo / Runway).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Generation Progress & Errors
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp)) {
                AnimatedVisibility(visible = generationState is GenerationUiState.Error) {
                    val errMsg = (generationState as? GenerationUiState.Error)?.message.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonError.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, CrimsonError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = CrimsonError
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrimsonError,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedButton(
                                onClick = onGenerateClick,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CrimsonError),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_retry_button")
                            ) {
                                Text(if (appLanguage == AppLanguage.HINDI) "फिर से कोशिश करें" else "Retry")
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isBusy) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianBlack,
                        border = BorderStroke(1.dp, ImperialGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = ChampagneGold,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = when (generationState) {
                                        is GenerationUiState.GeneratingFrames ->
                                            "${strings.generatingFramesStatus} (${generationState.completed}/${generationState.total})"
                                        is GenerationUiState.WritingStory ->
                                            if (generationState.charsReceived > 0) {
                                                "${strings.generatingStoryStatus} (${generationState.charsReceived} chars)"
                                            } else {
                                                strings.generatingStoryStatus
                                            }
                                        else -> strings.generatingStoryStatus
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChampagneGold
                                )
                            }
                            if (generationState is GenerationUiState.GeneratingFrames && generationState.total > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { generationState.completed.toFloat() / generationState.total.toFloat() },
                                    color = ImperialGold,
                                    trackColor = PureWhite.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onGenerateClick,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalNavy,
                        contentColor = ChampagneGold
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("one_click_generate_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.generateOneClickBtn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
