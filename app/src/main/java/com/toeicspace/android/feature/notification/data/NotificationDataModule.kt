package com.toeicspace.android.feature.notification.data

import com.toeicspace.android.feature.notification.data.remote.NotificationApiService
import com.toeicspace.android.feature.notification.data.repository.NotificationRepositoryImpl
import com.toeicspace.android.feature.notification.domain.NotificationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NotificationDataModule {
    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        impl: NotificationRepositoryImpl,
    ): NotificationRepository

    companion object {
        @Provides
        @Singleton
        fun provideNotificationApiService(retrofit: Retrofit): NotificationApiService =
            retrofit.create(NotificationApiService::class.java)
    }
}
