package com.toeicspace.android.feature.vocabulary.data

import com.toeicspace.android.feature.vocabulary.data.remote.LibraryApiService
import com.toeicspace.android.feature.vocabulary.data.remote.WordImportApiService
import com.toeicspace.android.feature.vocabulary.data.repository.LibraryRepositoryImpl
import com.toeicspace.android.feature.vocabulary.data.repository.WordImportRepositoryImpl
import com.toeicspace.android.feature.vocabulary.domain.LibraryRepository
import com.toeicspace.android.feature.vocabulary.domain.WordImportRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class LibraryDataModule {
    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindWordImportRepository(impl: WordImportRepositoryImpl): WordImportRepository

    companion object {
        /** The server may look words up for 20 seconds before it saves and answers. */
        private const val IMPORT_ANSWER_SECONDS = 45L

        @Provides
        @Singleton
        fun provideLibraryApiService(retrofit: Retrofit): LibraryApiService =
            retrofit.create(LibraryApiService::class.java)

        @Provides
        @Singleton
        fun provideWordImportApiService(
            retrofit: Retrofit,
            okHttpClient: OkHttpClient,
        ): WordImportApiService =
            retrofit
                .newBuilder()
                .client(
                    okHttpClient
                        .newBuilder()
                        .readTimeout(IMPORT_ANSWER_SECONDS, TimeUnit.SECONDS)
                        .build(),
                ).build()
                .create(WordImportApiService::class.java)
    }
}
