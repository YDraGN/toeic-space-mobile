package com.toeicspace.android.core.di

import android.content.Context
import androidx.room.Room
import com.toeicspace.android.core.database.NewsDao
import com.toeicspace.android.core.database.ToeicSpaceDatabase
import com.toeicspace.android.core.database.VocabularyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Excluded from backups by this name in res/xml/backup_rules.xml and data_extraction_rules.xml.
private const val DATABASE_FILE = "toeic_space_offline.db"

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): ToeicSpaceDatabase =
        Room
            .databaseBuilder(context, ToeicSpaceDatabase::class.java, DATABASE_FILE)
            // Upgrades need a real migration; only an older app over a newer file starts afresh.
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

    @Provides
    fun provideVocabularyDao(database: ToeicSpaceDatabase): VocabularyDao = database.vocabularyDao()

    @Provides
    fun provideNewsDao(database: ToeicSpaceDatabase): NewsDao = database.newsDao()
}
