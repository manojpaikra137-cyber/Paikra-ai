package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VideoProjectEntity::class,
        CharacterLockEntity::class,
        SavedCharacterEntity::class,
        SceneEntity::class,
        StoryTranscriptEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class PaikraDatabase : RoomDatabase() {
    abstract fun paikraDao(): PaikraDao

    companion object {
        @Volatile
        private var INSTANCE: PaikraDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `story_transcripts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `projectId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `moralLesson` TEXT NOT NULL,
                        `fullTranscript` TEXT NOT NULL,
                        `style` TEXT NOT NULL,
                        `contentLanguage` TEXT NOT NULL,
                        `mood` TEXT NOT NULL,
                        `sceneCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE scenes ADD COLUMN timedSubtitlesJson TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): PaikraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaikraDatabase::class.java,
                    "paikra_ai_studio.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
