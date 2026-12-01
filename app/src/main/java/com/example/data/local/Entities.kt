package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "video_projects")
data class VideoProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topic: String,
    val moralLesson: String,
    val style: String,
    val contentLanguage: String,
    val creationMode: String,
    val exportedMp4Path: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "character_locks",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class CharacterLockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val role: String,
    val visualDna: String,
    val outfitAndColors: String,
    val referenceImagePath: String? = null,
    val isLocked: Boolean = true
)

@Entity(tableName = "saved_characters")
data class SavedCharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val visualDna: String,
    val outfitAndColors: String,
    val style: String = "CARTOON_3D",
    val referenceImagePath: String? = null,
    val injectInFutureScenes: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scenes",
    foreignKeys = [
        ForeignKey(
            entity = VideoProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val orderIndex: Int,
    val title: String,
    val visualPrompt: String,
    val narrationText: String,
    val subtitleText: String,
    val cameraAngle: String,
    val mood: String,
    val durationSeconds: Int = 5,
    val motionEffect: String = "ZOOM_IN",
    val frameImagePath: String? = null,
    val audioWavPath: String? = null,
    val timedSubtitlesJson: String = ""
)

@Entity(tableName = "story_transcripts")
data class StoryTranscriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long = 0,
    val title: String,
    val topic: String,
    val moralLesson: String,
    val fullTranscript: String,
    val style: String,
    val contentLanguage: String,
    val mood: String = "HAPPY",
    val sceneCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
