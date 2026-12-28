package com.toeicspace.android.feature.studytools.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.toeicspace.android.feature.studytools.alarm.AndroidDeviceClock
import com.toeicspace.android.feature.studytools.alarm.AndroidStudyAlarms
import com.toeicspace.android.feature.studytools.alarm.AndroidStudyNotifier
import com.toeicspace.android.feature.studytools.alarm.AndroidStudyPermissionChecker
import com.toeicspace.android.feature.studytools.alarm.StudyAlarms
import com.toeicspace.android.feature.studytools.alarm.StudyNotifier
import com.toeicspace.android.feature.studytools.alarm.StudyPermissionChecker
import com.toeicspace.android.feature.studytools.alarm.ZoneProvider
import com.toeicspace.android.feature.studytools.domain.DeviceClock
import com.toeicspace.android.feature.studytools.domain.StudyCatalog
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import javax.inject.Singleton

private const val STUDY_TOOLS_FILE = "toeic_space_study_tools"

@Module
@InstallIn(SingletonComponent::class)
internal abstract class StudyToolsModule {
    @Binds
    abstract fun bindAlarms(impl: AndroidStudyAlarms): StudyAlarms

    @Binds
    abstract fun bindNotifier(impl: AndroidStudyNotifier): StudyNotifier

    @Binds
    abstract fun bindClock(impl: AndroidDeviceClock): DeviceClock

    @Binds
    abstract fun bindPermissions(impl: AndroidStudyPermissionChecker): StudyPermissionChecker

    @Binds
    abstract fun bindCatalog(impl: RepositoryStudyCatalog): StudyCatalog

    companion object {
        @Provides
        @Singleton
        @StudyToolsDataStore
        fun provideDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                produceFile = { context.preferencesDataStoreFile(STUDY_TOOLS_FILE) },
            )

        @Provides
        fun provideZone(): ZoneProvider = ZoneProvider { ZoneId.systemDefault() }
    }
}
