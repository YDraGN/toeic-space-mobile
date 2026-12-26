package com.toeicspace.android.feature.news.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.toeicspace.android.BuildConfig
import com.toeicspace.android.feature.news.data.local.DataStoreNewsLocalStore
import com.toeicspace.android.feature.news.data.local.NewsDataStore
import com.toeicspace.android.feature.news.data.local.NewsLocalStore
import com.toeicspace.android.feature.news.data.remote.NewsApiService
import com.toeicspace.android.feature.news.data.repository.NEWS_BASE_URL
import com.toeicspace.android.feature.news.data.repository.NewsRepositoryImpl
import com.toeicspace.android.feature.news.domain.DeviceVoice
import com.toeicspace.android.feature.news.domain.NewsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Named
import javax.inject.Singleton

// Guest progress and the reader mode. Like every DataStore file, excluded from backups.
private const val NEWS_FILE = "toeic_space_news"

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NewsDataModule {
    @Binds
    @Singleton
    abstract fun bindNewsRepository(impl: NewsRepositoryImpl): NewsRepository

    @Binds
    @Singleton
    abstract fun bindNewsLocalStore(impl: DataStoreNewsLocalStore): NewsLocalStore

    /** Not scoped: each dictation screen owns and releases its own voice. */
    @Binds
    abstract fun bindDeviceVoice(impl: TtsDeviceVoice): DeviceVoice

    companion object {
        @Provides
        @Singleton
        fun provideNewsApiService(retrofit: Retrofit): NewsApiService =
            retrofit.create(NewsApiService::class.java)

        @Provides
        @Named(NEWS_BASE_URL)
        fun provideNewsBaseUrl(): String = BuildConfig.API_BASE_URL

        @Provides
        @Singleton
        @NewsDataStore
        fun provideNewsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                produceFile = { context.preferencesDataStoreFile(NEWS_FILE) },
            )
    }
}
