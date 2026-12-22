package com.toeicspace.android.feature.vocabulary.data

import com.toeicspace.android.feature.vocabulary.data.remote.LibraryApiService
import com.toeicspace.android.feature.vocabulary.data.repository.LibraryRepositoryImpl
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class LibraryDataModule {
    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    companion object {
        @Provides
        @Singleton
        fun provideLibraryApiService(retrofit: Retrofit): LibraryApiService =
            retrofit.create(LibraryApiService::class.java)
    }
}
