package com.toeicspace.android.feature.dictation.data

import com.toeicspace.android.BuildConfig
import com.toeicspace.android.feature.dictation.data.remote.DictationApiService
import com.toeicspace.android.feature.dictation.data.repository.DictationRepositoryImpl
import com.toeicspace.android.feature.dictation.domain.DictationAudio
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DictationDataModule {
    /** One instance, so the config is read once. */
    @Binds
    @Singleton
    abstract fun bindDictationRepository(impl: DictationRepositoryImpl): DictationRepository

    /** Not scoped: each play screen owns and releases its own player. */
    @Binds
    abstract fun bindDictationAudio(impl: ExoDictationAudio): DictationAudio

    companion object {
        @Provides
        @Singleton
        fun provideDictationApiService(retrofit: Retrofit): DictationApiService =
            retrofit.create(DictationApiService::class.java)

        @Provides
        @Named(DictationRepositoryImpl.API_BASE_URL)
        fun provideDictationBaseUrl(): String = BuildConfig.API_BASE_URL
    }
}
