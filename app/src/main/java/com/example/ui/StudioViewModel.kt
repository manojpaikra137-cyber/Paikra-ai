package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.CreationMode
import com.example.ai.MotionEffect
import com.example.ai.NarratorVoiceProfile
import com.example.ai.StoryContentLanguage
import com.example.ai.StoryMood
import com.example.ai.VideoStyle
import com.example.ai.VoicePersona
import com.example.data.PreferencesRepository
import com.example.data.StudioRepository
import com.example.data.local.CharacterLockEntity
import com.example.data.local.SavedCharacterEntity
import com.example.data.local.SceneEntity
import com.example.data.local.StoryGalleryItem
import com.example.data.local.StoryTranscriptEntity
import com.example.data.local.VideoProjectEntity
import com.example.localization.AppLanguage
import com.example.media.AiVoiceEngine
import com.example.media.TimedSubtitleEngine
import com.example.media.TimelineSubtitleCue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "StudioViewModel"

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class WritingStory(val charsReceived: Int = 0) : GenerationUiState
    data class GeneratingFrames(val completed: Int, val total: Int) : GenerationUiState
    data class Success(val projectId: Long) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: Float) : ExportUiState
    data class Success(val mp4Path: String, val gallerySaved: Boolean = false) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

sealed interface GalleryShareUiState {
    data object Idle : GalleryShareUiState
    data class PreparingFrames(
        val projectId: Long,
        val title: String,
        val completed: Int,
        val total: Int
    ) : GalleryShareUiState
    data class ExportingMp4(
        val projectId: Long,
        val title: String,
        val progress: Float
    ) : GalleryShareUiState
    data class ReadyToShare(
        val projectId: Long,
        val title: String,
        val moralLesson: String,
        val mp4Path: String
    ) : GalleryShareUiState
    data class Error(
        val projectId: Long,
        val title: String,
        val message: String
    ) : GalleryShareUiState
}

data class VoiceUiState(
    val languageCode: String = "en",
    val voiceProfile: NarratorVoiceProfile = NarratorVoiceProfile.FEMALE,
    val persona: VoicePersona = NarratorVoiceProfile.FEMALE.persona,
    val pitch: Float = NarratorVoiceProfile.FEMALE.defaultPitch,
    val rate: Float = NarratorVoiceProfile.FEMALE.defaultRate,
    val isSpeaking: Boolean = false,
    val isSynthesizingBatch: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val currentSceneIndex: Int = 0,
    val sceneProgress: Float = 0f
)

data class CharacterPanelUiState(
    val draftId: Long = 0L,
    val name: String = "",
    val role: String = "Hero",
    val visualDna: String = "",
    val outfitAndColors: String = "",
    val style: VideoStyle = VideoStyle.CARTOON_3D,
    val referenceImagePath: String? = null,
    val isAnalyzingPhoto: Boolean = false,
    val isGeneratingPortrait: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    private val prefs: PreferencesRepository,
    private val voiceEngine: AiVoiceEngine
) : ViewModel() {

    val appLanguage: StateFlow<AppLanguage> = prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH)

    val showSubtitles: StateFlow<Boolean> = prefs.showSubtitles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val projects: StateFlow<List<VideoProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storyGallery: StateFlow<List<StoryGalleryItem>> = repository.storyGallery
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transcripts: StateFlow<List<StoryTranscriptEntity>> = repository.transcripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeProjectId = MutableStateFlow<Long?>(null)
    val activeProjectId: StateFlow<Long?> = _activeProjectId.asStateFlow()

    val activeProject: StateFlow<VideoProjectEntity?> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeProject(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeCharacters: StateFlow<List<CharacterLockEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeCharacters(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeScenes: StateFlow<List<SceneEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeScenes(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTranscript: StateFlow<StoryTranscriptEntity?> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeTranscriptForProject(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTimedSubtitles: StateFlow<List<TimelineSubtitleCue>> = combine(
        activeScenes,
        activeTranscript
    ) { scenes, transcript ->
        TimedSubtitleEngine.buildFullTimelineCues(scenes, transcript)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCharacters: StateFlow<List<SavedCharacterEntity>> = repository.savedCharacters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _characterPanelState = MutableStateFlow(CharacterPanelUiState())
    val characterPanelState: StateFlow<CharacterPanelUiState> = _characterPanelState.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _generatingSceneIds = MutableStateFlow<Set<Long>>(emptySet())
    val generatingSceneIds: StateFlow<Set<Long>> = _generatingSceneIds.asStateFlow()

    private val _editorError = MutableStateFlow<String?>(null)
    val editorError: StateFlow<String?> = _editorError.asStateFlow()

    private val _subtitleSyncMessage = MutableStateFlow<String?>(null)
    val subtitleSyncMessage: StateFlow<String?> = _subtitleSyncMessage.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _galleryShareState = MutableStateFlow<GalleryShareUiState>(GalleryShareUiState.Idle)
    val galleryShareState: StateFlow<GalleryShareUiState> = _galleryShareState.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val _selectedSceneId = MutableStateFlow<Long?>(null)
    val selectedSceneId: StateFlow<Long?> = _selectedSceneId.asStateFlow()

    private var playbackJob: Job? = null
    private var galleryShareJob: Job? = null

    // Create screen form state preserved across tab switches
    var createMode = MutableStateFlow(CreationMode.MORAL_STORY)
    var createStyle = MutableStateFlow(VideoStyle.CARTOON_3D)
    var createLanguage = MutableStateFlow(StoryContentLanguage.ENGLISH)
    var createMood = MutableStateFlow(StoryMood.HAPPY)
    var createVoiceProfile = MutableStateFlow(NarratorVoiceProfile.FEMALE)
    var createTopic = MutableStateFlow("")
    var createSceneCount = MutableStateFlow(4)
    var createAutoGenerateFrames = MutableStateFlow(false)
    var createReferencePhotoUri = MutableStateFlow<Uri?>(null)

    init {
        viewModelScope.launch {
            var didBackfill = false
            projects.collect { list ->
                if (!didBackfill && list.isNotEmpty()) {
                    didBackfill = true
                    repository.backfillExistingTranscripts(list)
                }
                if (_activeProjectId.value == null && list.isNotEmpty()) {
                    _activeProjectId.value = list.first().id
                } else if (_activeProjectId.value != null && list.none { it.id == _activeProjectId.value }) {
                    _activeProjectId.value = list.firstOrNull()?.id
                }
            }
        }
        viewModelScope.launch {
            activeScenes.collect { scenes ->
                if (scenes.isNotEmpty() && (_selectedSceneId.value == null || scenes.none { it.id == _selectedSceneId.value })) {
                    _selectedSceneId.value = scenes.first().id
                }
            }
        }
    }

    fun toggleAppLanguage() {
        viewModelScope.launch {
            val next = if (appLanguage.value == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
            prefs.setAppLanguage(next)
        }
    }

    fun toggleSubtitles() {
        viewModelScope.launch {
            prefs.setShowSubtitles(!showSubtitles.value)
        }
    }

    fun selectProject(projectId: Long) {
        stopPlayback()
        _activeProjectId.value = projectId
        _exportState.value = ExportUiState.Idle
        _editorError.value = null
        _subtitleSyncMessage.value = null
    }

    fun selectScene(sceneId: Long) {
        _selectedSceneId.value = sceneId
        val idx = activeScenes.value.indexOfFirst { it.id == sceneId }
        if (idx >= 0) {
            _playbackState.value = _playbackState.value.copy(currentSceneIndex = idx, sceneProgress = 0f)
        }
    }

    fun seekToTimelineCue(cue: TimelineSubtitleCue) {
        stopPlayback()
        val scenes = activeScenes.value
        val idx = scenes.indexOfFirst { it.id == cue.sceneId }
            .takeIf { it >= 0 } ?: cue.sceneOrderIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
        val scene = scenes.getOrNull(idx) ?: return
        val sceneDurationMs = (scene.durationSeconds.coerceIn(2, 12) * 1000L).toFloat()
        val progress = ((cue.sceneStartMs + 50L).toFloat() / sceneDurationMs).coerceIn(0f, 0.98f)
        _selectedSceneId.value = scene.id
        _playbackState.value = PlaybackUiState(
            isPlaying = false,
            currentSceneIndex = idx,
            sceneProgress = progress
        )
    }

    fun syncTimedSubtitlesFromTranscript() {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            _editorError.value = null
            try {
                val count = repository.syncTimedSubtitlesFromTranscript(projectId)
                _subtitleSyncMessage.value = if (appLanguage.value == AppLanguage.HINDI) {
                    "AI ट्रांसक्रिप्ट से $count टाइम्ड सबटायटल क्यू तैयार हुए।"
                } else {
                    "Generated $count timed subtitle cues from AI story transcript."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorError.value = e.localizedMessage ?: "Failed to sync timed subtitles."
            }
        }
    }

    fun clearSubtitleSyncMessage() {
        _subtitleSyncMessage.value = null
    }

    fun startOneClickGeneration(onNavigateToEditor: () -> Unit) {
        val topic = createTopic.value.trim()
        if (topic.isBlank()) {
            _generationState.value = GenerationUiState.Error("Please enter a story topic or prompt.")
            return
        }
        if (createMode.value == CreationMode.IMAGE_TO_VIDEO && createReferencePhotoUri.value == null) {
            _generationState.value = GenerationUiState.Error("Please select a reference photo from your gallery for Image to Video.")
            return
        }

        viewModelScope.launch {
            _editorError.value = null
            _generationState.value = GenerationUiState.WritingStory(0)
            try {
                val projectId = repository.generateAndSaveProject(
                    topic = topic,
                    mode = createMode.value,
                    style = createStyle.value,
                    language = createLanguage.value,
                    mood = createMood.value,
                    sceneCount = createSceneCount.value,
                    referenceImageUri = createReferencePhotoUri.value,
                    onProgressChars = { count ->
                        _generationState.value = GenerationUiState.WritingStory(count)
                    }
                )
                _activeProjectId.value = projectId
                _exportState.value = ExportUiState.Idle

                // Set default voice language and chosen narrator profile for generated story audio
                val voiceLang = if (createLanguage.value == StoryContentLanguage.ENGLISH) "en" else "hi"
                val chosenProfile = createVoiceProfile.value
                _voiceState.value = _voiceState.value.copy(
                    languageCode = voiceLang,
                    voiceProfile = chosenProfile,
                    persona = chosenProfile.persona,
                    pitch = chosenProfile.defaultPitch,
                    rate = chosenProfile.defaultRate
                )

                if (createAutoGenerateFrames.value) {
                    try {
                        val scenes = repository.observeScenes(projectId).first()
                        val pendingScenes = scenes.filter { it.frameImagePath == null }
                        if (pendingScenes.isNotEmpty()) {
                            var completed = 0
                            _generationState.value = GenerationUiState.GeneratingFrames(0, pendingScenes.size)
                            val refPath = scenes.firstOrNull()?.frameImagePath
                            for (scene in pendingScenes) {
                                repository.generateFrameForScene(scene, referencePath = refPath)
                                completed++
                                _generationState.value = GenerationUiState.GeneratingFrames(completed, pendingScenes.size)
                            }
                        }
                    } catch (frameErr: CancellationException) {
                        throw frameErr
                    } catch (frameErr: Exception) {
                        Log.w(TAG, "Auto-frame generation paused after story creation", frameErr)
                        _editorError.value = "Story created! Auto-frame synthesis paused: ${
                            frameErr.localizedMessage ?: "Please tap Generate All Frames in Editor."
                        }"
                    }
                }

                _generationState.value = GenerationUiState.Success(projectId)
                onNavigateToEditor()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "One-click generation failed", e)
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "AI generation failed."
                )
            }
        }
    }

    fun resetGenerationState() {
        _generationState.value = GenerationUiState.Idle
    }

    fun generateMoralStory(
        topic: String,
        language: StoryContentLanguage,
        style: VideoStyle,
        mood: StoryMood = StoryMood.EDUCATIONAL
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) {
            _generationState.value = GenerationUiState.Error(
                if (language == StoryContentLanguage.HINDI) {
                    "कृपया कहानी का विषय दर्ज करें।"
                } else {
                    "Please enter a moral story topic."
                }
            )
            return
        }

        viewModelScope.launch {
            _generationState.value = GenerationUiState.WritingStory(0)
            try {
                val projectId = repository.generateAndSaveProject(
                    topic = cleanTopic,
                    mode = CreationMode.MORAL_STORY,
                    style = style,
                    language = language,
                    mood = mood,
                    sceneCount = 4,
                    referenceImageUri = null,
                    onProgressChars = { count ->
                        _generationState.value = GenerationUiState.WritingStory(count)
                    }
                )
                _activeProjectId.value = projectId
                _exportState.value = ExportUiState.Idle
                val voiceLang = if (language == StoryContentLanguage.ENGLISH) "en" else "hi"
                _voiceState.value = _voiceState.value.copy(languageCode = voiceLang)
                _generationState.value = GenerationUiState.Success(projectId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Moral story generation failed", e)
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Moral story generation failed."
                )
            }
        }
    }

    fun speakStoryInLanguage(text: String, languageCode: String) {
        if (text.isBlank()) return
        val vs = _voiceState.value
        viewModelScope.launch {
            _voiceState.value = vs.copy(
                languageCode = languageCode,
                isSpeaking = true,
                errorMessage = null
            )
            voiceEngine.speak(
                text = text,
                languageCode = languageCode,
                pitch = vs.pitch,
                rate = vs.rate,
                voiceProfile = vs.voiceProfile,
                onComplete = {
                    _voiceState.value = _voiceState.value.copy(isSpeaking = false)
                }
            )
        }
    }

    fun generateFrameForScene(scene: SceneEntity) {
        viewModelScope.launch {
            _editorError.value = null
            _generatingSceneIds.value = _generatingSceneIds.value + scene.id
            try {
                val refPath = if (activeProject.value?.creationMode == CreationMode.IMAGE_TO_VIDEO.name) {
                    activeScenes.value.firstOrNull { !it.frameImagePath.isNullOrBlank() }?.frameImagePath
                } else null
                repository.generateFrameForScene(scene, referencePath = refPath)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene frame generation failed", e)
                _editorError.value = e.localizedMessage ?: "Frame generation failed."
            } finally {
                _generatingSceneIds.value = _generatingSceneIds.value - scene.id
            }
        }
    }

    fun generateAllMissingFrames() {
        val scenes = activeScenes.value.filter { it.frameImagePath.isNullOrBlank() }
        if (scenes.isEmpty()) return
        viewModelScope.launch {
            _editorError.value = null
            val refPath = activeScenes.value.firstOrNull { !it.frameImagePath.isNullOrBlank() }?.frameImagePath
            for (scene in scenes) {
                _generatingSceneIds.value = _generatingSceneIds.value + scene.id
                try {
                    repository.generateFrameForScene(scene, referencePath = refPath)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Batch frame generation failed at scene ${scene.id}", e)
                    _editorError.value = e.localizedMessage ?: "Frame generation failed."
                    _generatingSceneIds.value = _generatingSceneIds.value - scene.id
                    break
                } finally {
                    _generatingSceneIds.value = _generatingSceneIds.value - scene.id
                }
            }
        }
    }

    fun attachPhotoToScene(scene: SceneEntity, uri: Uri) {
        viewModelScope.launch {
            _editorError.value = null
            try {
                repository.attachPhotoToScene(scene, uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorError.value = e.localizedMessage ?: "Could not attach photo."
            }
        }
    }

    fun regenerateSceneScript(scene: SceneEntity) {
        viewModelScope.launch {
            _editorError.value = null
            _generatingSceneIds.value = _generatingSceneIds.value + scene.id
            try {
                repository.regenerateSceneScript(scene)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorError.value = e.localizedMessage ?: "Scene regeneration failed."
            } finally {
                _generatingSceneIds.value = _generatingSceneIds.value - scene.id
            }
        }
    }

    fun updateScene(scene: SceneEntity) {
        viewModelScope.launch { repository.updateScene(scene) }
    }

    fun moveScene(scene: SceneEntity, direction: Int) {
        viewModelScope.launch { repository.moveScene(scene.projectId, scene.id, direction) }
    }

    fun deleteScene(scene: SceneEntity) {
        viewModelScope.launch { repository.deleteScene(scene.projectId, scene.id) }
    }

    fun addBlankScene() {
        val id = _activeProjectId.value ?: return
        viewModelScope.launch { repository.addBlankScene(id) }
    }

    fun renameProject(projectId: Long, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch { repository.renameProject(projectId, newTitle) }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch { repository.deleteProject(projectId) }
    }

    fun deleteTranscript(transcriptId: Long) {
        viewModelScope.launch { repository.deleteTranscript(transcriptId) }
    }

    fun toggleCharacterLock(character: CharacterLockEntity) {
        viewModelScope.launch { repository.toggleCharacterLock(character) }
    }

    fun updateCharacter(character: CharacterLockEntity) {
        viewModelScope.launch { repository.updateCharacter(character) }
    }

    fun addCharacter(name: String, role: String, visualDna: String, outfit: String) {
        val projectId = _activeProjectId.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCharacter(projectId, name.trim(), role.trim().ifBlank { "Companion" }, visualDna.trim(), outfit.trim())
        }
    }

    fun updateCharacterDraft(
        name: String? = null,
        role: String? = null,
        visualDna: String? = null,
        outfitAndColors: String? = null,
        style: VideoStyle? = null
    ) {
        val cur = _characterPanelState.value
        _characterPanelState.value = cur.copy(
            name = name ?: cur.name,
            role = role ?: cur.role,
            visualDna = visualDna ?: cur.visualDna,
            outfitAndColors = outfitAndColors ?: cur.outfitAndColors,
            style = style ?: cur.style,
            errorMessage = null,
            statusMessage = null
        )
    }

    fun loadSavedCharacterIntoDraft(saved: SavedCharacterEntity) {
        val parsedStyle = runCatching { VideoStyle.valueOf(saved.style) }.getOrDefault(VideoStyle.CARTOON_3D)
        _characterPanelState.value = CharacterPanelUiState(
            draftId = saved.id,
            name = saved.name,
            role = saved.role,
            visualDna = saved.visualDna,
            outfitAndColors = saved.outfitAndColors,
            style = parsedStyle,
            referenceImagePath = saved.referenceImagePath
        )
    }

    fun clearCharacterDraft() {
        _characterPanelState.value = CharacterPanelUiState()
    }

    fun uploadAndAnalyzeCharacterVisual(uri: Uri) {
        viewModelScope.launch {
            _characterPanelState.value = _characterPanelState.value.copy(
                isAnalyzingPhoto = true,
                errorMessage = null,
                statusMessage = null
            )
            try {
                val (path, extracted) = repository.extractCharacterFromPhoto(uri)
                val cur = _characterPanelState.value
                _characterPanelState.value = cur.copy(
                    name = cur.name.ifBlank { extracted.name },
                    role = cur.role.ifBlank { extracted.role },
                    visualDna = extracted.visualDna,
                    outfitAndColors = extracted.outfitAndColors,
                    referenceImagePath = path,
                    isAnalyzingPhoto = false,
                    statusMessage = "Photo uploaded & character traits extracted by Gemini."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Character photo upload/analysis failed", e)
                // Keep uploaded path if decoding succeeded? Fallback to saving photo only
                val fallbackPath = runCatching { repository.saveBasePhotoOnly(uri) }.getOrNull()
                _characterPanelState.value = _characterPanelState.value.copy(
                    referenceImagePath = fallbackPath ?: _characterPanelState.value.referenceImagePath,
                    isAnalyzingPhoto = false,
                    errorMessage = e.localizedMessage ?: "Could not analyze character photo."
                )
            }
        }
    }

    fun generateBaseCharacterVisual() {
        val cur = _characterPanelState.value
        if (cur.visualDna.isBlank() && cur.name.isBlank()) {
            _characterPanelState.value = cur.copy(
                errorMessage = "Enter character name or visual description first."
            )
            return
        }
        viewModelScope.launch {
            _characterPanelState.value = cur.copy(
                isGeneratingPortrait = true,
                errorMessage = null,
                statusMessage = null
            )
            try {
                val path = repository.generateBaseCharacterPortrait(
                    name = cur.name,
                    role = cur.role,
                    visualDna = cur.visualDna.ifBlank { cur.name },
                    outfitAndColors = cur.outfitAndColors,
                    style = cur.style
                )
                _characterPanelState.value = _characterPanelState.value.copy(
                    referenceImagePath = path,
                    isGeneratingPortrait = false,
                    statusMessage = "Base character visual generated via Nano Banana 2.1."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Base character visual generation failed", e)
                _characterPanelState.value = _characterPanelState.value.copy(
                    isGeneratingPortrait = false,
                    errorMessage = e.localizedMessage ?: "Character visual generation failed."
                )
            }
        }
    }

    fun saveCharacterConsistencyProfile() {
        val cur = _characterPanelState.value
        if (cur.name.isBlank() || cur.visualDna.isBlank()) {
            _characterPanelState.value = cur.copy(
                errorMessage = "Please enter both a Character Name and Visual Description before saving."
            )
            return
        }
        viewModelScope.launch {
            repository.saveOrUpdateSavedCharacter(
                SavedCharacterEntity(
                    id = cur.draftId,
                    name = cur.name.trim(),
                    role = cur.role.trim().ifBlank { "Lead" },
                    visualDna = cur.visualDna.trim(),
                    outfitAndColors = cur.outfitAndColors.trim(),
                    style = cur.style.name,
                    referenceImagePath = cur.referenceImagePath,
                    injectInFutureScenes = true
                )
            )
            _characterPanelState.value = CharacterPanelUiState(
                statusMessage = "Saved '${cur.name.trim()}' — will be injected into future scene prompts."
            )
        }
    }

    fun toggleSavedCharacterInjection(character: SavedCharacterEntity) {
        viewModelScope.launch { repository.toggleSavedCharacterInjection(character) }
    }

    fun deleteSavedCharacter(id: Long) {
        viewModelScope.launch { repository.deleteSavedCharacter(id) }
    }

    fun promoteProjectCharacterToVault(character: CharacterLockEntity) {
        val style = activeProject.value?.let {
            runCatching { VideoStyle.valueOf(it.style) }.getOrDefault(VideoStyle.CARTOON_3D)
        } ?: VideoStyle.CARTOON_3D
        viewModelScope.launch {
            repository.promoteProjectCharacterToVault(character, style)
            _characterPanelState.value = _characterPanelState.value.copy(
                statusMessage = "Saved '${character.name}' to Character Consistency Vault for future scenes."
            )
        }
    }

    fun attachPhotoToProjectCharacter(character: CharacterLockEntity, uri: Uri) {
        viewModelScope.launch {
            runCatching { repository.attachPhotoToProjectCharacter(character, uri) }
                .onFailure { _editorError.value = it.localizedMessage }
        }
    }

    fun generateVisualForProjectCharacter(character: CharacterLockEntity) {
        val style = activeProject.value?.let {
            runCatching { VideoStyle.valueOf(it.style) }.getOrDefault(VideoStyle.CARTOON_3D)
        } ?: VideoStyle.CARTOON_3D
        viewModelScope.launch {
            _characterPanelState.value = _characterPanelState.value.copy(isGeneratingPortrait = true, errorMessage = null)
            try {
                repository.generateVisualForProjectCharacter(character, style)
                _characterPanelState.value = _characterPanelState.value.copy(
                    isGeneratingPortrait = false,
                    statusMessage = "Generated portrait for ${character.name}."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _characterPanelState.value = _characterPanelState.value.copy(
                    isGeneratingPortrait = false,
                    errorMessage = e.localizedMessage ?: "Portrait generation failed."
                )
            }
        }
    }

    fun selectCreateVoiceProfile(profile: NarratorVoiceProfile) {
        createVoiceProfile.value = profile
        _voiceState.value = _voiceState.value.copy(
            voiceProfile = profile,
            persona = profile.persona,
            pitch = profile.defaultPitch,
            rate = profile.defaultRate,
            errorMessage = null
        )
    }

    fun previewCreateVoiceProfile(profile: NarratorVoiceProfile, storyLanguage: StoryContentLanguage) {
        selectCreateVoiceProfile(profile)
        val langCode = if (storyLanguage == StoryContentLanguage.ENGLISH) "en" else "hi"
        val sampleText = if (langCode == "hi") {
            when (profile) {
                NarratorVoiceProfile.FEMALE -> "नमस्कार! मैं आपकी कहानी की महिला कथावाचक हूँ।"
                NarratorVoiceProfile.MALE -> "नमस्कार! मैं आपकी कहानी का पुरुष कथावाचक हूँ।"
                NarratorVoiceProfile.CHILD -> "हाय! मैं आपकी कहानी की मज़ेदार आवाज़ हूँ।"
                NarratorVoiceProfile.ELDER -> "प्यारे बच्चों, आइए एक सुंदर नैतिक कहानी सुनते हैं।"
            }
        } else {
            when (profile) {
                NarratorVoiceProfile.FEMALE -> "Hello! I am your female narrator ready to tell your story."
                NarratorVoiceProfile.MALE -> "Welcome! I am your male narrator bringing this story to life."
                NarratorVoiceProfile.CHILD -> "Hi there! Let us go on a fun story adventure together!"
                NarratorVoiceProfile.ELDER -> "Gather round, and let me share a timeless moral tale."
            }
        }
        viewModelScope.launch {
            _voiceState.value = _voiceState.value.copy(
                languageCode = langCode,
                isSpeaking = true,
                errorMessage = null
            )
            voiceEngine.speak(
                text = sampleText,
                languageCode = langCode,
                pitch = profile.defaultPitch,
                rate = profile.defaultRate,
                voiceProfile = profile,
                onComplete = {
                    _voiceState.value = _voiceState.value.copy(isSpeaking = false)
                }
            )
        }
    }

    fun setVoiceLanguage(code: String) {
        _voiceState.value = _voiceState.value.copy(languageCode = code, errorMessage = null)
    }

    fun selectVoicePersona(persona: VoicePersona) {
        _voiceState.value = _voiceState.value.copy(
            persona = persona,
            pitch = persona.defaultPitch,
            rate = persona.defaultRate
        )
    }

    fun setVoicePitch(pitch: Float) {
        _voiceState.value = _voiceState.value.copy(pitch = pitch)
    }

    fun setVoiceRate(rate: Float) {
        _voiceState.value = _voiceState.value.copy(rate = rate)
    }

    fun previewVoice(sampleText: String) {
        val state = _voiceState.value
        viewModelScope.launch {
            _voiceState.value = state.copy(isSpeaking = true, errorMessage = null, statusMessage = null)
            voiceEngine.speak(
                text = sampleText,
                languageCode = state.languageCode,
                pitch = state.pitch,
                rate = state.rate,
                voiceProfile = state.voiceProfile,
                onComplete = {
                    _voiceState.value = _voiceState.value.copy(isSpeaking = false)
                }
            )
        }
    }

    fun stopVoicePreview() {
        voiceEngine.stop()
        _voiceState.value = _voiceState.value.copy(isSpeaking = false)
    }

    fun synthesizeAllSceneVoices() {
        val scenes = activeScenes.value
        if (scenes.isEmpty()) return
        val vs = _voiceState.value
        viewModelScope.launch {
            _voiceState.value = vs.copy(isSynthesizingBatch = true, errorMessage = null, statusMessage = null)
            try {
                var count = 0
                for (scene in scenes) {
                    if (scene.narrationText.isNotBlank()) {
                        repository.synthesizeSceneAudio(
                            scene = scene,
                            languageCode = vs.languageCode,
                            pitch = vs.pitch,
                            rate = vs.rate,
                            voiceProfile = vs.voiceProfile
                        )
                        count++
                    }
                }
                _voiceState.value = _voiceState.value.copy(
                    isSynthesizingBatch = false,
                    statusMessage = "Synthesized $count scene voiceovers (.wav)"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _voiceState.value = _voiceState.value.copy(
                    isSynthesizingBatch = false,
                    errorMessage = e.localizedMessage ?: "Audio synthesis failed."
                )
            }
        }
    }

    fun togglePlayback() {
        if (_playbackState.value.isPlaying) {
            stopPlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        val scenes = activeScenes.value
        if (scenes.isEmpty()) return
        playbackJob?.cancel()
        val startIndex = _playbackState.value.currentSceneIndex.coerceIn(0, scenes.lastIndex)

        playbackJob = viewModelScope.launch {
            _playbackState.value = _playbackState.value.copy(isPlaying = true, currentSceneIndex = startIndex)
            val vs = _voiceState.value

            for (i in startIndex until scenes.size) {
                val scene = scenes[i]
                _selectedSceneId.value = scene.id
                _playbackState.value = PlaybackUiState(isPlaying = true, currentSceneIndex = i, sceneProgress = 0f)

                if (scene.narrationText.isNotBlank()) {
                    voiceEngine.speak(scene.narrationText, vs.languageCode, vs.pitch, vs.rate, vs.voiceProfile)
                }

                val totalMs = scene.durationSeconds.coerceIn(2, 12) * 1000L
                val tickMs = 50L
                var elapsed = 0L
                while (elapsed < totalMs) {
                    delay(tickMs)
                    elapsed += tickMs
                    _playbackState.value = _playbackState.value.copy(
                        sceneProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                    )
                }
            }
            voiceEngine.stop()
            _playbackState.value = PlaybackUiState(isPlaying = false, currentSceneIndex = 0, sceneProgress = 0f)
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        voiceEngine.stop()
        _playbackState.value = _playbackState.value.copy(isPlaying = false, sceneProgress = 0f)
    }

    fun exportMp4() {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(0f)
            try {
                val outFile = repository.exportProjectMp4(
                    projectId = projectId,
                    showSubtitles = showSubtitles.value,
                    onProgress = { p -> _exportState.value = ExportUiState.Exporting(p) }
                )
                _exportState.value = ExportUiState.Success(outFile.absolutePath, gallerySaved = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP4 export failed", e)
                _exportState.value = ExportUiState.Error(e.localizedMessage ?: "MP4 export failed.")
            }
        }
    }

    fun saveExportToGallery() {
        val current = _exportState.value as? ExportUiState.Success ?: return
        val title = activeProject.value?.title ?: "PAIKRA_AI_Video"
        viewModelScope.launch {
            val uri = repository.saveExportToGallery(current.mp4Path, title)
            if (uri != null) {
                _exportState.value = current.copy(gallerySaved = true)
            } else {
                _editorError.value = "Could not save MP4 to device Movies folder."
            }
        }
    }

    fun exportAndShareStory(story: StoryGalleryItem) {
        val existingPath = story.exportedMp4Path
        if (!existingPath.isNullOrBlank()) {
            val existingFile = File(existingPath)
            if (existingFile.exists() && existingFile.length() > 0L) {
                _galleryShareState.value = GalleryShareUiState.ReadyToShare(
                    projectId = story.id,
                    title = story.title,
                    moralLesson = story.moralLesson,
                    mp4Path = existingPath
                )
                return
            }
        }

        galleryShareJob?.cancel()
        galleryShareJob = viewModelScope.launch {
            try {
                val scenes = repository.getScenesOnce(story.id)
                if (scenes.isEmpty()) {
                    _galleryShareState.value = GalleryShareUiState.Error(
                        projectId = story.id,
                        title = story.title,
                        message = "This story has no scenes to export."
                    )
                    return@launch
                }

                val missingFrames = scenes.filter {
                    it.frameImagePath.isNullOrBlank() || !File(it.frameImagePath).exists()
                }
                if (missingFrames.isNotEmpty()) {
                    var completed = 0
                    _galleryShareState.value = GalleryShareUiState.PreparingFrames(
                        projectId = story.id,
                        title = story.title,
                        completed = 0,
                        total = missingFrames.size
                    )
                    val refPath = scenes.firstOrNull {
                        !it.frameImagePath.isNullOrBlank() && File(it.frameImagePath).exists()
                    }?.frameImagePath
                    for (scene in missingFrames) {
                        repository.generateFrameForScene(scene, referencePath = refPath)
                        completed++
                        _galleryShareState.value = GalleryShareUiState.PreparingFrames(
                            projectId = story.id,
                            title = story.title,
                            completed = completed,
                            total = missingFrames.size
                        )
                    }
                }

                _galleryShareState.value = GalleryShareUiState.ExportingMp4(
                    projectId = story.id,
                    title = story.title,
                    progress = 0f
                )
                val exportedFile = repository.exportProjectMp4(
                    projectId = story.id,
                    showSubtitles = showSubtitles.value,
                    onProgress = { progress ->
                        _galleryShareState.value = GalleryShareUiState.ExportingMp4(
                            projectId = story.id,
                            title = story.title,
                            progress = progress
                        )
                    }
                )
                _galleryShareState.value = GalleryShareUiState.ReadyToShare(
                    projectId = story.id,
                    title = story.title,
                    moralLesson = story.moralLesson,
                    mp4Path = exportedFile.absolutePath
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gallery export & share failed for project ${story.id}", e)
                _galleryShareState.value = GalleryShareUiState.Error(
                    projectId = story.id,
                    title = story.title,
                    message = e.localizedMessage ?: "Failed to export video for sharing."
                )
            }
        }
    }

    fun cancelGalleryShareExport() {
        galleryShareJob?.cancel()
        galleryShareJob = null
        _galleryShareState.value = GalleryShareUiState.Idle
    }

    fun consumeGalleryShareReady() {
        _galleryShareState.value = GalleryShareUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        galleryShareJob?.cancel()
        voiceEngine.shutdown()
    }

    companion object {
        fun provideFactory(
            repository: StudioRepository,
            prefs: PreferencesRepository,
            voiceEngine: AiVoiceEngine
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StudioViewModel(repository, prefs, voiceEngine)
            }
        }
    }
}
