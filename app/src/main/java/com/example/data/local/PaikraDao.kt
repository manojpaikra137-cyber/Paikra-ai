package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class StoryGalleryItem(
    val id: Long,
    val title: String,
    val topic: String,
    val moralLesson: String,
    val style: String,
    val contentLanguage: String,
    val creationMode: String,
    val exportedMp4Path: String?,
    val updatedAt: Long,
    val sceneCount: Int,
    val coverFramePath: String?
)

@Dao
interface PaikraDao {
    @Query("SELECT * FROM video_projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<VideoProjectEntity>>

    @Query(
        """
        SELECT vp.*,
               (SELECT COUNT(*) FROM scenes s WHERE s.projectId = vp.id) AS sceneCount,
               (SELECT s.frameImagePath FROM scenes s WHERE s.projectId = vp.id AND s.frameImagePath IS NOT NULL ORDER BY s.orderIndex ASC LIMIT 1) AS coverFramePath
        FROM video_projects vp
        ORDER BY vp.updatedAt DESC
        """
    )
    fun observeStoryGallery(): Flow<List<StoryGalleryItem>>

    @Query("SELECT * FROM video_projects WHERE id = :projectId")
    fun observeProject(projectId: Long): Flow<VideoProjectEntity?>

    @Query("SELECT * FROM character_locks WHERE projectId = :projectId ORDER BY id ASC")
    fun observeCharacters(projectId: Long): Flow<List<CharacterLockEntity>>

    @Query("SELECT * FROM saved_characters ORDER BY updatedAt DESC")
    fun observeSavedCharacters(): Flow<List<SavedCharacterEntity>>

    @Query("SELECT * FROM saved_characters ORDER BY updatedAt DESC")
    suspend fun getSavedCharactersOnce(): List<SavedCharacterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedCharacter(character: SavedCharacterEntity): Long

    @Update
    suspend fun updateSavedCharacter(character: SavedCharacterEntity)

    @Query("DELETE FROM saved_characters WHERE id = :id")
    suspend fun deleteSavedCharacter(id: Long)

    @Query("SELECT * FROM scenes WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun observeScenes(projectId: Long): Flow<List<SceneEntity>>

    @Query("SELECT COUNT(*) FROM scenes WHERE projectId = :projectId")
    fun observeSceneCount(projectId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: VideoProjectEntity): Long

    @Update
    suspend fun updateProject(project: VideoProjectEntity)

    @Query("UPDATE video_projects SET title = :newTitle, updatedAt = :updatedAt WHERE id = :projectId")
    suspend fun renameProject(projectId: Long, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM video_projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterLockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacters(characters: List<CharacterLockEntity>)

    @Update
    suspend fun updateCharacter(character: CharacterLockEntity)

    @Query("DELETE FROM character_locks WHERE id = :characterId")
    suspend fun deleteCharacter(characterId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: SceneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<SceneEntity>)

    @Update
    suspend fun updateScene(scene: SceneEntity)

    @Update
    suspend fun updateScenes(scenes: List<SceneEntity>)

    @Query("DELETE FROM scenes WHERE id = :sceneId")
    suspend fun deleteScene(sceneId: Long)

    @Query("SELECT * FROM character_locks WHERE projectId = :projectId")
    suspend fun getCharactersOnce(projectId: Long): List<CharacterLockEntity>

    @Query("SELECT * FROM scenes WHERE projectId = :projectId ORDER BY orderIndex ASC")
    suspend fun getScenesOnce(projectId: Long): List<SceneEntity>

    @Query("SELECT * FROM video_projects WHERE id = :projectId")
    suspend fun getProjectOnce(projectId: Long): VideoProjectEntity?

    @Transaction
    suspend fun createFullProject(
        project: VideoProjectEntity,
        characters: List<CharacterLockEntity>,
        scenes: List<SceneEntity>
    ): Long {
        val projectId = insertProject(project)
        insertCharacters(characters.map { it.copy(projectId = projectId) })
        insertScenes(scenes.mapIndexed { idx, s -> s.copy(projectId = projectId, orderIndex = idx) })
        return projectId
    }

    @Query("SELECT * FROM story_transcripts ORDER BY createdAt DESC")
    fun observeAllTranscripts(): Flow<List<StoryTranscriptEntity>>

    @Query("SELECT * FROM story_transcripts WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    fun observeTranscriptForProject(projectId: Long): Flow<StoryTranscriptEntity?>

    @Query("SELECT * FROM story_transcripts WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getTranscriptForProjectOnce(projectId: Long): StoryTranscriptEntity?

    @Query("SELECT projectId FROM story_transcripts")
    suspend fun getTranscriptProjectIdsOnce(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscript(transcript: StoryTranscriptEntity): Long

    @Query("DELETE FROM story_transcripts WHERE id = :transcriptId")
    suspend fun deleteTranscript(transcriptId: Long)
}
