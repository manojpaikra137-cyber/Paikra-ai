package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.ai.CreationMode
import com.example.ai.FrameSynthesisEngine
import com.example.ai.GeneratedCharacter
import com.example.ai.MotionEffect
import com.example.ai.StoryAndSceneAiEngine
import com.example.ai.StoryContentLanguage
import com.example.ai.StoryMood
import com.example.ai.VideoStyle
import com.example.data.local.CharacterLockEntity
import com.example.data.local.PaikraDao
import com.example.data.local.SavedCharacterEntity
import com.example.data.local.SceneEntity
import com.example.data.local.StoryGalleryItem
import com.example.data.local.StoryTranscriptEntity
import com.example.data.local.VideoProjectEntity
import com.example.media.AiVoiceEngine
import com.example.media.Mp4VideoExporter
import com.example.media.TimedSubtitleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class StudioRepository(
    private val context: Context,
    private val dao: PaikraDao,
    private val storyEngine: StoryAndSceneAiEngine,
    private val frameEngine: FrameSynthesisEngine,
    private val voiceEngine: AiVoiceEngine
) {
    val projects: Flow<List<VideoProjectEntity>> = dao.observeAllProjects()
    val storyGallery: Flow<List<StoryGalleryItem>> = dao.observeStoryGallery()
    val savedCharacters: Flow<List<SavedCharacterEntity>> = dao.observeSavedCharacters()
    val transcripts: Flow<List<StoryTranscriptEntity>> = dao.observeAllTranscripts()

    fun observeProject(projectId: Long): Flow<VideoProjectEntity?> = dao.observeProject(projectId)
    fun observeCharacters(projectId: Long): Flow<List<CharacterLockEntity>> = dao.observeCharacters(projectId)
    fun observeScenes(projectId: Long): Flow<List<SceneEntity>> = dao.observeScenes(projectId)
    fun observeSceneCount(projectId: Long): Flow<Int> = dao.observeSceneCount(projectId)
    fun observeTranscriptForProject(projectId: Long): Flow<StoryTranscriptEntity?> = dao.observeTranscriptForProject(projectId)

    suspend fun getProjectOnce(projectId: Long): VideoProjectEntity? = dao.getProjectOnce(projectId)
    suspend fun getScenesOnce(projectId: Long): List<SceneEntity> = dao.getScenesOnce(projectId)

    suspend fun generateAndSaveProject(
        topic: String,
        mode: CreationMode,
        style: VideoStyle,
        language: StoryContentLanguage,
        mood: StoryMood = StoryMood.HAPPY,
        sceneCount: Int = 4,
        referenceImageUri: Uri? = null,
        onProgressChars: (Int) -> Unit = {}
    ): Long {
        val refBitmap = referenceImageUri?.let { decodeUriBitmap(it) }
        val activeSaved = dao.getSavedCharactersOnce().filter { it.injectInFutureScenes }
        val injectedDna = activeSaved.joinToString("; ") { c ->
            "${c.name} (${c.role}): ${c.visualDna}, wearing ${c.outfitAndColors}"
        }

        val generated = storyEngine.generateStoryPackage(
            topic = topic,
            mode = mode,
            style = style,
            language = language,
            mood = mood,
            sceneCount = sceneCount,
            referenceImage = refBitmap,
            injectedCharacterDna = injectedDna,
            onProgressChars = onProgressChars
        )

        val savedRefPath = refBitmap?.let { bmp ->
            saveBitmapToFile(bmp, "ref_${System.currentTimeMillis()}.jpg")
        }

        val projectEntity = VideoProjectEntity(
            title = generated.title,
            topic = topic,
            moralLesson = generated.moralLesson,
            style = style.name,
            contentLanguage = language.name,
            creationMode = mode.name
        )

        // Merge saved consistency characters first so their descriptions & reference visuals persist in the new project
        val mergedChars = mutableListOf<CharacterLockEntity>()
        val savedNames = mutableSetOf<String>()
        activeSaved.forEach { saved ->
            savedNames.add(saved.name.lowercase())
            mergedChars.add(
                CharacterLockEntity(
                    projectId = 0L,
                    name = saved.name,
                    role = saved.role,
                    visualDna = saved.visualDna,
                    outfitAndColors = saved.outfitAndColors,
                    referenceImagePath = saved.referenceImagePath,
                    isLocked = true
                )
            )
        }
        generated.characters.forEach { c ->
            if (c.name.lowercase() !in savedNames) {
                mergedChars.add(
                    CharacterLockEntity(
                        projectId = 0L,
                        name = c.name,
                        role = c.role,
                        visualDna = c.visualDna,
                        outfitAndColors = c.outfitAndColors,
                        isLocked = true
                    )
                )
            }
        }

        val sceneEntities = generated.scenes.mapIndexed { idx, s ->
            val cueSource = s.narrationText.ifBlank { s.subtitleText }
            val timedJson = TimedSubtitleEngine.encodeCuesToJson(
                TimedSubtitleEngine.generateCuesForText(cueSource, s.durationSeconds)
            )
            SceneEntity(
                projectId = 0L,
                orderIndex = idx,
                title = s.title,
                visualPrompt = s.visualPrompt,
                narrationText = s.narrationText,
                subtitleText = s.subtitleText,
                cameraAngle = s.cameraAngle,
                mood = s.mood,
                durationSeconds = s.durationSeconds,
                motionEffect = s.motionEffect.name,
                frameImagePath = if (idx == 0 && mode == CreationMode.IMAGE_TO_VIDEO) savedRefPath else null,
                timedSubtitlesJson = timedJson
            )
        }

        val id = dao.createFullProject(projectEntity, mergedChars, sceneEntities)
        dao.insertTranscript(
            StoryTranscriptEntity(
                projectId = id,
                title = generated.title,
                topic = topic,
                moralLesson = generated.moralLesson,
                fullTranscript = formatTranscriptText(
                    title = generated.title,
                    moralLesson = generated.moralLesson,
                    characters = mergedChars,
                    scenes = sceneEntities
                ),
                style = style.name,
                contentLanguage = language.name,
                mood = mood.name,
                sceneCount = sceneEntities.size
            )
        )
        refBitmap?.recycle()
        return id
    }

    suspend fun deleteTranscript(transcriptId: Long) {
        dao.deleteTranscript(transcriptId)
    }

    suspend fun backfillExistingTranscripts(existingProjects: List<VideoProjectEntity>) {
        if (existingProjects.isEmpty()) return
        val archivedIds = dao.getTranscriptProjectIdsOnce().toSet()
        for (project in existingProjects) {
            if (project.id !in archivedIds) {
                val scenes = dao.getScenesOnce(project.id)
                if (scenes.isEmpty()) continue
                val chars = dao.getCharactersOnce(project.id)
                dao.insertTranscript(
                    StoryTranscriptEntity(
                        projectId = project.id,
                        title = project.title,
                        topic = project.topic,
                        moralLesson = project.moralLesson,
                        fullTranscript = formatTranscriptText(
                            title = project.title,
                            moralLesson = project.moralLesson,
                            characters = chars,
                            scenes = scenes
                        ),
                        style = project.style,
                        contentLanguage = project.contentLanguage,
                        mood = StoryMood.HAPPY.name,
                        sceneCount = scenes.size,
                        createdAt = project.updatedAt
                    )
                )
            }
        }
    }

    private fun formatTranscriptText(
        title: String,
        moralLesson: String,
        characters: List<CharacterLockEntity>,
        scenes: List<SceneEntity>
    ): String = buildString {
        appendLine(title)
        if (moralLesson.isNotBlank()) {
            appendLine()
            appendLine("Moral: $moralLesson")
        }
        if (characters.isNotEmpty()) {
            appendLine()
            appendLine("Characters:")
            characters.forEach { c ->
                appendLine("• ${c.name} (${c.role})")
            }
        }
        scenes.forEachIndexed { idx, scene ->
            appendLine()
            appendLine("Scene ${idx + 1}: ${scene.title}")
            if (scene.narrationText.isNotBlank()) {
                appendLine(scene.narrationText.trim())
            }
            if (scene.subtitleText.isNotBlank() && scene.subtitleText.trim() != scene.narrationText.trim()) {
                appendLine("[Subtitle: ${scene.subtitleText.trim()}]")
            }
        }
    }.trim()

    suspend fun extractCharacterFromPhoto(uri: Uri): Pair<String, GeneratedCharacter> {
        val bmp = decodeUriBitmap(uri)
            ?: throw IllegalStateException("Could not decode selected character photo.")
        return try {
            val savedPath = saveBitmapToFile(bmp, "char_base_${System.currentTimeMillis()}.jpg")
            val extracted = storyEngine.extractCharacterDnaFromImage(bmp)
            savedPath to extracted
        } finally {
            bmp.recycle()
        }
    }

    suspend fun saveBasePhotoOnly(uri: Uri): String {
        val bmp = decodeUriBitmap(uri)
            ?: throw IllegalStateException("Could not decode selected character photo.")
        return try {
            saveBitmapToFile(bmp, "char_base_${System.currentTimeMillis()}.jpg")
        } finally {
            bmp.recycle()
        }
    }

    suspend fun generateBaseCharacterPortrait(
        name: String,
        role: String,
        visualDna: String,
        outfitAndColors: String,
        style: VideoStyle
    ): String {
        val bmp = frameEngine.generateCharacterPortrait(
            name = name,
            role = role,
            visualDna = visualDna,
            outfitAndColors = outfitAndColors,
            style = style
        )
        return try {
            saveBitmapToFile(bmp, "char_portrait_${System.currentTimeMillis()}.png")
        } finally {
            bmp.recycle()
        }
    }

    suspend fun saveOrUpdateSavedCharacter(character: SavedCharacterEntity): Long {
        val updated = character.copy(updatedAt = System.currentTimeMillis())
        return if (updated.id == 0L) {
            dao.insertSavedCharacter(updated)
        } else {
            dao.updateSavedCharacter(updated)
            updated.id
        }
    }

    suspend fun toggleSavedCharacterInjection(character: SavedCharacterEntity) {
        dao.updateSavedCharacter(
            character.copy(
                injectInFutureScenes = !character.injectInFutureScenes,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSavedCharacter(id: Long) {
        dao.deleteSavedCharacter(id)
    }

    suspend fun promoteProjectCharacterToVault(character: CharacterLockEntity, style: VideoStyle) {
        dao.insertSavedCharacter(
            SavedCharacterEntity(
                name = character.name,
                role = character.role,
                visualDna = character.visualDna,
                outfitAndColors = character.outfitAndColors,
                style = style.name,
                referenceImagePath = character.referenceImagePath,
                injectInFutureScenes = true
            )
        )
    }

    suspend fun generateVisualForProjectCharacter(character: CharacterLockEntity, style: VideoStyle): CharacterLockEntity {
        val path = generateBaseCharacterPortrait(
            name = character.name,
            role = character.role,
            visualDna = character.visualDna,
            outfitAndColors = character.outfitAndColors,
            style = style
        )
        val updated = character.copy(referenceImagePath = path, isLocked = true)
        dao.updateCharacter(updated)
        return updated
    }

    suspend fun attachPhotoToProjectCharacter(character: CharacterLockEntity, uri: Uri): CharacterLockEntity {
        val path = saveBasePhotoOnly(uri)
        val updated = character.copy(referenceImagePath = path, isLocked = true)
        dao.updateCharacter(updated)
        return updated
    }

    suspend fun generateFrameForScene(scene: SceneEntity, referencePath: String? = null): SceneEntity {
        val project = dao.getProjectOnce(scene.projectId)
            ?: throw IllegalStateException("Project not found.")
        val style = runCatching { VideoStyle.valueOf(project.style) }.getOrDefault(VideoStyle.CARTOON_3D)
        val lockedProjectChars = dao.getCharactersOnce(scene.projectId).filter { it.isLocked }
        val activeGlobalChars = dao.getSavedCharactersOnce().filter { it.injectInFutureScenes }

        val projectNames = lockedProjectChars.map { it.name.lowercase() }.toSet()
        val combinedDescriptions = buildList {
            lockedProjectChars.forEach { c ->
                add("${c.name} (${c.role}): ${c.visualDna}, wearing ${c.outfitAndColors}")
            }
            activeGlobalChars.forEach { g ->
                if (g.name.lowercase() !in projectNames) {
                    add("${g.name} (${g.role}): ${g.visualDna}, wearing ${g.outfitAndColors}")
                }
            }
        }
        val lockPrompt = combinedDescriptions.joinToString("; ")

        val charImagePaths = buildList {
            lockedProjectChars.mapNotNullTo(this) { it.referenceImagePath }
            activeGlobalChars.mapNotNullTo(this) { it.referenceImagePath }
        }.distinct().take(2)

        val charBitmaps = charImagePaths.mapNotNull { path ->
            if (File(path).exists()) BitmapFactory.decodeFile(path) else null
        }
        val refBitmap = referencePath?.let { BitmapFactory.decodeFile(it) }

        val generatedBmp = try {
            frameEngine.generateSceneFrame(
                visualPrompt = scene.visualPrompt,
                style = style,
                lockedCharactersPrompt = lockPrompt,
                referenceBitmap = refBitmap,
                characterReferenceBitmaps = charBitmaps
            )
        } finally {
            refBitmap?.recycle()
            charBitmaps.forEach { it.recycle() }
        }

        val savedPath = saveBitmapToFile(generatedBmp, "scene_${scene.projectId}_${scene.id}_${System.currentTimeMillis()}.png")
        generatedBmp.recycle()

        val updated = scene.copy(frameImagePath = savedPath)
        dao.updateScene(updated)
        touchProject(project)
        return updated
    }

    suspend fun attachPhotoToScene(scene: SceneEntity, uri: Uri): SceneEntity {
        val bmp = decodeUriBitmap(uri)
            ?: throw IllegalStateException("Could not load selected photo.")
        val path = saveBitmapToFile(bmp, "user_scene_${scene.id}_${System.currentTimeMillis()}.jpg")
        bmp.recycle()
        val updated = scene.copy(frameImagePath = path)
        dao.updateScene(updated)
        dao.getProjectOnce(scene.projectId)?.let { touchProject(it) }
        return updated
    }

    suspend fun regenerateSceneScript(scene: SceneEntity): SceneEntity {
        val project = dao.getProjectOnce(scene.projectId)
            ?: throw IllegalStateException("Project not found.")
        val style = runCatching { VideoStyle.valueOf(project.style) }.getOrDefault(VideoStyle.CARTOON_3D)
        val lang = runCatching { StoryContentLanguage.valueOf(project.contentLanguage) }
            .getOrDefault(StoryContentLanguage.ENGLISH)
        val lockedChars = dao.getCharactersOnce(scene.projectId).filter { it.isLocked }
        val activeGlobal = dao.getSavedCharactersOnce().filter { it.injectInFutureScenes }
        val lockPrompt = (lockedChars.map { "${it.name}: ${it.visualDna}, ${it.outfitAndColors}" } +
            activeGlobal.map { "${it.name}: ${it.visualDna}, ${it.outfitAndColors}" }).distinct().joinToString("; ")

        val regen = storyEngine.regenerateScene(
            storyTitle = project.title,
            moralLesson = project.moralLesson,
            lockedCharactersPrompt = lockPrompt,
            sceneIndex = scene.orderIndex,
            style = style,
            language = lang
        )
        val regenTimedJson = TimedSubtitleEngine.encodeCuesToJson(
            TimedSubtitleEngine.generateCuesForText(
                regen.narrationText.ifBlank { regen.subtitleText },
                regen.durationSeconds
            )
        )
        val updated = scene.copy(
            title = regen.title,
            visualPrompt = regen.visualPrompt,
            narrationText = regen.narrationText,
            subtitleText = regen.subtitleText,
            cameraAngle = regen.cameraAngle,
            mood = regen.mood,
            durationSeconds = regen.durationSeconds,
            motionEffect = regen.motionEffect.name,
            timedSubtitlesJson = regenTimedJson
        )
        dao.updateScene(updated)
        touchProject(project)
        return updated
    }

    suspend fun synthesizeSceneAudio(
        scene: SceneEntity,
        languageCode: String,
        pitch: Float,
        rate: Float,
        voiceProfile: com.example.ai.NarratorVoiceProfile = com.example.ai.NarratorVoiceProfile.FEMALE
    ): SceneEntity {
        val outFile = File(context.filesDir, "audio/scene_${scene.projectId}_${scene.id}.wav")
        val ok = voiceEngine.synthesizeToWav(
            text = scene.narrationText,
            languageCode = languageCode,
            pitch = pitch,
            rate = rate,
            outputFile = outFile,
            voiceProfile = voiceProfile
        )
        if (!ok) {
            throw IllegalStateException("TTS audio synthesis unavailable for this language on device.")
        }
        val updated = scene.copy(audioWavPath = outFile.absolutePath)
        dao.updateScene(updated)
        return updated
    }

    suspend fun syncTimedSubtitlesFromTranscript(projectId: Long): Int {
        val project = dao.getProjectOnce(projectId) ?: return 0
        val scenes = dao.getScenesOnce(projectId)
        if (scenes.isEmpty()) return 0
        val transcript = dao.getTranscriptForProjectOnce(projectId)
        val transcriptMap = transcript?.fullTranscript
            ?.takeIf { it.isNotBlank() }
            ?.let(TimedSubtitleEngine::extractSceneTranscriptMap)
            .orEmpty()

        var totalCues = 0
        val updatedScenes = scenes.map { scene ->
            val sourceText = scene.narrationText.ifBlank {
                transcriptMap[scene.orderIndex].orEmpty()
            }.ifBlank {
                scene.subtitleText
            }
            val cues = TimedSubtitleEngine.generateCuesForText(sourceText, scene.durationSeconds)
            totalCues += cues.size
            scene.copy(
                subtitleText = scene.subtitleText.ifBlank { cues.firstOrNull()?.text.orEmpty() },
                timedSubtitlesJson = TimedSubtitleEngine.encodeCuesToJson(cues)
            )
        }
        dao.updateScenes(updatedScenes)
        touchProject(project)
        return totalCues
    }

    suspend fun exportProjectMp4(
        projectId: Long,
        showSubtitles: Boolean,
        onProgress: (Float) -> Unit
    ): File {
        val project = dao.getProjectOnce(projectId)
            ?: throw IllegalStateException("Project not found.")
        val scenes = dao.getScenesOnce(projectId)
        val transcript = dao.getTranscriptForProjectOnce(projectId)
        val timedCuesBySceneId = scenes.associate { scene ->
            scene.id to TimedSubtitleEngine.resolveCuesForScene(scene, transcript)
        }
        // Persist newly resolved timed cues for any scene that didn't have cached cues yet
        val scenesNeedingCache = scenes.mapNotNull { scene ->
            if (scene.timedSubtitlesJson.isBlank()) {
                val cues = timedCuesBySceneId[scene.id].orEmpty()
                if (cues.isNotEmpty()) {
                    scene.copy(timedSubtitlesJson = TimedSubtitleEngine.encodeCuesToJson(cues))
                } else null
            } else null
        }
        if (scenesNeedingCache.isNotEmpty()) {
            dao.updateScenes(scenesNeedingCache)
        }

        val exportFile = File(context.filesDir, "exports/paikra_project_${projectId}.mp4")
        Mp4VideoExporter.exportScenesToMp4(
            context = context,
            scenes = scenes,
            showSubtitles = showSubtitles,
            outputFile = exportFile,
            timedCuesBySceneId = timedCuesBySceneId,
            onProgress = onProgress
        )
        dao.updateProject(
            project.copy(
                exportedMp4Path = exportFile.absolutePath,
                updatedAt = System.currentTimeMillis()
            )
        )
        return exportFile
    }

    suspend fun saveExportToGallery(mp4Path: String, title: String): Uri? {
        return Mp4VideoExporter.saveMp4ToGallery(context, File(mp4Path), title)
    }

    suspend fun toggleCharacterLock(character: CharacterLockEntity) {
        dao.updateCharacter(character.copy(isLocked = !character.isLocked))
    }

    suspend fun updateCharacter(character: CharacterLockEntity) {
        dao.updateCharacter(character)
    }

    suspend fun addCharacter(projectId: Long, name: String, role: String, visualDna: String, outfit: String) {
        dao.insertCharacter(
            CharacterLockEntity(
                projectId = projectId,
                name = name,
                role = role,
                visualDna = visualDna,
                outfitAndColors = outfit,
                isLocked = true
            )
        )
    }

    suspend fun updateScene(scene: SceneEntity) {
        val existing = dao.getScenesOnce(scene.projectId).firstOrNull { it.id == scene.id }
        val shouldRefreshTimedCues = existing == null ||
            existing.narrationText != scene.narrationText ||
            existing.durationSeconds != scene.durationSeconds ||
            scene.timedSubtitlesJson.isBlank()
        val finalScene = if (shouldRefreshTimedCues) {
            val cues = TimedSubtitleEngine.generateCuesForText(
                scene.narrationText.ifBlank { scene.subtitleText },
                scene.durationSeconds
            )
            scene.copy(timedSubtitlesJson = TimedSubtitleEngine.encodeCuesToJson(cues))
        } else {
            scene
        }
        dao.updateScene(finalScene)
        dao.getProjectOnce(scene.projectId)?.let { touchProject(it) }
    }

    suspend fun addBlankScene(projectId: Long) {
        val current = dao.getScenesOnce(projectId)
        dao.insertScene(
            SceneEntity(
                projectId = projectId,
                orderIndex = current.size,
                title = "Scene ${current.size + 1}",
                visualPrompt = "Wide cinematic shot continuing the story in warm golden light",
                narrationText = "",
                subtitleText = "",
                cameraAngle = "Wide Shot",
                mood = "Inspiring",
                durationSeconds = 5,
                motionEffect = MotionEffect.ZOOM_IN.name
            )
        )
    }

    suspend fun moveScene(projectId: Long, sceneId: Long, direction: Int) {
        val list = dao.getScenesOnce(projectId).toMutableList()
        val idx = list.indexOfFirst { it.id == sceneId }
        val target = idx + direction
        if (idx < 0 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        val reindexed = list.mapIndexed { i, s -> s.copy(orderIndex = i) }
        dao.updateScenes(reindexed)
    }

    suspend fun deleteScene(projectId: Long, sceneId: Long) {
        dao.deleteScene(sceneId)
        val remaining = dao.getScenesOnce(projectId).mapIndexed { i, s -> s.copy(orderIndex = i) }
        dao.updateScenes(remaining)
    }

    suspend fun renameProject(projectId: Long, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isNotBlank()) {
            dao.renameProject(projectId = projectId, newTitle = clean)
        }
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProject(projectId)
    }

    private suspend fun touchProject(project: VideoProjectEntity) {
        dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    }

    private suspend fun decodeUriBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val maxDim = 1280
                if (raw.width <= maxDim && raw.height <= maxDim) return@withContext raw
                val scale = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled != raw) raw.recycle()
                scaled
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun saveBitmapToFile(bitmap: Bitmap, fileName: String): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "frames").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            val format = if (fileName.endsWith(".png")) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bitmap.compress(format, 92, out)
        }
        file.absolutePath
    }
}
