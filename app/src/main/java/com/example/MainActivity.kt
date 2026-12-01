package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.GeminiFrameEngine
import com.example.ai.GeminiStoryEngine
import com.example.ai.configureAppCheck
import com.example.data.PreferencesRepository
import com.example.data.StudioRepository
import com.example.data.local.PaikraDatabase
import com.example.localization.stringsFor
import com.example.media.AiVoiceEngine
import com.example.ui.StudioViewModel
import com.example.ui.components.ExternalAiModulesSheet
import com.example.ui.components.PaikraTopHeader
import com.example.ui.screens.CastAndVoiceScreen
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MoralStoryScreen
import com.example.ui.screens.MyStoriesScreen
import com.example.ui.screens.StoryPreviewScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PaikraTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftSkyTint
import com.example.ui.theme.StudioBlue

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CREATE = "create"
const val ROUTE_MY_STORIES = "my_stories"
const val ROUTE_MORAL_STORY = "moral_story"
const val ROUTE_CAST_VOICE = "cast_voice"
const val ROUTE_EDITOR = "editor"
const val ROUTE_STORY_PREVIEW = "story_preview"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = PaikraDatabase.getInstance(applicationContext)
        val voiceEngine = AiVoiceEngine(applicationContext)
        val repository = StudioRepository(
            context = applicationContext,
            dao = db.paikraDao(),
            storyEngine = GeminiStoryEngine(),
            frameEngine = GeminiFrameEngine(),
            voiceEngine = voiceEngine
        )
        val prefs = PreferencesRepository(applicationContext)

        setContent {
            PaikraTheme {
                val studioViewModel: StudioViewModel = viewModel(
                    factory = StudioViewModel.provideFactory(repository, prefs, voiceEngine)
                )
                PaikraAiApp(viewModel = studioViewModel)
            }
        }
    }
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun PaikraAiApp(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val strings = remember(appLanguage) { stringsFor(appLanguage) }
    val showSubtitles by viewModel.showSubtitles.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val storyGallery by viewModel.storyGallery.collectAsStateWithLifecycle()
    val transcripts by viewModel.transcripts.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeCharacters by viewModel.activeCharacters.collectAsStateWithLifecycle()
    val savedCharacters by viewModel.savedCharacters.collectAsStateWithLifecycle()
    val characterPanelState by viewModel.characterPanelState.collectAsStateWithLifecycle()
    val activeScenes by viewModel.activeScenes.collectAsStateWithLifecycle()
    val activeTimedSubtitles by viewModel.activeTimedSubtitles.collectAsStateWithLifecycle()
    val selectedSceneId by viewModel.selectedSceneId.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val generatingSceneIds by viewModel.generatingSceneIds.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val galleryShareState by viewModel.galleryShareState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val editorError by viewModel.editorError.collectAsStateWithLifecycle()
    val subtitleSyncMessage by viewModel.subtitleSyncMessage.collectAsStateWithLifecycle()

    val createMode by viewModel.createMode.collectAsStateWithLifecycle()
    val createStyle by viewModel.createStyle.collectAsStateWithLifecycle()
    val createLanguage by viewModel.createLanguage.collectAsStateWithLifecycle()
    val createMood by viewModel.createMood.collectAsStateWithLifecycle()
    val createVoiceProfile by viewModel.createVoiceProfile.collectAsStateWithLifecycle()
    val createTopic by viewModel.createTopic.collectAsStateWithLifecycle()
    val createSceneCount by viewModel.createSceneCount.collectAsStateWithLifecycle()
    val createAutoFrames by viewModel.createAutoGenerateFrames.collectAsStateWithLifecycle()
    val createRefPhotoUri by viewModel.createReferencePhotoUri.collectAsStateWithLifecycle()

    var showEngineSheet by remember { mutableStateOf(false) }

    val tabs = listOf(
        NavTab(ROUTE_DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
        NavTab(ROUTE_CREATE, strings.navCreate, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_create"),
        NavTab(ROUTE_MY_STORIES, strings.navMyStories, Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, "nav_my_stories"),
        NavTab(ROUTE_CAST_VOICE, strings.navCastVoice, Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver, "nav_cast_voice"),
        NavTab(ROUTE_EDITOR, strings.navEditor, Icons.Filled.MovieCreation, Icons.Outlined.MovieCreation, "nav_editor")
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                PaikraTopHeader(
                    strings = strings,
                    currentLanguage = appLanguage,
                    onToggleLanguage = viewModel::toggleAppLanguage,
                    onOpenEngineStatus = { showEngineSheet = true }
                )
            },
            bottomBar = {
                if (!useNavRail && currentRoute != ROUTE_STORY_PREVIEW) {
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 4.dp
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = RoyalNavy,
                                    indicatorColor = ObsidianBlack,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ChampagneGold,
                                    selectedTextColor = RoyalNavy,
                                    indicatorColor = ObsidianBlack,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                strings = strings,
                                language = appLanguage,
                                projects = projects,
                                activeProjectId = activeProjectId,
                                onLaunchCreate = { mode, style ->
                                    viewModel.createMode.value = mode
                                    viewModel.createStyle.value = style
                                    viewModel.resetGenerationState()
                                    navigateTo(ROUTE_CREATE)
                                },
                                onOpenMoralStory = {
                                    viewModel.resetGenerationState()
                                    navController.navigate(ROUTE_MORAL_STORY) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenMyStories = { navigateTo(ROUTE_MY_STORIES) },
                                onOpenProject = { id ->
                                    viewModel.selectProject(id)
                                    navigateTo(ROUTE_EDITOR)
                                },
                                onDeleteProject = viewModel::deleteProject
                            )
                        }

                        composable(ROUTE_MY_STORIES) {
                            MyStoriesScreen(
                                appLanguage = appLanguage,
                                stories = storyGallery,
                                transcripts = transcripts,
                                activeProjectId = activeProjectId,
                                galleryShareState = galleryShareState,
                                isSpeaking = voiceState.isSpeaking,
                                onOpenInStoryReader = { id ->
                                    viewModel.selectProject(id)
                                    viewModel.resetGenerationState()
                                    navController.navigate(ROUTE_MORAL_STORY) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenInEditor = { id ->
                                    viewModel.selectProject(id)
                                    navigateTo(ROUTE_EDITOR)
                                },
                                onExportAndShareStory = viewModel::exportAndShareStory,
                                onCancelShareExport = viewModel::cancelGalleryShareExport,
                                onShareLaunched = viewModel::consumeGalleryShareReady,
                                onRenameStory = viewModel::renameProject,
                                onDeleteStory = viewModel::deleteProject,
                                onDeleteTranscript = viewModel::deleteTranscript,
                                onListenTranscript = viewModel::speakStoryInLanguage,
                                onStopVoice = viewModel::stopVoicePreview,
                                onCreateMoralStory = {
                                    viewModel.resetGenerationState()
                                    navController.navigate(ROUTE_MORAL_STORY) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(ROUTE_MORAL_STORY) {
                            MoralStoryScreen(
                                appLanguage = appLanguage,
                                activeProject = activeProject,
                                characters = activeCharacters,
                                scenes = activeScenes,
                                generationState = generationState,
                                isSpeaking = voiceState.isSpeaking,
                                onBack = { navController.popBackStack() },
                                onGenerateMoralStory = viewModel::generateMoralStory,
                                onListenStory = viewModel::speakStoryInLanguage,
                                onStopVoice = viewModel::stopVoicePreview,
                                onOpenStoryPreview = {
                                    navController.navigate(ROUTE_STORY_PREVIEW) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenInEditor = { navigateTo(ROUTE_EDITOR) }
                            )
                        }

                        composable(ROUTE_CREATE) {
                            CreateStudioScreen(
                                strings = strings,
                                appLanguage = appLanguage,
                                selectedMode = createMode,
                                selectedStyle = createStyle,
                                selectedStoryLanguage = createLanguage,
                                selectedMood = createMood,
                                selectedVoiceProfile = createVoiceProfile,
                                isPreviewingVoice = voiceState.isSpeaking,
                                topic = createTopic,
                                sceneCount = createSceneCount,
                                autoGenerateFrames = createAutoFrames,
                                referencePhotoUri = createRefPhotoUri,
                                generationState = generationState,
                                onModeChange = { viewModel.createMode.value = it },
                                onStyleChange = { viewModel.createStyle.value = it },
                                onStoryLanguageChange = { viewModel.createLanguage.value = it },
                                onMoodChange = { viewModel.createMood.value = it },
                                onVoiceProfileChange = viewModel::selectCreateVoiceProfile,
                                onPreviewVoiceProfile = {
                                    viewModel.previewCreateVoiceProfile(createVoiceProfile, createLanguage)
                                },
                                onStopVoicePreview = viewModel::stopVoicePreview,
                                onTopicChange = { viewModel.createTopic.value = it },
                                onSceneCountChange = { viewModel.createSceneCount.value = it },
                                onAutoGenerateFramesChange = { viewModel.createAutoGenerateFrames.value = it },
                                onPhotoSelected = { viewModel.createReferencePhotoUri.value = it },
                                onGenerateClick = {
                                    viewModel.startOneClickGeneration(
                                        onNavigateToEditor = { navigateTo(ROUTE_EDITOR) }
                                    )
                                }
                            )
                        }

                        composable(ROUTE_CAST_VOICE) {
                            CastAndVoiceScreen(
                                strings = strings,
                                appLanguage = appLanguage,
                                activeProject = activeProject,
                                projectCharacters = activeCharacters,
                                savedCharacters = savedCharacters,
                                characterPanelState = characterPanelState,
                                voiceState = voiceState,
                                onUpdateDraft = viewModel::updateCharacterDraft,
                                onUploadAndAnalyzeCharacterVisual = viewModel::uploadAndAnalyzeCharacterVisual,
                                onGenerateBaseCharacterVisual = viewModel::generateBaseCharacterVisual,
                                onSaveCharacterConsistencyProfile = viewModel::saveCharacterConsistencyProfile,
                                onClearDraft = viewModel::clearCharacterDraft,
                                onLoadSavedCharacter = viewModel::loadSavedCharacterIntoDraft,
                                onToggleSavedInjection = viewModel::toggleSavedCharacterInjection,
                                onDeleteSavedCharacter = viewModel::deleteSavedCharacter,
                                onToggleProjectCharacterLock = viewModel::toggleCharacterLock,
                                onPromoteProjectCharacter = viewModel::promoteProjectCharacterToVault,
                                onAttachPhotoToProjectCharacter = viewModel::attachPhotoToProjectCharacter,
                                onGenerateVisualForProjectCharacter = viewModel::generateVisualForProjectCharacter,
                                onAddProjectCharacter = viewModel::addCharacter,
                                onSetVoiceLanguage = viewModel::setVoiceLanguage,
                                onSelectPersona = viewModel::selectVoicePersona,
                                onPitchChange = viewModel::setVoicePitch,
                                onRateChange = viewModel::setVoiceRate,
                                onPreviewVoice = viewModel::previewVoice,
                                onStopVoice = viewModel::stopVoicePreview,
                                onSynthesizeAllScenes = viewModel::synthesizeAllSceneVoices
                            )
                        }

                        composable(ROUTE_EDITOR) {
                            VideoEditorScreen(
                                strings = strings,
                                appLanguage = appLanguage,
                                activeProject = activeProject,
                                scenes = activeScenes,
                                timedSubtitles = activeTimedSubtitles,
                                selectedSceneId = selectedSceneId,
                                generatingSceneIds = generatingSceneIds,
                                showSubtitles = showSubtitles,
                                playbackState = playbackState,
                                exportState = exportState,
                                editorError = editorError,
                                subtitleSyncMessage = subtitleSyncMessage,
                                onSelectScene = viewModel::selectScene,
                                onTogglePlayback = viewModel::togglePlayback,
                                onToggleSubtitles = viewModel::toggleSubtitles,
                                onSyncTimedSubtitles = viewModel::syncTimedSubtitlesFromTranscript,
                                onSeekToTimedCue = viewModel::seekToTimelineCue,
                                onDismissSubtitleSyncMessage = viewModel::clearSubtitleSyncMessage,
                                onGenerateFrame = viewModel::generateFrameForScene,
                                onGenerateAllFrames = viewModel::generateAllMissingFrames,
                                onAttachPhoto = viewModel::attachPhotoToScene,
                                onRegenerateScript = viewModel::regenerateSceneScript,
                                onUpdateScene = viewModel::updateScene,
                                onMoveScene = viewModel::moveScene,
                                onDeleteScene = viewModel::deleteScene,
                                onAddBlankScene = viewModel::addBlankScene,
                                onOpenStoryPreview = {
                                    navController.navigate(ROUTE_STORY_PREVIEW) {
                                        launchSingleTop = true
                                    }
                                },
                                onExportMp4 = viewModel::exportMp4,
                                onSaveToGallery = viewModel::saveExportToGallery,
                                onGoToCreate = { navigateTo(ROUTE_CREATE) }
                            )
                        }

                        composable(ROUTE_STORY_PREVIEW) {
                            StoryPreviewScreen(
                                strings = strings,
                                appLanguage = appLanguage,
                                activeProject = activeProject,
                                characters = activeCharacters,
                                scenes = activeScenes,
                                generatingSceneIds = generatingSceneIds,
                                showSubtitles = showSubtitles,
                                exportState = exportState,
                                onBack = { navController.popBackStack() },
                                onEditScene = { sceneId ->
                                    viewModel.selectScene(sceneId)
                                    navController.popBackStack()
                                    navigateTo(ROUTE_EDITOR)
                                },
                                onGenerateAllFrames = viewModel::generateAllMissingFrames,
                                onStartFinalExport = {
                                    viewModel.exportMp4()
                                    navController.popBackStack()
                                    navigateTo(ROUTE_EDITOR)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEngineSheet) {
        ExternalAiModulesSheet(
            strings = strings,
            language = appLanguage,
            onDismiss = { showEngineSheet = false }
        )
    }
}
