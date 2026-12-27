package com.toeicspace.android.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.serialization.json.Json

/**
 * Content the learner has already opened, kept for reading without a network. It is only ever a
 * copy of what the server has; answers and progress do not belong here.
 *
 * Changing an entity needs a new [version], a migration from the previous one and its exported
 * schema in `app/schemas` (docs/adr/0007).
 */
@Database(
    entities = [
        VocabularyStageEntity::class,
        VocabularySetEntity::class,
        OpenedSetEntity::class,
        OpenedWordEntity::class,
        OpenedArticleEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(StringListConverter::class)
abstract class ToeicSpaceDatabase : RoomDatabase() {
    abstract fun vocabularyDao(): VocabularyDao

    abstract fun newsDao(): NewsDao
}

internal class StringListConverter {
    @TypeConverter
    fun toJson(values: List<String>): String = Json.encodeToString(values)

    @TypeConverter
    fun fromJson(json: String): List<String> = Json.decodeFromString(json)
}
