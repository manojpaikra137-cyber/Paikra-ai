package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.StoryContentLanguage
import com.example.ai.StoryMood
import com.example.ai.VideoStyle
import com.example.data.local.CharacterLockEntity
import com.example.data.local.SceneEntity
import com.example.data.local.VideoProjectEntity
import com.example.localization.AppLanguage
import com.example.ui.GenerationUiState
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.WarmGoldTint

@Composable
fun MoralStoryScreen(
    appLanguage: AppLanguage,
    activeProject: VideoProjectEntity?,
    characters: List<CharacterLockEntity>,
    scenes: List<SceneEntity>,
    generationState: GenerationUiState,
    isSpeaking: Boolean,
    onBack: () -> Unit,
    onGenerateMoralStory: (topic: String, language: StoryContentLanguage, style: VideoStyle, mood: StoryMood) -> Unit,
    onListenStory: (text: String, languageCode: String) -> Unit,
    onStopVoice: () -> Unit,
    onOpenStoryPreview: () -> Unit,
    onOpenInEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    var selectedLanguage by remember {
        mutableStateOf(
            if (appLanguage == AppLanguage.HINDI) StoryContentLanguage.HINDI else StoryContentLanguage.ENGLISH
        )
    }
    var selectedStyle by remember { mutableStateOf(VideoStyle.CARTOON_3D) }
    var selectedMood by remember { mutableStateOf(StoryMood.EDUCATIONAL) }

    val isHindiSelected = selectedLanguage == StoryContentLanguage.HINDI
    val isGenerating = generationState is GenerationUiState.WritingStory

    val quickTopics = if (isHindiSelected) {
        listOf(
            "ईमानदार लकड़हारा और सोने की कुल्हाड़ी",
            "लालची कुत्ता और उसकी परछाई",
            "मेहनती चींटी और घमंडी टिड्डा",
            "सच्ची मित्रता और समय की कद्र"
        )
    } else {
        listOf(
            "The Honest Woodcutter and the Golden Axe",
            "A Kind Sparrow Who Saved the Forest",
            "The Boy Who Learned the Value of Truth",
            "Patience of the Mountain Potter"
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Luxury Header Banner
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(ObsidianBlack, RoyalNavy, ObsidianElevated))
                    )
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.10f))
                                    .testTag("moral_story_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = ChampagneGold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isHindiSelected) "AI नैतिक कहानी जनरेटर" else "AI Moral Story Generator",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Firebase AI Logic • Gemini",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.dp, ImperialGold)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Language Selection Cards (English vs Hindi)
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
                        text = if (isHindiSelected) "कहानी की भाषा चुनें" else "Select Story Language",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LanguageChoiceCard(
                            title = "English",
                            subtitle = "Story, moral & narration",
                            badge = "EN",
                            selected = selectedLanguage == StoryContentLanguage.ENGLISH,
                            onClick = { selectedLanguage = StoryContentLanguage.ENGLISH },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("moral_lang_english")
                        )
                        LanguageChoiceCard(
                            title = "हिन्दी (Hindi)",
                            subtitle = "कहानी, शिक्षा और कथा",
                            badge = "HI",
                            selected = selectedLanguage == StoryContentLanguage.HINDI,
                            onClick = { selectedLanguage = StoryContentLanguage.HINDI },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("moral_lang_hindi")
                        )
                    }
                }
            }
        }

        // Topic Input + Style + Generate Action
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
                        text = if (isHindiSelected) "कहानी का विषय लिखें" else "Enter Moral Story Topic",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = {
                            Text(
                                if (isHindiSelected) {
                                    "उदाहरण: एक गरीब किसान और जादुई बीज की ईमानदारी..."
                                } else {
                                    "e.g., A young shepherd who chose truth over gold..."
                                }
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moral_story_topic_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isHindiSelected) "लोकप्रिय विषय चुनें" else "Quick Topic Ideas",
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
                        quickTopics.forEachIndexed { idx, idea ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftSkyTint,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { topic = idea }
                                    .testTag("moral_quick_idea_$idx")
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
                    Text(
                        text = if (isHindiSelected) "वीडियो विज़ुअल स्टाइल" else "Video Visual Style",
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
                        VideoStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = {
                                    Text(if (isHindiSelected) style.labelHi else style.labelEn)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ObsidianBlack,
                                    selectedLabelColor = ChampagneGold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isHindiSelected) "कहानी का मूड" else "Story Mood",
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
                        StoryMood.entries.forEach { mood ->
                            val selected = selectedMood == mood
                            val moodIcon = when (mood) {
                                StoryMood.HAPPY -> Icons.Filled.SentimentSatisfiedAlt
                                StoryMood.ADVENTUROUS -> Icons.Filled.Explore
                                StoryMood.SAD -> Icons.Filled.WaterDrop
                                StoryMood.EDUCATIONAL -> Icons.Filled.School
                                StoryMood.MYSTICAL -> Icons.Filled.NightsStay
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMood = mood },
                                leadingIcon = {
                                    Icon(
                                        imageVector = moodIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(if (isHindiSelected) mood.labelHi else mood.labelEn)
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
                                    .testTag("moral_mood_chip_${mood.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedVisibility(visible = generationState is GenerationUiState.Error) {
                        val errMsg = (generationState as? GenerationUiState.Error)?.message.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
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
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CrimsonError)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CrimsonError,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onGenerateMoralStory(topic, selectedLanguage, selectedStyle, selectedMood) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonError),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .minimumInteractiveComponentSize()
                                        .testTag("moral_retry_button")
                                ) {
                                    Text(if (isHindiSelected) "फिर से कोशिश करें" else "Retry")
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = isGenerating) {
                        val chars = (generationState as? GenerationUiState.WritingStory)?.charsReceived ?: 0
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.dp, ImperialGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = ChampagneGold,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isHindiSelected) {
                                        if (chars > 0) "Gemini कहानी लिख रहा है... ($chars अक्षर)" else "Gemini से नैतिक कहानी बन रही है..."
                                    } else {
                                        if (chars > 0) "Gemini is writing your story... ($chars chars)" else "Generating moral story with Gemini..."
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChampagneGold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onGenerateMoralStory(topic, selectedLanguage, selectedStyle, selectedMood) },
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalNavy,
                            contentColor = ChampagneGold
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_moral_story_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHindiSelected) "Gemini AI से कहानी बनाएं" else "Generate Moral Story",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Generated Story Output Display
        if (activeProject != null && scenes.isNotEmpty()) {
            item {
                val fullStoryNarration = scenes.joinToString(" ") { it.narrationText }
                val storyVoiceLang = if (activeProject.contentLanguage == StoryContentLanguage.ENGLISH.name) "en" else "hi"

                Card(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.5.dp, ImperialGold)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeProject.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = RoyalNavy,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianBlack,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (isSpeaking) onStopVoice()
                                        else onListenStory(fullStoryNarration, storyVoiceLang)
                                    }
                                    .testTag("listen_moral_story_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = "Listen Story",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isSpeaking) "Stop" else if (storyVoiceLang == "hi") "सुनें" else "Listen",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }

                        if (activeProject.moralLesson.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBlack,
                                border = BorderStroke(1.dp, ImperialGold)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (storyVoiceLang == "hi") "कहानी की शिक्षा" else "MORAL LESSON",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChampagneGold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = activeProject.moralLesson,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = PureWhite
                                    )
                                }
                            }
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
                                        color = WarmGoldTint,
                                        border = BorderStroke(1.dp, ImperialGold)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = ObsidianBlack,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${ch.name} (${ch.role})",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ObsidianBlack
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenStoryPreview,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ImperialGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("moral_story_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ViewCarousel,
                                contentDescription = null,
                                tint = RoyalNavy,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHindiSelected) "स्टोरी प्रीव्यू (स्टोरीबोर्ड देखें)" else "Story Preview (View Storyboard)",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalNavy
                            )
                        }

                        Button(
                            onClick = onOpenInEditor,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioBlue,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_moral_story_in_editor_button")
                        ) {
                            Text(
                                text = if (isHindiSelected) "वीडियो एडिटर में खोलें और MP4 बनाएं" else "Open in Video Editor & Export MP4",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            itemsIndexed(scenes, key = { _, s -> s.id }) { index, scene ->
                Card(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}. ${scene.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalNavy
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = SoftSkyTint) {
                                Text(
                                    text = scene.cameraAngle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = scene.narrationText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ObsidianBlack
                        )
                        Text(
                            text = "Visual Prompt: ${scene.visualPrompt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun LanguageChoiceCard(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ObsidianBlack else SoftSkyTint,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) ImperialGold else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) ImperialGold else RoyalNavy
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) ObsidianBlack else PureWhite,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) PureWhite else RoyalNavy
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) PureWhite.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
