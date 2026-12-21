package com.toeicspace.android.feature.video.data

import com.toeicspace.android.feature.video.data.remote.VideoApiService
import com.toeicspace.android.feature.video.data.repository.VideoRepositoryImpl
import com.toeicspace.android.feature.video.domain.VideoRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class VideoDataModule {
    @Binds
    @Singleton
    abstract fun bindVideoRepository(impl: VideoRepositoryImpl): VideoRepository

    companion object {
        @Provides
        @Singleton
        fun provideVideoApiService(retrofit: Retrofit): VideoApiService =
            retrofit.create(VideoApiService::class.java)
    }
}
