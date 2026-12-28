package com.toeicspace.android.feature.profile.data

import com.toeicspace.android.BuildConfig
import com.toeicspace.android.feature.profile.data.avatar.AndroidAvatarImageEncoder
import com.toeicspace.android.feature.profile.data.avatar.AndroidAvatarPhotoLoader
import com.toeicspace.android.feature.profile.data.avatar.AvatarImageEncoder
import com.toeicspace.android.feature.profile.data.avatar.AvatarStorageConfig
import com.toeicspace.android.feature.profile.data.remote.ProfileApiService
import com.toeicspace.android.feature.profile.data.remote.TeacherApplicationApiService
import com.toeicspace.android.feature.profile.data.repository.ProfileRepositoryImpl
import com.toeicspace.android.feature.profile.data.repository.TeacherApplicationRepositoryImpl
import com.toeicspace.android.feature.profile.domain.AvatarPhotoLoader
import com.toeicspace.android.feature.profile.domain.ProfileRepository
import com.toeicspace.android.feature.profile.domain.TeacherApplicationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ProfileDataModule {
    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    abstract fun bindTeacherApplicationRepository(
        impl: TeacherApplicationRepositoryImpl,
    ): TeacherApplicationRepository

    @Binds
    abstract fun bindAvatarImageEncoder(impl: AndroidAvatarImageEncoder): AvatarImageEncoder

    @Binds
    abstract fun bindAvatarPhotoLoader(impl: AndroidAvatarPhotoLoader): AvatarPhotoLoader

    companion object {
        @Provides
        fun provideAvatarStorageConfig(): AvatarStorageConfig =
            AvatarStorageConfig(BuildConfig.AVATAR_CDN_URL)

        @Provides
        @Singleton
        fun provideProfileApiService(retrofit: Retrofit): ProfileApiService =
            retrofit.create(ProfileApiService::class.java)

        @Provides
        @Singleton
        fun provideTeacherApplicationApiService(retrofit: Retrofit): TeacherApplicationApiService =
            retrofit.create(TeacherApplicationApiService::class.java)
    }
}
